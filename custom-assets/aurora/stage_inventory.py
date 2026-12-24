#!/usr/bin/env python3
"""Stage validated original inventory icons into a disposable raw-cache overlay.
Never writes to the actual client or reserves an ID from an unverified cache."""
import argparse,hashlib,json,re
from pathlib import Path
from projection_fit import fit_projection

MAPPING={}
for theme,start in [("Frostborn",22573),("Bloodforged",22581),("Toxic",22589),("Storm",22597),("Infernal",22610)]:
 for i,piece in enumerate(("Helm","Body","Legs","Cape","Spear" if theme=="Toxic" else "Sword","Bow","Staff","Shield")):
  MAPPING[start+i]=theme+"_"+piece
MAPPING[22605]="Void_Scythe"

def stage(models,raw,inventory,out):
 data=json.loads(inventory.read_text())
 if data.get("verified_complete_model_inventory") is not True:
  raise ValueError("A complete, verified target model ID inventory is required")
 occupied=data.get("occupied_model_ids")
 if not isinstance(occupied,list) or any(type(n)!=int or n<0 for n in occupied):
  raise ValueError("Invalid model inventory")
 if not raw.is_dir():
  raise ValueError("Pass the actual client cache data/raw directory")
 if out.resolve() == raw.resolve() or raw.resolve() in out.resolve().parents or out.resolve() in raw.resolve().parents:
  raise ValueError("Output must be outside the target raw cache")
 raw_ids={int(p.stem) for p in raw.iterdir() if p.is_file() and re.fullmatch(r"[0-9]+\.dat",p.name,re.I)}
 if not raw_ids.issubset(occupied):
  raise ValueError("Model inventory does not include every existing direct-load raw file")
 used=set(occupied)
 manifest=json.loads((models/"model_staging_manifest.json").read_text())
 if manifest.get("centered_inventory") is not True:
  raise ValueError("Only centered inventory assets are supported")
 records={row["name"]:row for row in manifest["models"]}
 mapping=dict(MAPPING)
 starter=data.get("verified_aurora_items",{})
 if not isinstance(starter,dict):
  raise ValueError("Invalid Aurora starter item mapping")
 for key,name in starter.items():
  id=int(key)
  if id<=0 or id>=24000 or id==7995 or id in mapping or name not in records or not name.startswith("Aurora_"):
   raise ValueError("Invalid or protected starter item mapping")
  mapping[id]=name
 payloads=[]
 next_id=200000  # direct-loader-only range; full occupied inventory still checked.
 for item,asset in sorted(mapping.items()):
  row=records[asset]
  payload=(models/(asset+".dat")).read_bytes()
  digest=hashlib.sha256(payload).hexdigest()
  if digest!=row["sha256"]:
   raise ValueError("Asset checksum mismatch: "+asset)
  while next_id in used:next_id+=1
  if next_id>=2**31-1:raise ValueError("No available direct-loader IDs")
  projection=fit_projection(payload)
  payloads.append((item,next_id,asset,digest,payload,projection))
  used.add(next_id);next_id+=1
 out.mkdir(parents=True,exist_ok=False)
 dest=out/"data/raw";dest.mkdir(parents=True)
 lines=["# Review on an isolated client. Enable only after testing and restart.", "enabled=false"]
 for item,model,asset,digest,payload,projection in payloads:
  (dest/(str(model)+".dat")).write_bytes(payload)
  lines.append(f"# {asset}")
  zoom,yaw,pitch,offx,offy=projection
  lines.append(f"inventory.{item}={model}|{zoom}|{yaw}|{pitch}|{digest}|{offx}|{offy}")
 (dest/"aurora-inventory.properties").write_text("\n".join(lines)+"\n")
 (out/"manifest.json").write_text(json.dumps({"staging_only":True,"enabled":False,
    "items":[{"item_id":item,"model_id":model,"asset":asset,"sha256":digest,"projection":list(projection)} for item,model,asset,digest,_,projection in payloads]},indent=2)+"\n")
 print(f"Staged {len(payloads)} checked inventory icons, profile disabled pending review.")
 return len(payloads)

if __name__=="__main__":
 p=argparse.ArgumentParser(description=__doc__)
 for s in ("models","client-raw-dir","inventory","out"):p.add_argument("--"+s,type=Path,required=True)
 a=p.parse_args();stage(a.models,a.client_raw_dir,a.inventory,a.out)
