"""Confirm referenced NPC definitions, source region cache data and terrain flags."""
from pathlib import Path
import gzip, json, re, struct, sys
root=Path(sys.argv[1]).resolve()
src=Path(__file__).resolve().parents[1]/'src/main/java/com/ruse/world/content/arenas'
rules=(src/'ArenaRules.java').read_text()
ids=[int(v) for v in re.search(r'VALID_IDS = \{([^}]+)\}',rules).group(1).split(',')]
defs={d['id']:d for d in json.loads((root/'data/def/json/npc_definitions.json').read_text())}
for id in ids:
    d=defs[id];assert d['attackable'] and d['hitpoints']>0
    print(id,d['name'],'available')
clipping=root/'data/clipping'
raw=(clipping/'map_index').read_bytes()
size=struct.unpack_from('>H',raw)[0]
indices={r:(m,l) for r,m,l in struct.iter_unpack('>HHH',raw[2:2+size*6])}
arena=(src/'ChallengeArena.java').read_text()
cx,cy=map(int,re.search(r'super\(DestroyMode\.MANUAL, (\d+), (\d+), 8, 8\)',arena).groups())
map_id,loc_id=indices[cx//8<<8|cy//8]
b=gzip.decompress((clipping/'maps'/f'{map_id}.gz').read_bytes())
flags=[[[0]*64 for _ in range(64)] for _ in range(4)]
i=0
for z in range(4):
 for x in range(64):
  for y in range(64):
   while True:
    o=b[i];i+=1
    if o==0:break
    if o==1:i+=1;break
    if o<=49:i+=1
    elif o<=81:flags[z][x][y]=o-49
assert i<=len(b)
tiles=[tuple(map(int,m)) for m in re.findall(r'\{(\d+),(\d+)\}',re.search(r'TILES = (.*?);',arena).group(1))]
tiles += [(45,21),(45,16)]
# Decode object anchor locations. Real client/server collision and full model footprint
# still need a live test; this simply rules out obvious bad terrain and object anchors.
b=gzip.decompress((clipping/'maps'/f'{loc_id}.gz').read_bytes());i=0
def smart():
 global i
 if b[i]<128:n=b[i];i+=1;return n
 n=(b[i]<<8|b[i+1])-32768;i+=2;return n
objects=set();obj=-1
while True:
 delta=smart()
 if not delta:break
 obj+=delta;data=0
 while True:
  delta=smart()
  if not delta:break
  data+=delta-1;z=data>>12;x=(data>>6)&63;y=data&63;i+=1
  if flags[1][x][y]&2:z-=1
  if z==0:objects.add((x,y))
for x,y in tiles:
 assert flags[0][x][y]&1==0 and flags[1][x][y]&2==0,(x,y)
 assert not any((i,j) in objects for i in range(x-1,x+2) for j in range(y-1,y+2)),(x,y)
 print(f'tile ({x},{y}) has clear terrain and no nearby object anchors')
print('PASS: nine NPC definitions and eight source-region tiles; live clipping/combat test still required.')
