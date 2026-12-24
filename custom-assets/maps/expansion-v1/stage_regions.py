#!/usr/bin/env python3
"""Build matching server/client map-index staging files from verified local inputs.
No changes to a live cache, no guessed region or file identifiers.
"""
import argparse
import gzip
import hashlib
import json
import re
import shutil
import struct
import tempfile
from pathlib import Path
from build_maps import ashen, home, progression, export_regions, decode_terrain, decode_locs

KEYS=("home","progression","ashen")
ROW=struct.Struct(">HHH")
# Conservative subset of the current OnDemandFetcher.getMapCount allowed IDs.
# Use only ids 1..3535 or explicitly accepted Soul Wars range (none disabled).
ALLOWED=tuple(range(1,3536))+tuple(range(3700,3841))


def index_read(path):
    content=path.read_bytes()
    if len(content)<2:
        raise ValueError("Map index too short")
    count=struct.unpack_from(">H",content)[0]
    if len(content)!=2+count*ROW.size:
        raise ValueError("Unexpected map index size")
    rows=list(ROW.iter_unpack(content[2:]))
    if len({r[0] for r in rows})!=len(rows):
        raise ValueError("Duplicate region IDs in source map index")
    return rows


def index_write(path,rows):
    if len(rows)>65535:
        raise ValueError("Map index count exceeds format")
    path.write_bytes(struct.pack(">H",len(rows))+b"".join(ROW.pack(*r) for r in rows))
    if index_read(path)!=rows:
        raise ValueError("Map index verification failed")


def occupied_server(directory):
    if not directory.is_dir():
        raise ValueError("Server clipping map directory does not exist")
    candidates=[]
    for item in directory.iterdir():
        if item.is_file() and re.fullmatch(r"\d+\.gz",item.name,re.I):
            candidates.append(int(item.stem))
    if not candidates:
        raise ValueError("No numbered server map files found; verify source path")
    return set(candidates)


def origins_parse(specs):
    result={}
    for spec in specs:
        key,x,y=spec.split(":")
        if key not in KEYS or key in result:
            raise ValueError("Invalid/duplicate map key in origin")
        result[key]=(int(x),int(y))
    if set(result)!=set(KEYS):
        raise ValueError("Provide explicit origins for all three maps")
    return result


def allocate(server, client, occupied, capacity, origins):
    regions={r[0] for r in server+client}
    used={id for _,a,b in server+client for id in (a,b)} | set(occupied)
    free=[i for i in ALLOWED if i<capacity and i not in used]
    if len(free)<24:
        raise ValueError("Not enough collision-free, client-accepted cache slots; no files written")
    assigned=[]
    for key in KEYS:
        x,y=origins[key]
        if not (1<=x<=254 and 1<=y<=254):
            raise ValueError("Map origin must accommodate a 2x2 region square")
        for dx in range(2):
            for dy in range(2):
                rx,ry=x+dx,y+dy
                if 75<=rx<=127 and 15<=ry<=255:
                    raise ValueError("Map overlaps dynamic instance allocation range")
                rid=(rx<<8)|ry
                if rid in regions:
                    raise ValueError("Region collides with existing/assigned region")
                regions.add(rid)
                assigned.append((key,dx,dy,rid,free.pop(0),free.pop(0)))
    return assigned


def stage(server_index, client_index, server_maps, inventory, palette, origins, target):
    server=index_read(server_index)
    client=index_read(client_index)
    data=json.loads(inventory.read_text())
    if data.get("verified_complete_index4_inventory") is not True:
        raise ValueError("Require explicitly verified complete client map-file inventory")
    if data.get("client_map_index_sha256")!=hashlib.sha256(client_index.read_bytes()).hexdigest():
        raise ValueError("Inventory is not tied to this client map index")
    client_files=data.get("occupied_map_file_ids")
    capacity=data.get("client_map_slot_count")
    if (not isinstance(client_files,list) or type(capacity)!=int or not 1<=capacity<=65536
            or any(type(i)!=int or not 0<=i<capacity for i in client_files)):
        raise ValueError("Invalid cache inventory or client map slot count")
    # Index capacity should reflect actual map version/CRC tables, not only disk length.
    if not {i for _,a,b in client for i in (a,b) if i!=65535}.issubset(set(client_files)):
        raise ValueError("Inventory omits client-index-referenced map file IDs")
    assignments=allocate(server,client,occupied_server(server_maps)|set(client_files),capacity,origins)
    if target.exists():
        raise ValueError("Output directory already exists")
    target.parent.mkdir(parents=True,exist_ok=True)
    temp=Path(tempfile.mkdtemp(prefix=".map-staging-",dir=target.parent))
    try:
        original=[m.serial() for m in (home(),progression(),ashen())]
        export_regions(original,json.loads(palette.read_text()),temp/"local")
        new=[(rid,terrain,objects) for _,_,_,rid,terrain,objects in assignments]
        index_write(temp/"server_map_index",server+new)
        index_write(temp/"client_map_index",client+new)
        numbered=temp/"maps"
        numbered.mkdir()
        manifest=[]
        for key,dx,dy,rid,terrain,objects in assignments:
            for label,id,decoder in (("terrain",terrain,decode_terrain),("objects",objects,decode_locs)):
                raw=(temp/"local"/key/f"local_{dx}_{dy}_{label}.gz").read_bytes()
                decoder(gzip.decompress(raw))
                (numbered/f"{id}.gz").write_bytes(raw)
            manifest.append({"map":key,"local_quadrant":[dx,dy],"region_id":rid,
                             "world_tile_origin":[(rid>>8)*64,(rid&255)*64],
                             "terrain_file_id":terrain,"objects_file_id":objects})
        points={}
        for map_data in original:
            x,y=origins[map_data["key"]]
            points[map_data["key"]]=[
                {**p,"world_x":x*64+p["x"],"world_y":y*64+p["y"]}
                for p in map_data["points"]+map_data["npc_spawn_candidates"]]
        (temp/"integration_manifest.json").write_text(json.dumps({
            "staging_only":True,"source_index_sha256":{
                "server":hashlib.sha256(server_index.read_bytes()).hexdigest(),
                "client":hashlib.sha256(client_index.read_bytes()).hexdigest()},
            "regions":manifest,"candidate_points":points},indent=2)+"\n")
        shutil.rmtree(temp/"local")
        if target.exists():
            raise ValueError("Output target already exists")
        temp.rename(target)
    finally:
        if temp.exists():
            shutil.rmtree(temp)
    print("Staged 12 region rows and 24 cache payloads. No live files written.")


def main():
    p=argparse.ArgumentParser(description=__doc__)
    for arg in ("server-index","client-index","server-maps","inventory","palette","out"):
        p.add_argument("--"+arg,type=Path,required=True)
    p.add_argument("--origin",action="append",required=True,help="Explicit map_key:region_x:region_y (repeat for all three maps)")
    a=p.parse_args()
    stage(a.server_index,a.client_index,a.server_maps,a.inventory,a.palette,origins_parse(a.origin),a.out)


if __name__=="__main__":
    main()
