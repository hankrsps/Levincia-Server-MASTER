#!/usr/bin/env python3
"""Generate collision-checked, separate client/server index overlays for the two 3x3 dungeons."""
import argparse,gzip,hashlib,json,shutil,sys,tempfile
from pathlib import Path
here=Path(__file__).resolve().parent
for d in (here,here.parent/"maps"/"expansion-v1",here.parent/"map_expansion"):
 if (d/"stage_regions.py").exists():sys.path.insert(0,str(d));break
from stage_regions import index_read,index_write,occupied_server,ALLOWED
from build_dungeons import aetherdeep,verdant,protected_layout,validate_codec,SIZE
KEYS=("aetherdeep","verdant")
def parse_origins(specs):
 result={}
 for spec in specs:
  k,x,y=spec.split(":")
  if k not in KEYS or k in result:raise ValueError("Unexpected or duplicate origin")
  result[k]=(int(x),int(y))
 if set(result)!=set(KEYS):raise ValueError("Both origins required")
 return result
def allocate(server,client,occupied,capacity,origins):
 regions={r[0] for r in server+client};used={i for _,a,b in server+client for i in (a,b)}|set(occupied)
 free=iter(i for i in ALLOWED if i<capacity and i not in used);assigned=[]
 try:
  for key in KEYS:
   x,y=origins[key]
   if not (1<=x<=253 and 1<=y<=253):raise ValueError("Origin cannot contain a 3x3 region square")
   for dx in range(3):
    for dy in range(3):
     rx,ry=x+dx,y+dy;rid=(rx<<8)|ry
     if 75<=rx<=127 and 15<=ry<=255:raise ValueError("Dynamic instance range")
     if rid in regions:raise ValueError("Region collision")
     regions.add(rid);assigned.append((key,dx,dy,rid,next(free),next(free)))
 except StopIteration:raise ValueError("Insufficient client-accepted free file slots")
 return assigned
def stage(server_index,client_index,server_maps,inventory,palette,origins,target):
 server=index_read(server_index);client=index_read(client_index);data=json.loads(inventory.read_text())
 if data.get("verified_complete_index4_inventory") is not True or data.get("client_map_index_sha256")!=hashlib.sha256(client_index.read_bytes()).hexdigest():raise ValueError("Verified inventory must match client map index")
 ids=data.get("occupied_map_file_ids");cap=data.get("client_map_slot_count")
 if not isinstance(ids,list) or type(cap)!=int or not 1<=cap<=65536 or any(type(i)!=int or not 0<=i<cap for i in ids):raise ValueError("Invalid inventory")
 if not {i for _,a,b in client for i in (a,b) if i!=65535}<=set(ids):raise ValueError("Inventory omits client-index files")
 target=target.resolve()
 for path in (server_maps.resolve(),server_index.resolve().parent,client_index.resolve().parent):
  if target==path or path in target.parents or target in path.parents:raise ValueError("Output must be outside both source index/cache directories")
 if target.exists():raise FileExistsError(target)
 assigned=allocate(server,client,occupied_server(server_maps)|set(ids),cap,origins)
 p=json.loads(palette.read_text())
 if p.get("verified_against_target_cache") is not True:raise ValueError("Verified palette required")
 maps=[protected_layout(m) for m in (aetherdeep(),verdant())]
 for d in maps:
  for t in {t for row in d["tiles"] for t in row}:
   if type(p["underlays"].get(t)) is not int or not 1<=p["underlays"][t]<=174:raise ValueError("Invalid underlay "+t)
  for k in {o["kind"] for o in d["details"]}:
   if k not in p["objects"]:raise ValueError("Missing object "+k)
   o=p["objects"][k]
   if o is not None and (type(o.get("id")) is not int or not 0<=o["id"]<=32766 or type(o.get("type")) is not int or not 0<=o["type"]<=22):raise ValueError("Invalid object "+k)
 target.parent.mkdir(parents=True,exist_ok=True);temp=Path(tempfile.mkdtemp(prefix=".ascendant-regions-",dir=target.parent))
 try:
  for d in maps:validate_codec(d,p["underlays"],p["objects"],temp/"local"/d["key"])
  new=[(rid,t,o) for _,_,_,rid,t,o in assigned]
  index_write(temp/"server_map_index",server+new);index_write(temp/"client_map_index",client+new)
  dest=temp/"maps";dest.mkdir();records=[]
  for k,dx,dy,rid,t,o in assigned:
   for label,id in (("terrain",t),("objects",o)):
    payload=(temp/"local"/k/f"local_{dx}_{dy}_{label}.gz").read_bytes();(dest/(str(id)+".gz")).write_bytes(payload)
   records.append({"map":k,"local_region":[dx,dy],"region_id":rid,"world_tile_origin":[(rid>>8)*64,(rid&255)*64],"terrain_file_id":t,"objects_file_id":o})
  points={d["key"]:[{**v,"world_x":origins[d["key"]][0]*64+v["x"],"world_y":origins[d["key"]][1]*64+v["y"]} for v in d["points"]+d["npc_spawn_candidates"]] for d in maps}
  (temp/"integration_manifest.json").write_text(json.dumps({"staging_only":True,"source_indexes_sha256":{"server":hashlib.sha256(server_index.read_bytes()).hexdigest(),"client":hashlib.sha256(client_index.read_bytes()).hexdigest()},"regions":records,"candidate_points":points,"client_crc_version_metadata_required":True},indent=2)+"\n")
  shutil.rmtree(temp/"local")
  if target.exists():raise FileExistsError(target)
  temp.rename(target)
 finally:
  if temp.exists():shutil.rmtree(temp)
 print("Staged 18 region rows and 36 collision-checked local payloads. No live files modified.")
 return records
if __name__=="__main__":
 p=argparse.ArgumentParser(description=__doc__)
 for arg in ("server-index","client-index","server-maps","inventory","palette","out"):p.add_argument("--"+arg,type=Path,required=True)
 p.add_argument("--origin",action="append",required=True,help="map:region_x:region_y")
 a=p.parse_args();stage(a.server_index,a.client_index,a.server_maps,a.inventory,a.palette,parse_origins(a.origin),a.out)
