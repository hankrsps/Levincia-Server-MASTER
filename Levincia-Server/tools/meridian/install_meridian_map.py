#!/usr/bin/env python3
"""Install matching source map archives into a staging server and 317 client cache.
Default is dry-run. Apply only to closed, backed-up staging copies.
"""
import argparse, bz2, gzip, shutil, struct, tempfile, zlib
from pathlib import Path
from build_meridian_map import REGION_ID, TERRAIN_ID, OBJECT_ID, make_layout, verify_layout, terrain_bytes, objects_bytes

def tri(n):
    if not 0<=n<1<<24: raise ValueError("24-bit value overflow")
    return n.to_bytes(3,"big")

def parse_index(data):
    if len(data)<2:raise ValueError("Missing map index")
    n=int.from_bytes(data[:2],"big")
    if len(data)!=2+6*n:raise ValueError("Unexpected map_index format")
    rows=list(struct.iter_unpack(">HHH",data[2:]))
    if len({r[0] for r in rows})!=len(rows):raise ValueError("Duplicate region index")
    return rows

def append_index(data, region, terrain, objects):
    rows=parse_index(data)
    if (region,terrain,objects) in rows:return data
    if any(row[0]==region or terrain in row[1:] or objects in row[1:] for row in rows):
        raise ValueError("Region or map file ID already reserved; choose an unused file pair")
    return struct.pack(">H",len(rows)+1)+data[2:]+struct.pack(">HHH",region,terrain,objects)

def name_hash(name):
    result=0
    for c in name.upper():result=(result*61+ord(c)-32)&0xffffffff
    return result

def unbz(data):
    return bz2.decompress(data if data.startswith(b"BZh") else b"BZh1"+data)

def read_archive(data):
    if len(data)<8:raise ValueError("Invalid JAG archive")
    raw_size=int.from_bytes(data[:3],"big");packed_size=int.from_bytes(data[3:6],"big")
    if packed_size!=len(data)-6:raise ValueError("JAG archive size mismatch")
    whole=raw_size!=packed_size
    payload=unbz(data[6:]) if whole else data[6:]
    if len(payload)!=raw_size:raise ValueError("JAG decompression mismatch")
    count=int.from_bytes(payload[:2],"big");p=2+10*count;out=[]
    if p>len(payload):raise ValueError("Corrupt JAG header")
    for i in range(count):
        off=2+i*10; key=int.from_bytes(payload[off:off+4],"big")
        raw=int.from_bytes(payload[off+4:off+7],"big");packed=int.from_bytes(payload[off+7:off+10],"big")
        blob=payload[p:p+packed];p+=packed
        value=blob if whole else unbz(blob)
        if len(value)!=raw:raise ValueError("JAG entry size mismatch")
        out.append((key,value))
    if p!=len(payload) or len({k for k,v in out})!=len(out):raise ValueError("JAG archive layout invalid")
    return out

def write_archive(entries):
    # Globally bzip-compressed archive, as supported by the actual Levincia Archive.java.
    header=bytearray(struct.pack(">H",len(entries))); payload=bytearray()
    for key,data in entries:
        header+=struct.pack(">I",key)+tri(len(data))+tri(len(data));payload+=data
    raw=bytes(header+payload);compressed=bz2.compress(raw,compresslevel=1)[4:]
    if len(compressed)==len(raw):raise ValueError("Ambiguous archive compression")
    return tri(len(raw))+tri(len(compressed))+compressed

def cache_read(dat,index,idx,file_id):
    with index.open("rb") as f:
        f.seek(file_id*6);entry=f.read(6)
    if not entry or entry==b"\0"*len(entry):return None
    if len(entry)!=6:raise ValueError("Truncated cache index entry")
    length=int.from_bytes(entry[:3],"big");sector=int.from_bytes(entry[3:],"big")
    if length==0 and sector==0:return None
    if length==0 or sector==0:raise ValueError("Broken cache pointer")
    data=bytearray();seen=set();part=0
    with dat.open("rb") as f:
        while len(data)<length:
            if sector==0 or sector in seen:raise ValueError("Broken cache sector chain")
            seen.add(sector);f.seek(sector*520);header=f.read(8)
            if len(header)!=8 or int.from_bytes(header[:2],"big")!=file_id or int.from_bytes(header[2:4],"big")!=part or header[7]!=idx+1:
                raise ValueError("Cache sector header mismatch")
            chunk=f.read(min(512,length-len(data)))
            if len(chunk)!=min(512,length-len(data)):raise ValueError("Truncated cache sector")
            data+=chunk;sector=int.from_bytes(header[4:7],"big");part+=1
    if sector!=0:raise ValueError("Unexpected trailing sector")
    return bytes(data)

def cache_append(dat,index,idx,file_id,data):
    if not 0<=file_id<=65535 or not 0<len(data)<(1<<24):raise ValueError("Unsupported cache file")
    with dat.open("r+b") as f:
        f.seek(0,2);first=max(1,(f.tell()+519)//520)
        chunks=(len(data)+511)//512
        for part in range(chunks):
            sector=first+part;next_sector=sector+1 if part+1<chunks else 0
            f.seek(sector*520)
            block=data[part*512:(part+1)*512]
            f.write(struct.pack(">HH",file_id,part)+tri(next_sector)+bytes([idx+1])+block.ljust(512,b"\0"))
    with index.open("r+b") as f:
        f.seek(file_id*6);f.write(tri(len(data))+tri(first))
    if cache_read(dat,index,idx,file_id)!=data:raise IOError("Cache verification failed")

def pack_files():
    tiles,objects=make_layout();verify_layout(tiles,objects)
    return gzip.compress(terrain_bytes(tiles),mtime=0),gzip.compress(objects_bytes(objects),mtime=0)

def prepare(server,cache,terrain_id,object_id):
    if not (1<=terrain_id<=3535 and 1<=object_id<=3535 and terrain_id!=object_id):
        raise ValueError("Use different map IDs in the client-supported 1..3535 range")
    server=Path(server).resolve();cache=Path(cache).resolve()
    server_idx=server/"data/clipping/map_index";map_dir=server/"data/clipping/maps"
    dat=cache/"main_file_cache.dat";idx0=cache/"main_file_cache.idx0";idx4=cache/"main_file_cache.idx4"
    for p in (server_idx,dat,idx0,idx4):
        if not p.is_file():raise FileNotFoundError(p)
    if not map_dir.is_dir():raise FileNotFoundError(map_dir)
    raw_files=pack_files()
    server_index=append_index(server_idx.read_bytes(),REGION_ID,terrain_id,object_id)
    paths=[map_dir/f"{i}.gz" for i in (terrain_id,object_id)]
    for p,data in zip(paths,raw_files):
        if p.exists() and p.read_bytes()!=data:raise ValueError(f"Refusing to overwrite unrelated server map file: {p}")
    old_archive=cache_read(dat,idx0,0,5)
    if old_archive is None:raise ValueError("No client versionlist archive #5 in idx0")
    contents=read_archive(old_archive);by_key=dict(contents)
    idxkey=name_hash("map_index");crckey=name_hash("map_crc");vkey=name_hash("map_version")
    if idxkey not in by_key or crckey not in by_key:raise ValueError("Expected map_index and map_crc entries missing")
    by_key[idxkey]=append_index(by_key[idxkey],REGION_ID,terrain_id,object_id)
    if len(by_key[crckey])%4:raise ValueError("Invalid map_crc array")
    crc=bytearray(by_key[crckey])
    client_files=[]
    for i,data in zip((terrain_id,object_id),raw_files):
        client_data=data+b"\0\1" # client CRC excludes the two-byte version suffix
        existing=cache_read(dat,idx4,4,i)
        if existing is not None and existing!=client_data:raise ValueError(f"Client map ID {i} is occupied. Choose another pair.")
        client_files.append((i,client_data))
        crc.extend(b"\0"*max(0,4*(i+1)-len(crc)))
        struct.pack_into(">I",crc,4*i,zlib.crc32(data)&0xffffffff)
    by_key[crckey]=bytes(crc)
    if vkey in by_key:
        versions=bytearray(by_key[vkey])
        if len(versions)%2:raise ValueError("Invalid map_version array")
        for i,_ in client_files:
            versions.extend(b"\0"*max(0,2*(i+1)-len(versions)))
            struct.pack_into(">H",versions,2*i,1)
        by_key[vkey]=bytes(versions)
    new_archive=write_archive([(k,by_key[k]) for k,v in contents])
    assert dict(read_archive(new_archive))==by_key
    return server_idx,paths,server_index,raw_files,dat,idx0,idx4,new_archive,client_files

def install(server,cache,terrain_id,object_id,apply=False):
    plan=prepare(server,cache,terrain_id,object_id)
    server_idx,paths,server_index,raw_files,dat,idx0,idx4,new_archive,client_files=plan
    print(f"Preflight passed: region {REGION_ID}, terrain {terrain_id}, objects {object_id}.")
    if not apply:
        print("Dry run only. Nothing changed. Add --apply on CLOSED staging copies to install.")
        return
    backup=Path(tempfile.mkdtemp(prefix="meridian-map-backup-",dir=str(Path(server).resolve().parent)))
    originals=[server_idx,*paths,dat,idx0,idx4]; saved={}
    try:
        for n,path in enumerate(originals):
            if path.exists():
                target=backup/f"{n}-{path.name}";shutil.copy2(path,target);saved[path]=target
        # Only modify after all backups have finished.
        for path,data in zip(paths,raw_files):path.write_bytes(data)
        server_idx.write_bytes(server_index)
        for i,data in client_files:cache_append(dat,idx4,4,i,data)
        cache_append(dat,idx0,0,5,new_archive)
        assert server_idx.read_bytes()==server_index
        assert cache_read(dat,idx0,0,5)==new_archive
        for path,data in zip(paths,raw_files):assert path.read_bytes()==data
        for i,data in client_files:assert cache_read(dat,idx4,4,i)==data
    except BaseException:
        # Restore only if all originals were backed up, otherwise nothing was written.
        if all(p in saved for p in (server_idx,dat,idx0,idx4)):
            for p in originals:
                if p in saved:shutil.copy2(saved[p],p)
                elif p in paths:p.unlink(missing_ok=True)
        raise
    print("Installed and byte-verified matching server/client map. Backup:",backup)

def self_test():
    with tempfile.TemporaryDirectory() as temp:
        root=Path(temp);server=root/"server";cache=root/"cache"
        (server/"data/clipping/maps").mkdir(parents=True);cache.mkdir()
        original_index=struct.pack(">HHHH",1,123,1,2)
        (server/"data/clipping/map_index").write_bytes(original_index)
        dat=cache/"main_file_cache.dat";idx0=cache/"main_file_cache.idx0";idx4=cache/"main_file_cache.idx4"
        for p in (dat,idx0,idx4):p.write_bytes(b"")
        entries=[(name_hash("map_index"),original_index),(name_hash("map_crc"),b"\0"*12),
                 (name_hash("map_version"),b"\0"*6),(name_hash("other"),b"preserve me")]
        # Test both supported archive storage layouts.
        raw=b"".join(v for k,v in entries);packed=[bz2.compress(v,compresslevel=1)[4:] for k,v in entries]
        individual=struct.pack(">H",len(entries))+b"".join(struct.pack(">I",k)+tri(len(v))+tri(len(p)) for (k,v),p in zip(entries,packed))+b"".join(packed)
        assert read_archive(tri(len(individual))*2+individual)==entries
        assert read_archive(write_archive(entries))==entries
        cache_append(dat,idx0,0,5,write_archive(entries))
        cache_append(dat,idx4,4,1,b"existing unrelated file")
        install(server,cache,TERRAIN_ID,OBJECT_ID,apply=False)
        assert (server/"data/clipping/map_index").read_bytes()==original_index
        install(server,cache,TERRAIN_ID,OBJECT_ID,apply=True)
        assert cache_read(dat,idx4,4,1)==b"existing unrelated file"
        updated=dict(read_archive(cache_read(dat,idx0,0,5)))
        assert updated[name_hash("other")]==b"preserve me"
        assert parse_index(updated[name_hash("map_index")])[-1]==(REGION_ID,TERRAIN_ID,OBJECT_ID)
        assert parse_index((server/"data/clipping/map_index").read_bytes())[-1]==(REGION_ID,TERRAIN_ID,OBJECT_ID)
        for i in (TERRAIN_ID,OBJECT_ID):
            value=cache_read(dat,idx4,4,i);raw=(server/f"data/clipping/maps/{i}.gz").read_bytes()
            assert value==raw+b"\0\1" and gzip.decompress(value[:-2])==gzip.decompress(raw)
            assert struct.unpack_from(">I",updated[name_hash("map_crc")],4*i)[0]==zlib.crc32(raw)
        prepare(server,cache,TERRAIN_ID,OBJECT_ID) # idempotent preflight
        try:prepare(server,cache,1,2)
        except ValueError:pass
        else:raise AssertionError("Collisions should be rejected")
    print("Installer self-test passed: both archive formats, staging dry-run/apply, sector chains, CRC, preservation and collision rejection.")

if __name__=="__main__":
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--server",type=Path,help="Levincia-Server folder containing data/clipping")
    parser.add_argument("--client-cache",type=Path,help="closed STAGING cache containing main_file_cache.dat and idx files")
    parser.add_argument("--terrain-id",type=int,default=TERRAIN_ID)
    parser.add_argument("--object-id",type=int,default=OBJECT_ID)
    parser.add_argument("--apply",action="store_true");parser.add_argument("--self-test",action="store_true")
    args=parser.parse_args()
    if args.self_test:self_test()
    elif args.server and args.client_cache:install(args.server,args.client_cache,args.terrain_id,args.object_id,args.apply)
    else:parser.error("Specify both --server and --client-cache, or --self-test")
