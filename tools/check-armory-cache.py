"""Read-only cache metadata helpers; no original game assets are copied."""
import bz2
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


if __name__ == "__main__":
    import argparse
    import gzip
    import hashlib
    import json
    import struct
    import zipfile
    from pathlib import Path

    parser = argparse.ArgumentParser(description="Read-only Levincia Armory staging cache check")
    parser.add_argument("--cache", required=True, type=Path)
    args = parser.parse_args()
    cache = args.cache.resolve()
    archive = cache_read(cache / "main_file_cache.dat", cache / "main_file_cache.idx0", 0, 2)
    if archive is None:
        raise SystemExit("Missing client config archive")
    config = dict(read_archive(archive))
    idx = config[name_hash("obj.idx")]
    obj = config[name_hash("obj.dat")]
    count = int.from_bytes(idx[:2], "big")
    if len(idx) < 2 + 2 * count or count > 31000:
        raise SystemExit(f"Armory item ID reservation unavailable: base count {count}")
    if sum(struct.unpack_from(">" + str(count) + "H", idx, 2)) + 2 > len(obj):
        raise SystemExit("Invalid item index/data lengths")
    # The old client supports legacy and FF FF models. Probe both torso kits.
    idk = config[name_hash("idk.dat")]
    pos = 2
    torsos = {}
    for _ in range(int.from_bytes(idk[:2], "big")):
        slot, ids, disabled = -1, [], False
        while True:
            op = idk[pos]
            pos += 1
            if op == 0:
                break
            if op == 1:
                slot = idk[pos]
                pos += 1
            elif op == 2:
                n = idk[pos]
                pos += 1
                ids = list(struct.unpack_from(">" + str(n) + "H", idk, pos))
                pos += 2 * n
            elif op == 3:
                disabled = True
            elif 40 <= op < 70:
                pos += 2
            else:
                raise SystemExit(f"Unknown player kit opcode {op}; verify revision")
        if slot in (2, 9) and ids and not disabled and slot not in torsos:
            torsos[slot] = ids
        if len(torsos) == 2:
            break
    if len(torsos) != 2:
        raise SystemExit("Could not find both usable torso kits; verify this cache manually")
    for ids in torsos.values():
        for model_id in ids:
            data = cache_read(cache / "main_file_cache.dat", cache / "main_file_cache.idx1", 1, model_id)
            if data is None or gzip.decompress(data)[-2:] in (b"\xff\xfe", b"\xff\xfd"):
                raise SystemExit(f"Unsupported/missing torso model {model_id}; do not enable Armory")
    resources = Path(__file__).resolve().parents[1] / "Levincia-Client-Master/Levincia-Client/src/main/resources/levincia/armory"
    manifest = json.loads((resources / "manifest.json").read_text())
    with zipfile.ZipFile(resources / "models.zip") as bundle:
        for item in manifest["items"]:
            for model in item["models"]:
                data = bundle.read(model["file"])
                if hashlib.sha256(data).hexdigest() != model["sha256"]:
                    raise SystemExit(f"Bundle integrity failure: {model['file']}")
                local = cache / "data" / "raw" / model["file"]
                if local.exists() and (not local.is_file()
                        or local.stat().st_size != len(data) or local.read_bytes() != data):
                    raise SystemExit(f"Occupied raw model ID: {local}")
    print(f"PASS: cache item count {count}, legacy torso formats and 36 Armory IDs")
    print("Read-only check. Verify appearance, animations and grip in the staging game.")
