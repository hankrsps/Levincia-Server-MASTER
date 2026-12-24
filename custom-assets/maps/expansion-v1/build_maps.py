#!/usr/bin/env python3
"""Original Levincia map expansion — source layouts and offline legacy region encoder.
No live cache writes. Python 3 standard library; optional preview.py renders source."""
import argparse, collections, gzip, json, math, random, struct
from pathlib import Path

SIZE=128
THEMES={
 "home":{"grass":(62,91,67),"forest":(37,63,47),"stone":(120,131,132),"road":(164,151,123),"water":(37,89,111),"garden":(83,115,69),"sand":(163,139,91),"wall":(53,65,69),"roof":(99,62,48),"wood":(118,86,60),"plaza":(153,151,129),"cliff":(74,80,76),"field":(91,112,56)},
 "progression":{"grass":(56,83,62),"forest":(32,62,48),"stone":(104,116,119),"road":(134,127,109),"water":(35,82,106),"garden":(76,99,64),"sand":(155,134,86),"wall":(51,59,67),"roof":(91,70,68),"wood":(109,81,59),"plaza":(131,131,116),"cliff":(68,76,80),"field":(106,118,72),"snow":(149,189,205),"crystal":(59,79,106),"ash":(98,81,81)},
 "ashen":{"grass":(57,67,54),"forest":(37,48,43),"stone":(100,100,104),"road":(132,123,109),"water":(46,56,68),"garden":(76,76,56),"sand":(156,105,62),"wall":(52,46,56),"roof":(79,46,44),"wood":(115,76,52),"plaza":(118,109,107),"cliff":(55,51,57),"field":(92,72,57),"lava":(217,83,24),"ash":(83,72,73)}
}
BLOCKED={"water","forest","wall","roof","cliff","lava"}
class Map:
 def __init__(self,key,name,seed):
  self.key=key;self.name=name;self.rng=random.Random(seed)
  self.tiles=[["cliff"]*SIZE for _ in range(SIZE)]
  self.heights=[[12]*SIZE for _ in range(SIZE)]
  self.props=[];self.labels=[];self.points=[];self.spawn_points=[];self.occupied=set()
 def set(self,x,y,t,h=None):
  if 0<=x<SIZE and 0<=y<SIZE:
   self.tiles[y][x]=t
   self.heights[y][x]=h if h is not None else (6 if t in ("water","lava") else 18 if t in ("wall","cliff","roof") else 12)
 def rect(self,x0,y0,x1,y1,t):
  for y in range(y0,y1+1):
   for x in range(x0,x1+1):self.set(x,y,t)
 def ellipse(self,cx,cy,rx,ry,t):
  for y in range(max(0,int(cy-ry)),min(SIZE,int(cy+ry)+1)):
   for x in range(max(0,int(cx-rx)),min(SIZE,int(cx+rx)+1)):
    if ((x-cx)/rx)**2+((y-cy)/ry)**2<=1:self.set(x,y,t)
 def road(self,pts,width,t="road"):
  for (a,b),(c,d) in zip(pts,pts[1:]):
   n=max(abs(c-a),abs(d-b),1)
   for i in range(n+1):
    x=round(a+(c-a)*i/n);y=round(b+(d-b)*i/n)
    self.ellipse(x,y,width,width,t)
 def label(self,name,x,y):self.labels.append({"name":name,"x":x,"y":y})
 def point(self,kind,name,x,y):self.points.append({"kind":kind,"name":name,"x":x,"y":y})
 def add(self,kind,x,y,rotation=0):
  # Each symbolic detail is one reserved source tile; real footprint requires verification.
  if not (1<=x<SIZE-1 and 1<=y<SIZE-1) or (x,y) in self.occupied:return False
  if any(p["x"]==x and p["y"]==y for p in self.points):return False
  self.props.append({"kind":kind,"x":x,"y":y,"plane":0,"rotation":rotation})
  self.occupied.add((x,y));return True
 def scatter(self,kinds,terrains,count,box):
  x0,y0,x1,y1=box;added=0
  for _ in range(count*25):
   if added>=count:break
   x=self.rng.randint(x0,x1);y=self.rng.randint(y0,y1)
   if self.tiles[y][x] in terrains and self.add(self.rng.choice(kinds),x,y,self.rng.randrange(4)):added+=1
 def room(self,cx,cy,rx,ry,terrain,door="south"):
  self.rect(cx-rx,cy-ry,cx+rx,cy+ry,"wall")
  self.rect(cx-rx+2,cy-ry+2,cx+rx-2,cy+ry-2,terrain)
  if door in ("south","both"):self.rect(cx-2,cy-ry,cx+2,cy-ry+2,terrain)
  if door in ("north","both"):self.rect(cx-2,cy+ry-2,cx+2,cy+ry,terrain)
  if door=="east":self.rect(cx+rx-2,cy-2,cx+rx,cy+2,terrain)
  if door=="west":self.rect(cx-rx,cy-2,cx-rx+2,cy+2,terrain)
 def ring(self,cx,cy,r,kind,step=30):
  for angle in range(0,360,step):
   a=math.radians(angle); self.add(kind,round(cx+r*math.cos(a)),round(cy+r*math.sin(a)),(angle//90)%4)
 def walkable(self,x,y):return 0<=x<SIZE and 0<=y<SIZE and self.tiles[y][x] not in BLOCKED
 def validate(self):
  assert len(self.tiles)==SIZE and all(len(r)==SIZE for r in self.tiles)
  assert all(t in THEMES[self.key] for row in self.tiles for t in row)
  assert len(self.occupied)==len(self.props)
  start=next(p for p in self.points if p["kind"]=="entry")
  seed=(start["x"],start["y"]); assert self.walkable(*seed)
  q=collections.deque([seed]); seen={seed}
  while q:
   x,y=q.popleft()
   for nx,ny in ((x+1,y),(x-1,y),(x,y+1),(x,y-1)):
    if (nx,ny) not in seen and self.walkable(nx,ny):
     seen.add((nx,ny));q.append((nx,ny))
  for p in self.points+self.spawn_points:
   assert (p["x"],p["y"]) in seen,(self.key,"inaccessible",p)
  assert all(not self.walkable(x,y) for x in range(SIZE) for y in (0,SIZE-1))
  assert all(not self.walkable(x,y) for y in range(SIZE) for x in (0,SIZE-1))
  assert len(seen)==sum(t not in BLOCKED for row in self.tiles for t in row)
  return {"tiles":SIZE**2,"regions":4,"terrain_walkable":sum(t not in BLOCKED for row in self.tiles for t in row),"reachable_from_entry":len(seen),"scenery_markers":len(self.props),"landmarks":len(self.labels),"points":len(self.points),"spawn_candidates":len(self.spawn_points)}
 def serial(self):
  # Enforce that all marked traversal surfaces are in the entry component.
  start=next(p for p in self.points if p["kind"]=="entry")
  seen={(start["x"],start["y"])};q=collections.deque(seen)
  while q:
   x,y=q.popleft()
   for nx,ny in ((x+1,y),(x-1,y),(x,y+1),(x,y-1)):
    if (nx,ny) not in seen and self.walkable(nx,ny):
     seen.add((nx,ny));q.append((nx,ny))
  for y in range(SIZE):
   for x in range(SIZE):
    if self.walkable(x,y) and (x,y) not in seen:self.set(x,y,"cliff")
  reserved={(p["x"],p["y"]) for p in self.points+self.spawn_points}
  self.props=[p for p in self.props if (p["x"],p["y"]) not in reserved]
  self.occupied={(p["x"],p["y"]) for p in self.props}
  data={"schema":1,"key":self.key,"name":self.name,"width":SIZE,"height":SIZE,"origin":"local south-west, no world region allocated","tiles":self.tiles,"height_octets":self.heights,"blocked_terrain":sorted(BLOCKED),"details":sorted(self.props,key=lambda p:(p["y"],p["x"])),"landmarks":self.labels,"points":self.points,"npc_spawn_candidates":self.spawn_points,"stats":self.validate()}
  return data
def home():
 m=Map("home","Levincia — Crownreach Capital",142)
 m.rect(2,2,125,125,"forest");m.ellipse(63,64,60,60,"grass")
 # Curved river with crossings; outer gardens and agricultural terraces.
 m.road([(8,100),(22,92),(30,86),(36,72),(31,54),(23,40),(12,26)],5,"water")
 m.road([(63,5),(63,16),(63,36),(63,63),(63,91),(63,119)],4)
 m.road([(10,63),(26,63),(45,63),(63,63),(84,63),(117,63)],4)
 m.rect(29,60,42,66,"wood");m.rect(21,90,34,94,"wood")
 m.ellipse(63,63,18,18,"plaza");m.ellipse(63,63,9,9,"stone");m.ellipse(63,63,4,4,"water");m.ring(63,63,6,"fountain_lantern",45)
 m.point("entry","South Arrival Gate",63,10);m.label("Arrival gate",63,13)
 # Defensive perimeter, inside distinct districts.
 for x in range(15,113):
  if not 57<=x<=69:m.set(x,15,"wall");m.set(x,113,"wall")
 for y in range(15,114):
  if not 57<=y<=69:m.set(15,y,"wall");m.set(113,y,"wall")
 for x,y in [(15,15),(113,15),(15,113),(113,113)]:
  m.rect(x-2,y-2,x+2,y+2,"wall");m.add("watchtower",x,y)
 # civic buildings, open courtyards and skilling spaces
 districts=[("Bank & market",43,84,11,10,"plaza","east"),("Guild hall",84,84,12,10,"stone","west"),("Forge quarter",85,40,12,10,"stone","west"),("Training yard",43,39,11,10,"sand","east"),("Northern sanctuary",63,102,12,8,"plaza","south")]
 for name,x,y,rx,ry,t,door in districts:
  m.room(x,y,rx,ry,t,door)
  m.label(name,x,y);m.point("service",name,x,y)
  if door=="east":m.road([(x+rx,y),(63,y)],2)
  if door=="west":m.road([(x-rx,y),(63,y)],2)
  if door=="south":m.road([(x,y-ry),(x,y-ry-5)],2)
 # Leave north district approach independent of entrance.
 m.road([(63,91),(63,95)],3)
 m.rect(79,98,104,108,"garden");m.label("Herbal gardens",91,104);m.point("service","Herbal gardens",91,104);m.road([(75,102),(91,102)],2)
 m.rect(80,19,105,27,"field");m.label("Harvest terraces",92,23);m.point("service","Harvest terraces",92,23);m.road([(63,23),(92,23)],2)
 m.rect(33,19,52,25,"garden");m.label("Memorial grove",43,22);m.point("service","Memorial grove",43,22);m.road([(43,23),(63,23)],2)
 m.ellipse(100,63,8,8,"plaza");m.label("Portal square",100,63);m.point("service","Portal square",100,63);m.ring(100,63,6,"portal_arch",60)
 for y in list(range(19,51,6))+list(range(76,111,6)):
  for x in (58,68):m.add("street_lantern",x,y)
 for x in range(20,112,7):
  for y in (57,69):m.add("street_lantern",x,y)
 for x in range(37,50,4):
  m.add("market_stall",x,89);m.add("bank_counter",x,79)
 for x in range(78,94,4):m.add("forge_anvil",x,43);m.add("tool_rack",x,36)
 for x in range(37,51,4):m.add("training_dummy",x,34)
 for x in range(82,104,4):m.add("herb_planter",x,106);m.add("farm_crate",x,20)
 m.scatter(["oak_tree","flower_bed","shrub","bench","stone_statue"],{"grass","garden"},185,(17,17,111,111))
 m.scatter(["pine_tree","boulder","wildflowers"],{"forest","grass"},105,(3,3,124,124))
 return m

def progression():
 m=Map("progression","Levincia — The Sixfold Wilds",909)
 m.rect(2,2,125,125,"forest");m.ellipse(64,64,59,59,"grass")
 # large winding six-stage campaign with generous combat yards
 camps=[("I  Verdant Hollow",25,25,"garden"),("II  Dune Outpost",94,25,"sand"),("III  Crystal Grotto",94,64,"crystal"),("IV  Ashen Ruins",94,100,"ash"),("V  Frost Bastion",29,100,"snow"),("VI  Iron Sanctum",28,63,"stone")]
 for name,x,y,t in camps:
  m.ellipse(x,y,20,18,"cliff");m.ellipse(x,y,17,15,t);m.ellipse(x,y,11,8,"plaza")
  m.label(name,x,y+12);m.point("phase",name,x,y)
  for a in range(0,360,45): 
   angle=math.radians(a);sx=round(x+8*math.cos(angle));sy=round(y+5*math.sin(angle))
   m.spawn_points.append({"name":name.split("  ")[0]+" mob anchor","x":sx,"y":sy,"plane":0})
  m.ring(x,y,14,{"garden":"oak_tree","sand":"sandstone_pillar","crystal":"crystal_cluster","ash":"ruined_column","snow":"ice_spire","stone":"iron_brazier"}[t],30)
 # first entry and progression spine
 m.road([(63,6),(63,17),(45,24),(25,25)],3)
 m.road([(25,25),(45,25),(65,25),(94,25),(106,43),(94,64),(94,81),(94,100),(74,112),(51,111),(29,100),(17,83),(28,63)],3,"road")
 m.point("entry","Trailhead",63,10);m.label("Trailhead",63,11)
 m.ellipse(62,65,14,19,"water");m.ellipse(62,65,8,13,"cliff")
 # independent central rest hub via bridge, no phase unlock logic activated.
 m.road([(28,63),(48,63),(62,63),(76,63),(94,64)],3,"wood")
 m.ellipse(62,63,8,8,"plaza");m.point("rest","Campfire Rest",62,63);m.label("Campfire rest",62,70);m.ring(62,63,5,"camp_lantern",60)
 # peripheral scenery, not in fighting cores
 m.scatter(["pine_tree","oak_tree","boulder","shrub"],{"forest","grass"},180,(4,4,123,123))
 m.scatter(["wildflowers","ruined_column","crystal_cluster","ice_spire","sandstone_pillar"],{"garden","crystal","snow","ash","sand","stone"},120,(8,8,120,120))
 for x,y in [(43,25),(66,25),(101,44),(94,82),(68,112),(17,83),(45,63),(79,63)]:m.add("waystone",x,y)
 return m

def ashen():
 m=Map("ashen","Levincia — Cinderfall Citadel",481)
 m.rect(2,2,125,125,"lava");m.ellipse(63,63,58,60,"cliff");m.ellipse(63,63,53,54,"ash")
 # Lava channels carve out a fortified island. Broad bridges join courtyards.
 m.road([(8,49),(30,53),(50,48),(63,45),(87,51),(119,47)],4,"lava")
 m.road([(8,81),(28,76),(50,82),(63,84),(88,79),(120,85)],4,"lava")
 m.road([(63,6),(63,18),(63,42),(63,63),(63,84),(63,108)],4,"stone")
 m.point("entry","Ember Gate",63,12);m.label("Ember gate",63,15)
 m.room(63,27,17,12,"plaza","both")
 m.point("rest","Supply Courtyard",63,27);m.label("Supply courtyard",63,31)
 m.room(28,62,17,11,"stone","east");m.room(98,62,17,11,"stone","west")
 m.road([(45,62),(63,62),(81,62)],4,"stone")
 m.point("encounter","Western Forge",28,62);m.point("encounter","Eastern Furnace",98,62)
 m.label("Western forge",28,67);m.label("Eastern furnace",98,67)
 m.ellipse(63,62,15,13,"plaza");m.ellipse(63,62,6,6,"stone");m.point("checkpoint","Central Gate",63,62);m.label("Central gate",63,72)
 m.room(63,101,27,21,"stone","south")
 m.ellipse(63,101,18,15,"plaza");m.ellipse(63,101,11,9,"stone")
 m.road([(63,81),(63,91),(63,101)],4,"stone")
 m.point("boss","Ashen Sentinel Arena",63,101);m.label("Ashen Sentinel arena",63,110)
 m.ring(63,101,16,"iron_brazier",30);m.ring(63,101,21,"ruined_column",30)
 # loot hall annex and escape exits
 m.room(102,105,10,9,"plaza","west");m.road([(90,100),(92,105),(92,105)],3,"stone")
 m.rect(88,101,94,108,"stone");m.point("reward","Reward Vault",102,105);m.label("Reward vault",102,108)
 m.point("exit","Return Portal",63,116)
 for (x,y) in [(28,62),(98,62)]:
  for a in range(0,360,60):
   v=math.radians(a);m.spawn_points.append({"name":"Forge guard anchor","x":round(x+8*math.cos(v)),"y":round(y+5*math.sin(v)),"plane":0})
 for x,y in [(55,95),(71,95),(55,107),(71,107),(63,101)]:
  m.spawn_points.append({"name":"Arena encounter anchor","x":x,"y":y,"plane":0})
 for y in (22,38,50,55,70,78,91):
  for x in (56,70):m.add("iron_brazier",x,y)
 for x in range(24,103,8):
  for y in (54,70):m.add("molten_lantern",x,y)
 for (cx,cy) in [(28,62),(98,62)]:
  for x in range(cx-10,cx+11,5):m.add("forge_anvil",x,cy-7);m.add("tool_rack",x,cy+7)
 m.scatter(["basalt_boulder","obsidian_spire","broken_column","embers"],{"cliff","ash"},240,(4,4,123,123))
 return m

def smart(n):
 if not 0<=n<=32767:raise ValueError(f"unsupported unsigned smart {n}")
 return bytes([n]) if n<128 else struct.pack(">H",n+32768)

def terrain_bytes(data,rx,ry,floors):
 out=bytearray();blocks=set(data["blocked_terrain"])
 for plane in range(4):
  for lx in range(64):
   for ly in range(64):
    x,y=rx*64+lx,ry*64+ly;t=data["tiles"][y][x]
    if plane==0:
     out.append(81+floors[t])
     if t in blocks:out.append(50) # collision bit 1
     out.extend((1,data["height_octets"][y][x]))
    else:out.extend((50,1,30)) # non-playable upper floors
 return bytes(out)

def locations_bytes(data,rx,ry,objects):
 grouped=collections.defaultdict(list)
 for prop in data["details"]:
  if prop["x"]//64!=rx or prop["y"]//64!=ry:continue
  item=objects[prop["kind"]]
  if item is None:continue
  oid=item["id"];typ=item["type"];rot=prop["rotation"]
  loc=(prop["plane"]<<12)|((prop["x"]%64)<<6)|(prop["y"]%64)
  grouped[oid].append((loc,(typ<<2)|rot))
 out=bytearray();prev_id=-1
 for oid,records in sorted(grouped.items()):
  out.extend(smart(oid-prev_id));prev_id=oid;prev_loc=0
  for loc,info in sorted(records):
   out.extend(smart(loc-prev_loc+1));out.append(info);prev_loc=loc
  out.append(0)
 out.append(0)
 return bytes(out)

def decode_terrain(buf):
 i=0;tiles=[]
 for _ in range(4*64*64):
  floor=0;flags=0;height=None
  while True:
   op=buf[i];i+=1
   if op==0:break
   if op==1:height=buf[i];i+=1;break
   if op<=49:i+=1
   elif op<=81:flags=op-49
   else:floor=op-81
  tiles.append((floor,flags,height))
 assert i==len(buf)
 return tiles

def decode_locs(buf):
 i=0;oid=-1;result=[]
 def read():
  nonlocal i
  if buf[i]<128:n=buf[i];i+=1;return n
  n=struct.unpack_from(">H",buf,i)[0]-32768;i+=2;return n
 while True:
  d=read()
  if d==0:break
  oid+=d;loc=0
  while True:
   d=read()
   if d==0:break
   loc+=d-1;info=buf[i];i+=1;result.append((oid,loc,info))
 assert i==len(buf)
 return result
def export_regions(maps,palette,out):
 floors=palette["underlays"];objects=palette["objects"]
 if not palette.get("verified_against_target_cache",False):raise ValueError("palette must be explicitly verified against your target client/cache")
 # Require explicit mappings; null means consciously omit a prop. IDs are not invented.
 for d in maps:
  for row in d["tiles"]:
   for t in row:
    if not isinstance(floors.get(t),int) or not 1<=floors[t]<=174:raise ValueError("missing/invalid underlay: "+t)
  for p in d["details"]:
   k=p["kind"]
   if k not in objects:raise ValueError("missing object mapping: "+k)
   o=objects[k]
   if o is not None and (not isinstance(o,dict) or not isinstance(o.get("id"),int) or not 0<=o["id"]<=32766 or not isinstance(o.get("type"),int) or not 0<=o["type"]<=22):raise ValueError("invalid object mapping: "+k)
 for d in maps:
  dest=out/d["key"];dest.mkdir(parents=True,exist_ok=True)
  for rx in range(2):
   for ry in range(2):
    land=terrain_bytes(d,rx,ry,floors);loc=locations_bytes(d,rx,ry,objects)
    parsed=decode_terrain(land);got=decode_locs(loc)
    expected=[]
    for p in d["details"]:
     o=objects[p["kind"]]
     if o is not None and p["x"]//64==rx and p["y"]//64==ry:
      expected.append((o["id"],(p["plane"]<<12)|((p["x"]%64)<<6)|(p["y"]%64),(o["type"]<<2)|p["rotation"]))
    assert sorted(got)==sorted(expected)
    for x in range(64):
     for y in range(64):
      gx=64*rx+x;gy=64*ry+y;t=d["tiles"][gy][gx]
      assert parsed[x*64+y]==(floors[t],int(t in d["blocked_terrain"]),d["height_octets"][gy][gx])
    for name,b in [("terrain",land),("objects",loc)]:
     (dest/f"local_{rx}_{ry}_{name}.gz").write_bytes(gzip.compress(b,mtime=0))
  print("Encoded and round-trip validated",d["key"],"4 local regions; no cache IDs assigned")
def main():
 p=argparse.ArgumentParser(description=__doc__);p.add_argument("--out",type=Path,required=True);p.add_argument("--palette",type=Path,help="Optional cache-verified mapping for raw local .gz payloads; no IDs assigned")
 a=p.parse_args()
 a.out.mkdir(parents=True,exist_ok=False)
 maps=[m.serial() for m in [home(),progression(),ashen()]]
 for d in maps:(a.out/(d["key"]+"_128x128.json")).write_text(json.dumps(d,separators=(",",":"))+"\n")
 kinds=sorted({p["kind"] for d in maps for p in d["details"]})
 terr=sorted({t for d in maps for row in d["tiles"] for t in row})
 template={"verified_against_target_cache":False,"underlays":{t:None for t in terr},"objects":{k:None for k in kinds}}
 (a.out/"palette_TEMPLATE.json").write_text(json.dumps(template,indent=2)+"\n")
 (a.out/"validation.json").write_text(json.dumps({d["key"]:d["stats"] for d in maps},indent=2)+"\n")
 # Unit-test codec using synthetic IDs solely in memory. Never write synthetic payloads.
 testfloors={t:i+1 for i,t in enumerate(terr)};testobjects={k:{"id":i+1,"type":10} for i,k in enumerate(kinds)}
 for d in maps:
  for rx in range(2):
   for ry in range(2):
    b=terrain_bytes(d,rx,ry,testfloors);l=locations_bytes(d,rx,ry,testobjects)
    assert len(decode_terrain(b))==16384
    assert len(decode_locs(l))==sum(p["x"]//64==rx and p["y"]//64==ry for p in d["details"])
 print(json.dumps({d["key"]:d["stats"] for d in maps},indent=2))
 if a.palette:export_regions(maps,json.loads(a.palette.read_text()),a.out/"raw_regions")
if __name__=="__main__":main()
