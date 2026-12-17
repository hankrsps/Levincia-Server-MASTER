#!/usr/bin/env python3
"""Generate an original 64x64 terrain/loc region for Levincia (317 byte-opcode format)."""
from pathlib import Path
from collections import deque, defaultdict
import gzip, json, math, struct

REGION_ID = 28000
TERRAIN_ID, OBJECT_ID = 3489, 3490
SIZE = 64
ROOMS = {
    "entry": {"bounds": (26,2,37,11), "cut": 1, "spawn": (31,6), "base": 139, "accent": 149},
    "faultkeeper": {"bounds": (3,12,25,32), "cut": 3, "spawn": (14,16), "boss": (14,23), "base": 139, "accent": 122},
    "oracle": {"bounds": (38,12,60,32), "cut": 3, "spawn": (49,16), "boss": (49,23), "base": 118, "accent": 149},
    "heart": {"bounds": (19,35,44,53), "cut": 4, "spawn": (31,38), "boss": (31,46), "base": 139, "accent": 149},
    "vault": {"bounds": (26,56,37,62), "cut": 1, "spawn": (31,58), "base": 149, "accent": 122},
}
PORTALS = [
    [(26,7),(14,7),(14,12)],
    [(25,23),(38,23)],
    [(50,32),(50,44),(44,44)],
    [(31,53),(31,56)],
]
# Decorations reference existing, non-interactive one-tile object definitions.
# Shape 10 (ground models) and shape 0 (stone wall). No lootable or resource objects.
DECORATIONS = {
    711:"Crystal cluster", 712:"Crystal cluster", 713:"Crystal cluster",
    724:"Standing torch", 2440:"Pillar", 2441:"Pillar",
    2141:"Display chest", 24405:"Stone wall",
}

def octagon(x,y,bounds,cut):
    x0,y0,x1,y1 = bounds
    return x0<=x<=x1 and y0<=y<=y1 and min(x-x0,x1-x)+min(y-y0,y1-y)>=cut

def make_layout():
    # ground floor with a recessed, impassable chasm and raised carved platforms
    room_at = {}
    for name,r in ROOMS.items():
        for x in range(SIZE):
            for y in range(SIZE):
                if octagon(x,y,r["bounds"],r["cut"]):
                    if (x,y) in room_at: raise ValueError("Room overlap")
                    room_at[x,y]=name
    bridges=set()
    for path in PORTALS:
        for (x0,y0),(x1,y1) in zip(path,path[1:]):
            assert x0==x1 or y0==y1
            for x in range(min(x0,x1),max(x0,x1)+1):
                for y in range(min(y0,y1),max(y0,y1)+1):
                    for dx,dy in ((0,0),(-1,0),(1,0),(0,-1),(0,1)):
                        if 0<x+dx<63 and 0<y+dy<63 and (x+dx,y+dy) not in room_at:
                            bridges.add((x+dx,y+dy))
    decorations=[]
    # Edge objects on the already blocked exterior (so boss paths stay clear).
    for x,y in sorted(room_at):
        for dx,dy in ((-1,0),(0,1),(1,0),(0,-1)):
            a,b=x+dx,y+dy
            if (a,b) in room_at or (a,b) in bridges or not (1<=a<=62 and 1<=b<=62):
                continue
            # Deterministic alternating crystal and wall sections.
            if (a+b)%7==0:
                entry=(711+(a+2*b)%3,a,b,10,(a+b)%4)
            else:
                # Wall sits on the void side of the chamber perimeter.
                entry=(24405,a,b,0,{(1,0):0,(0,-1):1,(-1,0):2,(0,1):3}[(dx,dy)])
            if not any(e[1:3]==(a,b) for e in decorations): decorations.append(entry)
    # Interior props placed intentionally away from entrances, boss footprints and dodge lanes.
    for i,(x,y) in enumerate([(28,4),(35,4),(28,9),(35,9),
          (7,17),(7,27),(21,17),(21,27),
          (42,17),(42,27),(56,17),(56,27),
          (23,40),(23,48),(40,40),(40,48),
          (28,59),(35,59)]):
        decorations.append((724 if i%2==0 else 2440,x,y,10,i%4))
    for i,(x,y) in enumerate([(9,14),(19,14),(9,30),(19,30),(44,14),(54,14),(44,30),(54,30),
                                (26,37),(37,37),(24,50),(40,50),(30,61),(33,61)]):
        decorations.append((711+i%3,x,y,10,i%4))
    decorations.extend([(2141,31,61,10,2),(2141,32,61,10,2)])
    props={(x,y) for oid,x,y,typ,rot in decorations if typ==10}
    tiles={}
    for x in range(SIZE):
        for y in range(SIZE):
            name=room_at.get((x,y))
            if name:
                r=ROOMS[name]; x0,y0,x1,y1=r["bounds"]
                cx,cy=r.get("boss",r["spawn"])
                edge=any((x+dx,y+dy) not in room_at for dx,dy in ((1,0),(-1,0),(0,1),(0,-1)))
                dist=max(abs(x-cx),abs(y-cy))
                accent=edge or dist in (4,7) or (name=="oracle" and x==49) or (name=="heart" and (x==31 or y==46))
                underlay=r["accent"] if accent else r["base"]
                tiles[x,y]={"zone":name,"floor":underlay,"blocked":(x,y) in props,"height":35}
            elif (x,y) in bridges:
                tiles[x,y]={"zone":"sealed_bridge","floor":149,"blocked":True,"height":32}
            else:
                tiles[x,y]={"zone":"chasm","floor":122,"blocked":True,"height":6}
    return tiles, sorted(decorations)

def terrain_bytes(tiles):
    out=bytearray()
    for z in range(4):
        for x in range(SIZE):
            for y in range(SIZE):
                if z:
                    # No traversable upper planes.
                    out.extend((50,1,30))
                    continue
                tile=tiles[x,y]
                out.append(tile["floor"]+81)
                if tile["blocked"]: out.append(50)
                out.extend((1,tile["height"]))
    return bytes(out)

def smart(value):
    if not 0<=value<=32767: raise ValueError(f"Unsupported smart {value}")
    return bytes([value]) if value<128 else struct.pack(">H",value+32768)

def objects_bytes(objects):
    groups=defaultdict(list)
    for oid,x,y,shape,rotation in objects: groups[oid].append((x*64+y,shape,rotation))
    out=bytearray(); last_id=-1
    for oid,entries in sorted(groups.items()):
        out+=smart(oid-last_id); last_id=oid
        previous=0
        for pos,shape,rotation in sorted(entries):
            out+=smart(pos-previous+1); out.append((shape<<2)|rotation); previous=pos
        out.append(0)
    out.append(0)
    return bytes(out)

def verify_layout(tiles,objects):
    # Each chamber independently navigable, no unintentional cross-chamber walk path.
    for name,r in ROOMS.items():
        allowed={p for p,t in tiles.items() if t["zone"]==name and not t["blocked"]}
        start=r["spawn"]; assert start in allowed, (name,start)
        if "boss" in r:
            bx,by=r["boss"]
            assert all((x,y) in allowed for x in range(bx-1,bx+3) for y in range(by-1,by+3)),name
        visited={start};queue=deque([start])
        while queue:
            x,y=queue.popleft()
            for p in ((x+1,y),(x-1,y),(x,y+1),(x,y-1)):
                if p in allowed and p not in visited:visited.add(p);queue.append(p)
        assert visited==allowed,(name,len(visited),len(allowed))
    assert all(t["blocked"] for t in tiles.values() if t["zone"] in ("chasm","sealed_bridge"))
    # Every object anchor matches its model type, no duplicate anchor/type.
    keys=[(x,y,0 if s==0 else 2) for _,x,y,s,r in objects]
    assert len(keys)==len(set(keys))
    assert all(0<x<63 and 0<y<63 for _,x,y,_,_ in objects)

def decode_terrain(raw):
    p=0;decoded={}
    for z in range(4):
        for x in range(SIZE):
            for y in range(SIZE):
                floor=0;flag=0;h=None
                while True:
                    op=raw[p];p+=1
                    if op==0:break
                    if op==1:h=raw[p];p+=1;break
                    if op<=49:p+=1
                    elif op<=81:flag=op-49
                    else:floor=op-81
                decoded[z,x,y]=(floor,flag,h)
    assert p==len(raw)
    return decoded

def decode_objects(raw):
    p=0;oid=-1;result=[]
    def read():
        nonlocal p
        v=raw[p];p+=1
        if v>=128:v=(v<<8|raw[p])-32768;p+=1
        return v
    while (delta:=read()):
        oid+=delta;pos=0
        while (inc:=read()):
            pos+=inc-1; settings=raw[p];p+=1
            assert pos>>12==0
            result.append((oid,(pos>>6)&63,pos&63,settings>>2,settings&3))
    assert p==len(raw)
    return sorted(result)

def generate(destination):
    destination=Path(destination);destination.mkdir(parents=True,exist_ok=True)
    tiles,objects=make_layout();verify_layout(tiles,objects)
    terrain=terrain_bytes(tiles);loc=objects_bytes(objects)
    check=decode_terrain(terrain)
    for (x,y),tile in tiles.items():
        assert check[0,x,y]==(tile["floor"],int(tile["blocked"]),tile["height"])
    assert decode_objects(loc)==objects
    for id_,raw in ((TERRAIN_ID,terrain),(OBJECT_ID,loc)):
        (destination/f"{id_}.gz").write_bytes(gzip.compress(raw,compresslevel=9,mtime=0))
    manifest={"region_id":REGION_ID,"terrain_id":TERRAIN_ID,"object_id":OBJECT_ID,"size":SIZE,
              "rooms":ROOMS,"bridges":PORTALS,"decorations":DECORATIONS,"object_count":len(objects),
              "walkable_tiles":sum(not t["blocked"] for t in tiles.values())}
    (destination/"meridian_map.json").write_text(json.dumps(manifest,indent=2)+"\n")
    print(f"Generated region {REGION_ID}: {manifest['walkable_tiles']} walkable tiles, {len(objects)} objects; terrain and loc round-trip verified.")
    return tiles,objects

if __name__=="__main__":
    import argparse
    parser=argparse.ArgumentParser();parser.add_argument("--out",default=str(Path(__file__).resolve().parents[1]/"mapfiles"));args=parser.parse_args()
    generate(args.out)
