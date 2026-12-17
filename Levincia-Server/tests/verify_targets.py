"""Verify the nine targets against the actual Levincia server snapshot."""
import json,re,sys
from pathlib import Path
from collections import defaultdict
root=Path(sys.argv[1]).resolve()
rules=Path(__file__).resolve().parents[1]/'src/main/java/com/ruse/world/content/expeditions/ExpeditionRules.java'
targets=re.findall(r'^\s*\w+\((\d+), "([^"]+)", "([^"]+)"\)[,;]',rules.read_text(),re.M)
assert len(targets)==9 and len({i for i,_,_ in targets})==9
defs=defaultdict(list)
for d in json.loads((root/'data/def/json/npc_definitions.json').read_text()):defs[d['id']].append(d)
spawns=defaultdict(list)
for s in json.loads((root/'data/def/json/world_npcs.json').read_text()):
 if s['position']['z']==0:spawns[s['npc-id']].append(s['position'])
teleports=defaultdict(list)
txt=(root/'src/main/java/com/ruse/world/content/TeleportInterface.java').read_text()
for name,i,x,y,z in re.findall(r'\("([^"]+)",\s*(\d+),\s*new int\[\]\{\s*(\d+),\s*(\d+),\s*(\d+)\s*\}',txt):
 teleports[int(i)].append((name,int(x),int(y),int(z)))
for i,name,menu in targets:
 i=int(i); d=defs[i][-1]; assert d['attackable'] and d['hitpoints']>0 and d['respawn']>0 and spawns[i]
 nearby=[(n,min(max(abs(x-p['x']),abs(y-p['y'])) for p in spawns[i])) for n,x,y,z in teleports[i] if z==0]
 good=[(n,dist) for n,dist in nearby if dist<=25]
 assert good, (i,name,nearby)
 assert any(n.lower() in menu.lower() for n,_ in good), (name,menu,good)
 print(f'{i} {name}: {len(spawns[i])} normal-plane configured spawns, nearby menu {good[0][0]} ({good[0][1]} tiles)')
print("PASS: nine route targets checked against NPC definitions, natural spawn coordinates, and actual teleport menu coordinates.")
