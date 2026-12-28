#!/usr/bin/env python3
"""Two large original dungeon layouts. Read-only source and legacy-local encoding."""
import argparse,collections,gzip,json,math,sys
from pathlib import Path
here=Path(__file__).resolve().parent
for d in (here,here.parent/"maps"/"expansion-v1",here.parent/"map_expansion"):
 if (d/"build_maps.py").is_file():sys.path.insert(0,str(d));break
import build_maps as b
SIZE=192
b.SIZE=SIZE
b.THEMES["aetherdeep"]={**b.THEMES["ashen"],"crystal":(83,64,127),"snow":(143,111,172)}
b.THEMES["verdant"]={**b.THEMES["progression"],"lava":(217,83,24)}
def spawn(m,name,cx,cy,r=9,n=8):
 for i in range(n):
  a=2*math.pi*i/n;m.spawn_points.append({"name":name,"x":round(cx+r*math.cos(a)),"y":round(cy+r*math.sin(a)),"plane":0})
def chamber(m,name,cx,cy,rx,ry,t,kind):
 m.ellipse(cx,cy,rx+3,ry+3,"wall");m.ellipse(cx,cy,rx,ry,t);m.ellipse(cx,cy,max(4,rx-5),max(4,ry-5),"plaza")
 m.point(kind,name,cx,cy);m.label(name,cx,cy+ry-3)
def aetherdeep():
 m=b.Map("aetherdeep","Aetherdeep Catacombs",8824)
 m.rect(2,2,189,189,"cliff");m.ellipse(96,98,91,89,"ash")
 # Rivers form separate dungeon islands. Broad stone causeways join the rooms.
 m.road([(5,50),(45,47),(76,56),(110,48),(149,55),(186,48)],9,"lava")
 m.road([(5,110),(39,115),(68,106),(103,114),(139,108),(187,113)],8,"lava")
 m.road([(5,156),(55,162),(89,153),(132,160),(186,155)],7,"lava")
 m.road([(96,6),(96,25),(96,62),(96,92),(96,126),(96,173)],5,"stone")
 m.point("entry","Sunken Gate",96,12);m.label("Sunken Gate",96,16)
 chamber(m,"Supply Atrium",96,30,20,13,"stone","rest")
 for name,x,y,rx,ry in [("Obsidian Forge",42,77,25,19),("Vault of Echoes",150,77,25,19),("Rune Gallery",42,133,25,18),("Ember Archive",150,133,25,18)]:
  chamber(m,name,x,y,rx,ry,"crystal","encounter");m.road([(x,y),(96,y)],4,"stone");spawn(m,name+" guard",x,y,10,10)
  m.ring(x,y,rx-2,"obsidian_spire",30);m.ring(x,y,rx-6,"molten_lantern",45)
  for j in range(5):m.add("ruined_column",x-16+8*j,y-ry+4)
 chamber(m,"Broken Sanctum",96,103,15,11,"stone","checkpoint")
 m.road([(96,12),(96,174)],4,"stone")
 chamber(m,"Obsidian Warden",96,174,30,12,"stone","boss");m.ellipse(96,174,18,8,"stone");m.road([(96,150),(96,174)],4,"stone")
 m.ring(96,174,20,"iron_brazier",30);m.point("reward","Warden Treasury",143,174);m.road([(96,174),(143,174)],4)
 m.point("exit","Escape Portal",170,174);m.road([(143,174),(170,174)],3)
 for x in (88,104):
  for y in range(15,170,8):m.add("iron_brazier",x,y)
 for x in range(16,178,9):
  for y in (44,59,102,122,148,164):m.add("basalt_boulder",x,y)
 m.scatter(["obsidian_spire","crystal_cluster","broken_column","embers"],{"ash","cliff"},550,(4,4,187,187))
 m.scatter(["ruined_column","crystal_cluster","stone_statue"],{"crystal","stone"},155,(12,12,180,180))
 return m
def verdant():
 m=b.Map("verdant","Verdant Rift & Astral Observatory",17391)
 m.rect(2,2,189,189,"forest");m.ellipse(96,97,91,90,"grass")
 # Water and cliff terraces protect large combat yards; bridged routes and gardens.
 m.road([(8,47),(48,59),(79,51),(112,61),(149,51),(184,46)],8,"water")
 m.road([(8,114),(38,108),(82,118),(121,106),(158,114),(183,109)],7,"water")
 m.ellipse(96,97,19,24,"water");m.ellipse(96,97,9,14,"cliff")
 m.road([(96,9),(96,28),(96,54),(96,79),(96,97),(96,128),(96,165)],5,"road")
 m.point("entry","Rift Trailhead",96,12);m.label("Rift Trailhead",96,15)
 chamber(m,"Herbalist Camp",96,29,23,13,"garden","rest")
 for name,x,y,rx,ry,kind in [("Jade Canopy",41,78,26,21,"garden"),("Quartz Cavern",150,78,24,21,"crystal"),("Colossus Grove",41,140,27,23,"garden"),("Astral Ruins",150,140,27,23,"snow")]:
  chamber(m,name,x,y,rx,ry,kind,"boss" if "Colossus" in name else "encounter")
  m.road([(x,y),(96,y)],4,"wood" if kind=="garden" else "stone")
  if "Colossus" not in name:spawn(m,name+" mob",x,y,10,10)
  m.ring(x,y,rx-2,"oak_tree" if kind=="garden" else "crystal_cluster",30)
  m.ring(x,y,rx-7,"camp_lantern" if kind=="garden" else "waystone",45)
  for j in range(6):m.add("herb_planter" if kind=="garden" else "ruined_column",x-16+6*j,y-ry+5)
 m.road([(96,12),(96,173)],4,"wood")
 m.ellipse(96,98,9,8,"plaza");m.point("checkpoint","Moonbridge",96,98);m.label("Moonbridge",96,106);m.ring(96,98,7,"waystone",60)
 chamber(m,"Astral Leviathan",96,173,29,14,"crystal","boss");m.ellipse(96,173,17,8,"plaza");m.road([(96,151),(96,173)],4,"stone")
 m.point("reward","Astral Treasury",151,175);m.road([(96,173),(151,175)],4,"stone")
 m.point("exit","Return Portal",174,175);m.road([(151,175),(174,175)],3,"stone")
 for x in (88,104):
  for y in range(16,170,8):m.add("camp_lantern",x,y)
 m.scatter(["oak_tree","pine_tree","boulder","wildflowers","shrub"],{"forest","grass"},750,(4,4,187,187))
 m.scatter(["herb_planter","crystal_cluster","flower_bed","ice_spire","ruined_column"],{"garden","crystal","snow"},230,(9,9,183,183))
 return m
def protected_layout(m):
 d=m.serial();d["stats"]["regions"]=(SIZE//64)**2
 # Reserve three-tile radius around anchors and clear route centerlines.
 reserved={(p["x"]+dx,p["y"]+dy) for p in d["points"]+d["npc_spawn_candidates"] for dx in range(-2,3) for dy in range(-2,3)}
 d["details"]=[p for p in d["details"] if (p["x"],p["y"]) not in reserved and d["tiles"][p["y"]][p["x"]] not in ("road","wood","plaza")]
 # Treat all remaining one-tile scenery markers as blocked during source traversal QA.
 blocked={(p["x"],p["y"]) for p in d["details"]};start=next(p for p in d["points"] if p["kind"]=="entry");seed=(start["x"],start["y"])
 def reach(blocked):
  q=collections.deque([seed]);seen={seed}
  while q:
   x,y=q.popleft()
   for nx,ny in ((x+1,y),(x-1,y),(x,y+1),(x,y-1)):
    if (nx,ny) not in seen and (nx,ny) not in blocked and m.walkable(nx,ny):seen.add((nx,ny));q.append((nx,ny))
  return seen
 seen=reach(blocked);anchors={(p["x"],p["y"]) for p in d["points"]+d["npc_spawn_candidates"]}
 if not anchors<=seen:
  raise ValueError("Scenery blocks a required encounter")
 assert all((p["x"],p["y"]) not in blocked for p in d["points"]+d["npc_spawn_candidates"])
 d["stats"]["scenery_markers"]=len(d["details"]);d["stats"]["reachable_with_one_tile_scenery_blocking"]=len(seen);d["stats"]["all_anchors_accessible"]=True
 return d
def validate_codec(d,floors,objects,out=None):
 for rx in range(SIZE//64):
  for ry in range(SIZE//64):
   land=b.terrain_bytes(d,rx,ry,floors);loc=b.locations_bytes(d,rx,ry,objects)
   t=b.decode_terrain(land);l=b.decode_locs(loc);assert len(t)==16384
   expected=[]
   for p in d["details"]:
    obj=objects[p["kind"]]
    if p["x"]//64==rx and p["y"]//64==ry and obj is not None:expected.append((obj["id"],(p["plane"]<<12)|((p["x"]%64)<<6)|(p["y"]%64),(obj["type"]<<2)|p["rotation"]))
   assert sorted(l)==sorted(expected)
   for x in range(64):
    for y in range(64):
     gx,gy=rx*64+x,ry*64+y;terrain=d["tiles"][gy][gx];assert t[x*64+y]==(floors[terrain],int(terrain in d["blocked_terrain"]),d["height_octets"][gy][gx])
   if out:
    out.mkdir(parents=True,exist_ok=True)
    for n,payload in [("terrain",land),("objects",loc)]:(out/f"local_{rx}_{ry}_{n}.gz").write_bytes(gzip.compress(payload,mtime=0))
def main():
 p=argparse.ArgumentParser(description=__doc__);p.add_argument("--out",type=Path,required=True);p.add_argument("--palette",type=Path);a=p.parse_args()
 maps=[protected_layout(m) for m in (aetherdeep(),verdant())]
 floors=sorted({t for d in maps for row in d["tiles"] for t in row});objects=sorted({x["kind"] for d in maps for x in d["details"]})
 for d in maps:validate_codec(d,{n:i+1 for i,n in enumerate(floors)},{n:{"id":i+1,"type":10} for i,n in enumerate(objects)})
 verified=None
 if a.palette:
  verified=json.loads(a.palette.read_text())
  if verified.get("verified_against_target_cache") is not True:raise ValueError("Palette not verified against target cache")
  for t in floors:
   if type(verified["underlays"].get(t)) is not int or not 1<=verified["underlays"][t]<=174:raise ValueError("Invalid underlay "+t)
  for k in objects:
   if k not in verified["objects"]:raise ValueError("Missing object "+k)
   v=verified["objects"][k]
   if v is not None and (type(v.get("id")) is not int or not 0<=v["id"]<=32766 or type(v.get("type")) is not int or not 0<=v["type"]<=22):raise ValueError("Invalid object "+k)
 a.out.mkdir(parents=True,exist_ok=False)
 for d in maps:
  (a.out/(d["key"]+"_192x192.json")).write_text(json.dumps(d,separators=(",",":"))+"\n")
  if verified:validate_codec(d,verified["underlays"],verified["objects"],a.out/"raw_regions"/d["key"])
 (a.out/"palette_TEMPLATE.json").write_text(json.dumps({"verified_against_target_cache":False,"underlays":{k:None for k in floors},"objects":{k:None for k in objects}},indent=2)+"\n")
 stats={d["key"]:d["stats"] for d in maps};(a.out/"validation.json").write_text(json.dumps(stats,indent=2)+"\n");print(json.dumps(stats,indent=2))
if __name__=="__main__":main()
