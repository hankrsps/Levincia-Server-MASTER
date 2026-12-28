#!/usr/bin/env python3
"""Read-only static economy audit and exact starter rare-group probability comparison."""
import argparse,collections,csv,hashlib,json,sys
from pathlib import Path
here=Path(__file__).resolve().parent
for d in (here,here.parent/"reforged",here.parent/"reforged_work"):
 if (d/"reforged_catalog.py").is_file():sys.path.insert(0,str(d));break
from reforged_catalog import parse_items
TIERS={22577:1,22578:1,22579:1,22585:3,22586:3,22587:3,22593:4,22594:4,22595:4,22601:5,22602:5,22603:5}
def allowed(npc,item):return not 9001<=npc<=9006 or npc-9000>=TIERS.get(item,0)
def expected(rows):
 # Current game: all chance-1 drops guaranteed, independently roll each rare denominator,
 # take one uniform item per passed bucket, then one uniform candidate from passed buckets.
 guaranteed=collections.Counter();groups=collections.defaultdict(list)
 for d in rows:
  if d["chance"]<=0 or not d["count"]:raise ValueError("Nonpositive chance or missing count: cannot model")
  if d["chance"]==1 and d["count"][0]!=-1:guaranteed[d["id"]]+=1
  else:groups[d["chance"]].append(d["id"])
 p={k:min(1.0,1/k) for k in groups};result=collections.Counter(guaranteed)
 for key,ids in groups.items():
  dp=[1.0]
  for other,rate in p.items():
   if other==key:continue
   nxt=[0.0]*(len(dp)+1)
   for n,prob in enumerate(dp):nxt[n]+=prob*(1-rate);nxt[n+1]+=prob*rate
   dp=nxt
  chance=p[key]*sum(v/(1+i) for i,v in enumerate(dp))/len(ids)
  for item in ids:result[item]+=chance
 return result
def audit(items,drops,shops,out):
 defs=parse_items(items);drop_rows=json.loads(drops.read_text());shop_rows=json.loads(shops.read_text())
 drop_ids=collections.Counter(i for r in drop_rows for i in r["npcIds"]);shop_ids=collections.Counter(r["id"] for r in shop_rows)
 active={i:r["drops"] for r in drop_rows for i in r["npcIds"]}
 issues={"duplicate_drop_tables":[i for i,n in drop_ids.items() if n>1],
         "duplicate_shop_ids":[i for i,n in shop_ids.items() if n>1],
         "invalid_drop_rows":[],"unknown_drop_items":[],"unknown_shop_items":[],"duplicate_shop_stock":[],"undefined_shop_currency":[]}
 for r in drop_rows:
  for d in r["drops"]:
   if d["chance"]<=0 or not d["count"]:issues["invalid_drop_rows"].append({"npcs":r["npcIds"],"item":d["id"],"chance":d["chance"]})
   if d["id"] not in defs:issues["unknown_drop_items"].append({"npcs":r["npcIds"],"item":d["id"]})
 for r in shop_rows:
  if r["currency"]!=-1 and r["currency"] not in defs:issues["undefined_shop_currency"].append({"shop":r["id"],"currency":r["currency"]})
  for i,n in collections.Counter(d["id"] for d in r["items"]).items():
   if n>1:issues["duplicate_shop_stock"].append({"shop":r["id"],"item":i,"count":n})
   if i not in defs:issues["unknown_shop_items"].append({"shop":r["id"],"item":i})
 # Exact identity gate: the six zones must share original expected gear denominators.
 shared=[r for r in drop_rows if set(r["npcIds"])==set(range(9001,9007))]
 if len(shared)!=1 or any(drop_ids[i]!=1 for i in range(9001,9007)):raise ValueError("Starter drop table identity changed")
 rates={d["id"]:d["chance"] for d in shared[0]["drops"] if d["id"] in TIERS}
 if set(rates)!=set(TIERS):raise ValueError("Starter weapon identities changed")
 comparison=[]
 for npc in range(9001,9007):
  before=expected(active[npc]);after=expected([d for d in active[npc] if allowed(npc,d["id"])])
  for i in sorted(before):
   name=defs[i][-1].get("Name","") if i in defs else "UNDEFINED"
   comparison.append({"npc":npc,"phase":npc-9000,"item":i,"name":name,"base_drops_per_1000_kills":round(before[i]*1000,5),"tiered_drops_per_1000_kills":round(after[i]*1000,5)})
 summary={"shop_definitions":len(shop_rows),"npc_drop_table_records":len(drop_rows),"unique_npc_drop_tables":len(active),"issue_counts":{k:len(v) for k,v in issues.items()},"starter_loot_policy":"Existing denominators unchanged; unlock Frostborn at phase 1, Bloodforged at 3, Toxic at 4, Storm at 5. Excluding a bucket changes other final-selection probabilities.","forge_fee_total_coins":25_000_000,"starter_coin_grant":50_000_000,"policy_disabled_by_default":True,"source_sha256":{p.name:hashlib.sha256(p.read_bytes()).hexdigest() for p in (items,drops,shops)}}
 out.mkdir(parents=True,exist_ok=False)
 (out/"summary.json").write_text(json.dumps(summary,indent=2)+"\n");(out/"review.json").write_text(json.dumps(issues,indent=2)+"\n")
 with (out/"progression_loot_comparison.csv").open("w",newline="",encoding="utf-8") as f:
  w=csv.DictWriter(f,fieldnames=comparison[0]);w.writeheader();w.writerows(comparison)
 print(json.dumps(summary,indent=2))
 return summary
if __name__=="__main__":
 p=argparse.ArgumentParser(description=__doc__);p.add_argument("--items",type=Path,required=True);p.add_argument("--drops",type=Path,required=True);p.add_argument("--shops",type=Path,required=True);p.add_argument("--out",type=Path,required=True)
 a=p.parse_args();audit(a.items,a.drops,a.shops,a.out)
