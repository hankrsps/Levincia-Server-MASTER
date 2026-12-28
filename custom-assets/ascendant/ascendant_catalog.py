#!/usr/bin/env python3
"""Extend the existing stable-ID artwork audit with confirmed class and endgame equipment."""
import argparse,sys
from pathlib import Path
here=Path(__file__).resolve().parent
for d in (here,here.parent/"reforged",here.parent/"reforged_work"):
 if (d/"reforged_catalog.py").is_file():sys.path.insert(0,str(d));break
import reforged_catalog as original
ROWS=[]
def row(id,server,client,slot,asset):ROWS.append((id,server,client,slot,asset))
for start,server,theme,helmet in [(23021,"Magic","Spellweaver","FULL_HELMET"),(23028,"Melee","Ironclad","FULL_MASK"),(23034,"Range","Windstalker","FULL_HELMET"),(23050,"Ebony","Ebony","FULL_HELMET")]:
 for i,(name,slot,asset) in enumerate(zip(("helm","body","legs","gloves","boots"),(helmet,"PLATEBODY","LEGS","GLOVES","BOOTS"),("Helm","Body","Legs","Gloves","Boots"))):
  row(start+i,server+" "+name,server+" "+name,slot,theme+"_"+asset)
row(23027,"Magic book","Magic book","SHIELD","Spellweaver_Tome")
row(23056,"Ebony shield","Ebony shield","SHIELD","Ebony_Shield")
for i,s,c,t in [(23158,"Magic cape","Magic max cape","Spellweaver"),(23159,"Melee cape","Melee max cape","Ironclad"),(23160,"Ranged cape","Ranged max cape","Windstalker")]:row(i,s,c,"CAPE",t+"_Cape")
for start,t,up in [(23303,"Mystic",False),(23306,"Hellish",False),(23309,"Midnight",False),(23312,"Mystic",True),(23315,"Hellish",True),(23318,"Midnight",True)]:
 for i,(s,c,slot,asset) in enumerate(zip(("Helmet","Platebody","Platelegs"),("helm","body","legs"),("FULL_HELMET","PLATEBODY","LEGS"),("Helm","Body","Legs"))):
  suffix=" (u)" if up else ""
  row(start+i,t+" "+s+suffix,t+" "+c+suffix,slot,t+("Ascended" if up else "")+"_"+asset)
for i,s,c,slot,asset in [(23814,"head","helmet","FULL_HELMET","Helm"),(23815,"body","body","PLATEBODY","Body"),(23816,"legs","legs","LEGS","Legs"),(23817,"boots","boots","BOOTS","Boots"),(23818,"gloves","gloves","GLOVES","Gloves")]:row(i,"Divine "+s,"Divine "+c,slot,"Divine_"+asset)
for item_id,s,c,asset in [(23551,"Necrotic longsword","Necrotic Longsword","Necrotic_Longsword"),(23301,"Infernal staff","Infernal Staff","Hellish_Staff"),(23302,"Necromancer staff","Necromancer staff","Necrotic_Staff"),(23391,"Empyrean maul","Empyrean maul","Empyrean_Maul"),(23423,"Levincia wand","Levincia Staff","Mystic_Wand")]:
 row(item_id,s,c,"WEAPON",asset)
for i,t in [(23296,"Frostlight"),(23297,"Elderbone")]:row(i,t+" boots",t+" boots","BOOTS",t+"_Boots")
ROW_BY_ID={i:(i,s,c,slot,asset) for i,s,c,slot,asset in ROWS}
assert len(ROW_BY_ID)==len(ROWS) and not set(ROW_BY_ID)&set(original.ROW_BY_ID)
def audit(path):
 summary,targets,active,duplicates=original.audit(path)
 for i,name,client,slot,asset in ROWS:
  r=active.get(i)
  if i in original.PROTECTED or i in duplicates or r is None or r.get("Name")!=name or r.get("Equipment type")!=slot or not original.equippable(r) or r.get("Stackable")!="false" or r.get("Noted")!="false":
   raise ValueError("Ascendant item identity changed: "+str(i))
  targets.append({"item_id":i,"server_name":name,"client_name":client,"equipment_type":slot,"asset":asset,"preserve_id":True,"preserve_stats":True,"preserve_worn_animation":True})
 summary["planned_identity_preserving_icons"]=len(targets)
 summary["additional_equipment_targets"]=len(ROWS)
 return summary,targets,active,duplicates
if __name__=="__main__":
 p=argparse.ArgumentParser(description=__doc__);p.add_argument("--items",type=Path,required=True);p.add_argument("--out",type=Path,required=True);a=p.parse_args()
 original.write_catalog(a.items,a.out,audit_fn=audit)
