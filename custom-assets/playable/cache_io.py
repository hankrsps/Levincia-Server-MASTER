"""Legacy cache sector and JAG archive byte-level reader/writer. Original payloads are appended only to cloned caches."""
import bz2,struct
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

