#!/usr/bin/env python3
"""Audit Levincia item definitions and create an identity-preserving replacement plan.
Read-only on inputs. A catalogue/plan is not permission to delete or renumber IDs.
"""
import argparse,collections,csv,hashlib,json,re
from pathlib import Path
PROTECTED={7995: "Owner cape; do not alter",995:"Currency; preserve"}
# Existing custom equipment with confirmed server and explicitly hardcoded client identities.
# Each tuple is item ID, expected server name, expected client name, slot, original asset.
STARTER=(
 (1153,"Starter helm","Starter helm","FULL_HELMET","Aurora_Helm"),
 (1115,"Starter platebody","Starter body","PLATEBODY","Aurora_Body"),
 (1067,"Starter platelegs","Starter legs","LEGS","Aurora_Legs"),
 (18365,"Starter sword","Starter sword","WEAPON","Aurora_Sword"),
 (16995,"Starter staff","Starter staff","WEAPON","Aurora_Staff"),
 (16879,"Starter bow","Starter bow","WEAPON","Aurora_Bow"),
 (16691,"Ironman full helm","Ironman full helm","FULL_HELMET","Aurora_Helm"),
 (17239,"Ironman platebody","Ironman platebody","PLATEBODY","Aurora_Body"),
 (16669,"Ironman platelegs","Ironman platelegs","LEGS","Aurora_Legs"),
 (4977,"Ult. Ironman full helm","Ult. Ironman full helm","FULL_HELMET","Aurora_Helm"),
 (4989,"Ult. Ironman platebody","Ult. Ironman platebody","PLATEBODY","Aurora_Body"),
 (4995,"Ult. Ironman platelegs","Ult. Ironman platelegs","LEGS","Aurora_Legs"),
 (23377,"Ironman boots","Ironman boots","BOOTS","Aurora_Boots"),
 (23378,"Ultimate boots","Ultimate boots","BOOTS","Aurora_Boots"),
 (23379,"Ironman cape","Ironman cape","CAPE","Aurora_Cape"),
 (23380,"Ultimate cape","Ultimate cape","CAPE","Aurora_Cape"),
)
ROWS=list(STARTER)
for theme,first,server_suffixes,client_suffixes,weapon in (
 ("Frostborn",22573,("Helm","Platebody","Platelegs","Cape","Frostblade","Bow","Staff","Shield"),("Helm","Platebody","Platelegs","Cape","Frostblade","Frost Bow","Frost Staff","Frost Shield"),"Sword"),
 ("Bloodforged",22581,("Helm","Platebody","Platelegs","Cape","Bloodblade","Bow","Staff","Shield"),("Helm","Platebody","Platelegs","Cape","Bloodblade","Blood Bow","Blood Staff","Blood Shield"),"Sword"),
 ("Toxic",22589,("Helm","Platebody","Platelegs","Cape","Spear","Venom Bow","Staff","Shield"),("Helm","Platebody","Platelegs","Cape","Spear","Venom Bow","Staff","Shield"),"Spear"),
 ("Storm",22597,("Helm","Platebody","Platelegs","Cape","Stormblade","Bow","Staff","Shield"),("Helm","Platebody","Platelegs","Cape","Stormblade","Bow","Staff","Shield"),"Sword"),
 ("Infernal",22610,("Helm","Platebody","Platelegs","Cape","Greatsword","Bow","Staff","Shield"),("Helm","Platebody","Platelegs","Cape","Greatsword","Bow","Staff","Shield"),"Sword"),
 ("Shadow",22618,("Helm","Platebody","Platelegs","Cape","Scythe","Bow","Staff","Shield"),("Hood","Robe Top","Robe Bottom","Cape","Scythe","Bow","Staff","Shield"),"Scythe"),
 ("Dragon",22626,("Helm","Platebody","Platelegs","Cape","Cleaver","Bow","Staff","Shield"),("Helm","Platebody","Platelegs","Cape","Cleaver","Bow","Staff","Shield"),"Cleaver"),
):
 for i,(sv,cl,slot,asset) in enumerate(zip(server_suffixes,client_suffixes,
  ("FULL_HELMET","PLATEBODY","LEGS","CAPE","WEAPON","WEAPON","WEAPON","SHIELD"),
  ("Helm","Body","Legs","Cape",weapon,"Bow","Staff","Shield"))):
  ROWS.append((first+i,theme+" "+sv,"Stormblade" if theme=="Storm" and i==4 else theme+" "+cl,slot,theme+"_"+asset))
ROWS.append((22605,"Levincia Void Scythe","Levincia Void Scythe","WEAPON","Void_Scythe"))
ROW_BY_ID={r[0]:r for r in ROWS}
EXPLICIT_HOLD={
 13700:"Group Ironman helm: duplicate definition and server/client naming differs",
 13701:"Group Ironman body: duplicate definition and server/client naming differs",
 13702:"Group Ironman legs: duplicate definition and server/client naming differs",
 **{i:"Server calls this Starter, client calls it Ruthless; do not reassign or grant without identity/balance review" for i in range(23139,23144)},
 10499:"Shared item with established gameplay effects; preserve",
 6570:"Shared cape with established gameplay effects; preserve",
 15031:"Shared Tanker boots; preserve",
 630:"Shared item; preserve",
 18740:"Shared cape; preserve",
 20054:"Starter ring identity/effects preserved",
 23090:"Starter Collector identity/effects preserved",
 13281:"Utility ring; preserve",
 459:"Pet; separate companion integration needed",
 17817:"Food; preserve",
 6199:"Reward container; preserve",290:"Reward container; preserve",
}
def parse_items(path):
 # Match the original loader's last-definition-wins behavior, but flag duplicates.
 all_rows=collections.defaultdict(list);block=None
 for line_number,line in enumerate(path.read_text(encoding="utf-8-sig").splitlines(),1):
  if line.startswith("Item Id: "):
   if block is not None:raise ValueError(f"Unclosed item definition before line {line_number}")
   block={"id":int(line.split(": ",1)[1]),"line":line_number}
  elif line.strip()=="finish":
   if block is None:raise ValueError(f"Unexpected finish at line {line_number}")
   all_rows[block["id"]].append(block);block=None
  elif block is not None and ": " in line:
   k,v=line.split(": ",1);block[k]=v
 if block is not None:raise ValueError("Unclosed final definition")
 if not all_rows:raise ValueError("No item definitions")
 return all_rows
def equippable(row):
 return row.get("Equipment type")!="WEAPON" or row.get("Is Weapon")=="true"
def audit(path):
 all_rows=parse_items(path);active={i:v[-1] for i,v in all_rows.items()}
 duplicate={i:v for i,v in all_rows.items() if len(v)>1}
 targets=[]
 for i,name,client,slot,asset in ROWS:
  row=active.get(i)
  # Exact identities; no new IDs or new stats. Fail closed on any changed definition.
  if i in PROTECTED or i in duplicate or row is None or row.get("Name")!=name or row.get("Equipment type")!=slot or not equippable(row) or row.get("Stackable")!="false" or row.get("Noted")!="false":
   raise ValueError(f"Target {i} no longer matches expected unique equipment identity")
  targets.append({"item_id":i,"server_name":name,"client_name":client,"equipment_type":slot,
   "asset":asset,"preserve_id":True,"preserve_stats":True,"preserve_worn_animation":True})
 counts=collections.Counter()
 for i,row in active.items():
  category="equipment" if equippable(row) else "noted" if row.get("Noted")=="true" else "stackable" if row.get("Stackable")=="true" else "other"
  counts[category]+=1
 summary={"definition_records":sum(map(len,all_rows.values())),"unique_ids":len(active),"duplicate_ids":len(duplicate),
  "equipable_ids":sum(equippable(r) for r in active.values()),"category_counts":dict(counts),"planned_identity_preserving_icons":len(targets),"starter_identity_targets":len(STARTER),
  "progression_identity_targets":len(targets)-len(STARTER),"item_definitions_sha256":hashlib.sha256(path.read_bytes()).hexdigest()}
 return summary,targets,active,duplicate

def write_catalog(path,out,audit_fn=audit):
 summary,targets,active,duplicate=audit_fn(path)
 out.mkdir(parents=True,exist_ok=False)
 plan={"schema_version":1,"mode":"stable_id_inventory_only","enabled":False,"live_activation_approved":False,"summary":summary,"items":targets,
       "protected":PROTECTED,"holdback":{**EXPLICIT_HOLD,**{i:"Duplicate definition: manual audit" for i in duplicate if i not in EXPLICIT_HOLD}}}
 (out/"appearance_plan.json").write_text(json.dumps(plan,indent=2)+"\n")
 (out/"audit_summary.json").write_text(json.dumps(summary,indent=2)+"\n")
 with (out/"item_catalog.csv").open("w",encoding="utf-8",newline="") as f:
  fields=("id","current_name","equipment_type","is_weapon","stackable","noted","value","records","replacement_status","asset")
  writer=csv.DictWriter(f,fieldnames=fields);writer.writeheader()
  assets={t["item_id"]:t["asset"] for t in targets}
  for i,r in sorted(active.items()):
   status="PROTECTED" if i in PROTECTED else "REVIEW_DUPLICATE" if i in duplicate else "READY_FOR_ICON_STAGING" if i in assets else "HOLD_IDENTITY_REVIEW" if i in EXPLICIT_HOLD else "KEEP_EXISTING"
   # Avoid spreadsheet formula injection in names.
   def clean(v):return "'"+v if v and v[0] in "=+-@" else v
   writer.writerow(dict(id=i,current_name=clean(r.get("Name","")),equipment_type=r.get("Equipment type",""),is_weapon=r.get("Is Weapon",""),stackable=r.get("Stackable",""),noted=r.get("Noted",""),value=r.get("Value",""),records=len(duplicate.get(i,[r])),replacement_status=status,asset=assets.get(i,"")))
 (out/"duplicate_ids.json").write_text(json.dumps({i:[{"name":r.get("Name"),"equipment_type":r.get("Equipment type"),"line":r.get("line")} for r in rows] for i,rows in sorted(duplicate.items())},indent=2)+"\n")
 print(json.dumps(summary,indent=2))
 return plan
if __name__=="__main__":
 p=argparse.ArgumentParser(description=__doc__);p.add_argument("--items",type=Path,required=True);p.add_argument("--out",type=Path,required=True)
 a=p.parse_args();write_catalog(a.items,a.out)
