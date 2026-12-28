import hashlib,json,re,sys,tempfile,unittest
from pathlib import Path
here=Path(__file__).resolve().parent
for root in (here,here.parents[1]/"custom-assets"/"reforged"):
 if (root/"reforged_catalog.py").exists():
  sys.path.insert(0,str(root));break
from reforged_catalog import ROWS,ROW_BY_ID,audit,write_catalog
from stage_reforged import stage
from encode_smooth import encode

def block(id,name,slot="WEAPON",weapon=False):
 return f"Item Id: {id}\nName: {name}\nEquipment type: {slot}\nIs Weapon: {str(weapon).lower()}\nStackable: false\nNoted: false\nfinish\n"
class ReforgedTests(unittest.TestCase):
 def setUp(self):
  self.tmp=tempfile.TemporaryDirectory();self.addCleanup(self.tmp.cleanup)
  self.root=Path(self.tmp.name);self.raw=self.root/"client"/"data"/"raw";self.raw.mkdir(parents=True)
  self.models=self.root/"models";self.models.mkdir()
  self.items=self.root/"items.txt";self.inventory=self.root/"inventory.json";self.out=self.root/"out"
  self.original="".join(block(i,n,s,s=="WEAPON") for i,n,_,s,_ in ROWS)+block(7995,"Owner cape","CAPE")+block(995,"Coins")+block(42,"Original")+block(42,"Duplicate")
  self.items.write_text(self.original)
  self.payload=encode([(-70,-110,0),(70,-110,0),(0,110,0)],[(0,1,2,32100)])
  records=[]
  for asset in sorted({r[4] for r in ROWS}):
   (self.models/(asset+".dat")).write_bytes(self.payload)
   records.append({"name":asset,"sha256":hashlib.sha256(self.payload).hexdigest()})
  (self.models/"model_staging_manifest.json").write_text(json.dumps({"centered_inventory":True,"models":records}))
  (self.raw/"200000.dat").write_bytes(b"existing")
  self.data={"verified_complete_model_inventory":True,"occupied_model_ids":[200000,200001]}
 def run_stage(self):
  self.inventory.write_text(json.dumps(self.data));return stage(self.items,[self.models],self.raw,self.inventory,self.out)
 def test_valid(self):
  result=self.run_stage();self.assertEqual(len(result["items"]),73);self.assertEqual(result["unique_model_files"],65)
  self.assertFalse(result["enabled"]);self.assertTrue(result["identity_preserving"])
  ids={p["item_id"] for p in result["items"]};self.assertEqual(ids,set(ROW_BY_ID))
  self.assertNotIn(7995,ids);self.assertNotIn(995,ids)
  self.assertEqual(result["items"][0]["model_id"],200002)
  self.assertEqual(list(self.raw.iterdir()),[self.raw/"200000.dat"])
  self.assertEqual((self.raw/"200000.dat").read_bytes(),b"existing")
  self.assertEqual(self.items.read_text(),self.original)
  self.assertIn("enabled=false",(self.out/"data/raw/aurora-inventory.properties").read_text())
  self.assertEqual(len(list((self.out/"data/raw").glob("*.dat"))),65)
 def test_catalogue(self):
  plan=write_catalog(self.items,self.root/"catalog")
  self.assertEqual(plan["summary"]["duplicate_ids"],1)
  self.assertEqual(plan["summary"]["starter_identity_targets"],16)
  self.assertEqual(plan["summary"]["progression_identity_targets"],57)
  self.assertIn("7995",json.loads((self.root/"catalog/appearance_plan.json").read_text())["protected"])
 def test_name_changed(self):
  self.items.write_text(self.original.replace("Name: Starter sword","Name: Different blade"))
  with self.assertRaises(ValueError):self.run_stage()
  self.assertFalse(self.out.exists())
 def test_duplicate_target(self):
  self.items.write_text(self.original+block(1153,"Starter helm","FULL_HELMET"))
  with self.assertRaises(ValueError):self.run_stage()
  self.assertFalse(self.out.exists())
 def test_missing_asset(self):
  (self.models/"Aurora_Helm.dat").unlink()
  with self.assertRaises(FileNotFoundError):self.run_stage()
  self.assertFalse(self.out.exists())
 def test_checksum(self):
  (self.models/"Aurora_Helm.dat").write_bytes(b"corrupt")
  with self.assertRaises(ValueError):self.run_stage()
  self.assertFalse(self.out.exists())
 def test_incomplete_inventory(self):
  self.data["occupied_model_ids"]=[]
  with self.assertRaises(ValueError):self.run_stage()
  self.assertFalse(self.out.exists())
 def test_unverified(self):
  self.data["verified_complete_model_inventory"]=False
  with self.assertRaises(ValueError):self.run_stage()
 def test_cache_destination(self):
  self.out=self.raw.parent/"unsafe"
  with self.assertRaises(ValueError):self.run_stage()
  self.assertFalse(self.out.exists())
 def test_existing_destination(self):
  self.out.mkdir()
  with self.assertRaises(FileExistsError):self.run_stage()
 def test_java_identity_mapping(self):
  candidates=[here/"java"/"ReforgedAppearance.java",here.parents[1]/"Levincia-Client-Master/Levincia-Client/src/main/java/org/necrotic/client/cache/definition/ReforgedAppearance.java"]
  java=next(p for p in candidates if p.is_file())
  names={int(i):n for i,n in re.findall(r'case (\d+): return "([^"]+)";',java.read_text())}
  self.assertEqual(names,{i:c for i,_,c,_,_ in ROWS})
if __name__=="__main__":unittest.main(verbosity=2)
