#!/usr/bin/env python3
"""Create an isolated, disabled inventory-only overlay for Reforged's stable-ID plan.
No cache writes; no save migrations; no inferred item IDs. All target data is checked.
"""
import argparse,hashlib,json,re,sys
from pathlib import Path
here=Path(__file__).resolve().parent
for d in (here,here.parent/"aurora",here.parent/"aurora_work"):
 if (d/"projection_fit.py").is_file():sys.path.insert(0,str(d));break
from projection_fit import fit_projection
from reforged_catalog import audit,ROW_BY_ID
def stage(items,models,raw,inventory,out,audit_fn=audit):
 summary,targets,_,_=audit_fn(items)
 data=json.loads(inventory.read_text())
 if data.get("verified_complete_model_inventory") is not True:
  raise ValueError("Complete verified target cache/model inventory is required")
 occupied=data.get("occupied_model_ids")
 if not isinstance(occupied,list) or any(type(x)!=int or x<0 or x>=2**31-1 for x in occupied):
  raise ValueError("Invalid occupied model IDs")
 if not raw.is_dir():raise ValueError("Pass actual target client cache data/raw directory")
 raw=raw.resolve();out=out.resolve()
 cache_root=raw.parent.parent if raw.name=="raw" and raw.parent.name=="data" else raw
 if out==cache_root or cache_root in out.parents or out in cache_root.parents:
  raise ValueError("Output must be outside target cache")
 raw_ids={int(p.stem) for p in raw.iterdir() if p.is_file() and re.fullmatch(r"\d+\.dat",p.name,re.I)}
 used=set(occupied)
 if not raw_ids<=used:raise ValueError("Verified inventory omits existing direct-load IDs")
 # Separate asset collections may be provided, but name collisions are disallowed.
 records={}
 for d in models:
  manifest=json.loads((d/"model_staging_manifest.json").read_text())
  if manifest.get("centered_inventory") is not True:raise ValueError("Only normalized inventory payloads allowed")
  for row in manifest["models"]:
   name=row["name"]
   if not isinstance(name,str) or not re.fullmatch(r"[A-Za-z0-9_]+",name) or name in records:
    raise ValueError("Invalid or duplicate model name")
   records[name]=(d,row)
 payloads=[]
 next_id=200000
 for target in sorted(targets,key=lambda row:row["item_id"]):
  name=target["asset"]
  if name not in records:raise ValueError("Original asset is missing: "+name)
  d,record=records[name];payload=(d/(name+".dat")).read_bytes()
  digest=hashlib.sha256(payload).hexdigest()
  if digest!=record["sha256"]:raise ValueError("Model checksum mismatch: "+name)
  # Reuse an identical validated visual asset across game-mode-specific stable IDs.
  existing=next((p for p in payloads if p["asset"]==name),None)
  if existing:
   model_id=existing["model_id"];params=existing["projection"]
  else:
   while next_id in used:next_id+=1
   if next_id>=2**31-1:raise ValueError("No free raw ID")
   model_id=next_id;used.add(model_id);next_id+=1;params=list(fit_projection(payload))
  payloads.append({**target,"model_id":model_id,"sha256":digest,"projection":params,"payload":payload})
 out.mkdir(parents=True,exist_ok=False);dest=out/"data/raw";dest.mkdir(parents=True)
 lines=["# Reforged stable-ID inventory-only overlay. Review on an isolated client, then restart.","enabled=false"]
 for p in payloads:
  (dest/(str(p["model_id"])+".dat")).write_bytes(p["payload"])
  zoom,yaw,pitch,offx,offy=p["projection"]
  lines+=["# "+p["server_name"]+" => "+p["asset"],f"inventory.{p['item_id']}={p['model_id']}|{zoom}|{yaw}|{pitch}|{p['sha256']}|{offx}|{offy}"]
  del p["payload"]
 (dest/"aurora-inventory.properties").write_text("\n".join(lines)+"\n")
 result={"enabled":False,"staging_only":True,"identity_preserving":True,"item_definitions_sha256":summary["item_definitions_sha256"],"items":payloads,
  "unique_model_files":len({p["model_id"] for p in payloads})}
 (out/"manifest.json").write_text(json.dumps(result,indent=2)+"\n")
 print(f"Staged {len(payloads)} stable item IDs, {result['unique_model_files']} unique models. Disabled, no live files touched.")
 return result
if __name__=="__main__":
 p=argparse.ArgumentParser(description=__doc__)
 p.add_argument("--items",type=Path,required=True);p.add_argument("--models",nargs="+",type=Path,required=True)
 p.add_argument("--client-raw",type=Path,required=True);p.add_argument("--inventory",type=Path,required=True);p.add_argument("--out",type=Path,required=True)
 a=p.parse_args();stage(a.items,a.models,a.client_raw,a.inventory,a.out)
