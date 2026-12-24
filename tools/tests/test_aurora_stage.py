import argparse,sys,tempfile,json,hashlib,unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[2]/"custom-assets"/"aurora"))
from stage_inventory import stage,MAPPING
from encode_smooth import encode
from projection_fit import fit_projection

class StageTests(unittest.TestCase):
 def setUp(self):
  self.tmp=tempfile.TemporaryDirectory();self.addCleanup(self.tmp.cleanup)
  self.root=Path(self.tmp.name);self.raw=self.root/"raw";self.raw.mkdir()
  self.model=self.root/"models";self.model.mkdir()
  self.inv=self.root/"inventory.json";self.out=self.root/"new"
  self.fixture=encode([(-70,-110,0),(70,-110,0),(0,110,0)],[(0,1,2,32100)])
  self.assets=sorted(set(MAPPING.values())|{"Aurora_Helm"})
  records=[]
  for asset in self.assets:
   (self.model/(asset+".dat")).write_bytes(self.fixture)
   records.append({"name":asset,"sha256":hashlib.sha256(self.fixture).hexdigest()})
  (self.model/"model_staging_manifest.json").write_text(json.dumps({"centered_inventory":True,"models":records}))
  (self.raw/"200000.dat").write_bytes(b"existing")
  self.data={"verified_complete_model_inventory":True,"occupied_model_ids":[200000,200001],"verified_aurora_items":{"23900":"Aurora_Helm"}}
 def run_stage(self):
  self.inv.write_text(json.dumps(self.data));return stage(self.model,self.raw,self.inv,self.out)
 def test_valid(self):
  self.assertEqual(self.run_stage(),42)
  m=json.loads((self.out/"manifest.json").read_text());self.assertFalse(m["enabled"])
  self.assertEqual(m["items"][0]["model_id"],200002)
  self.assertEqual(len({i["model_id"] for i in m["items"]}),42)
  self.assertEqual((self.raw/"200000.dat").read_bytes(),b"existing")
  self.assertEqual(len(list(self.raw.iterdir())),1)
  self.assertIn("enabled=false",(self.out/"data/raw/aurora-inventory.properties").read_text())
  self.assertTrue(all(len(i["projection"])==5 for i in m["items"]))
 def test_protected(self):
  self.data["verified_aurora_items"]={"7995":"Aurora_Helm"}
  with self.assertRaises(ValueError):self.run_stage()
  self.assertFalse(self.out.exists())
 def test_missing_occupied(self):
  self.data["occupied_model_ids"]=[]
  with self.assertRaises(ValueError):self.run_stage()
  self.assertFalse(self.out.exists())
 def test_unverified(self):
  self.data["verified_complete_model_inventory"]=False
  with self.assertRaises(ValueError):self.run_stage()
 def test_corruption(self):
  (self.model/"Aurora_Helm.dat").write_bytes(b"corrupt")
  with self.assertRaises(ValueError):self.run_stage()
  self.assertFalse(self.out.exists())
 def test_existing_destination(self):
  self.out.mkdir()
  with self.assertRaises(FileExistsError):self.run_stage()
 def test_raw_subdir(self):
  self.out=self.raw/"unsafe"
  with self.assertRaises(ValueError):self.run_stage()
  self.assertFalse(self.out.exists())
 def test_projection(self):
  z,x,y,ox,oy=fit_projection(self.fixture)
  self.assertTrue(2000<=z<=10000 and -512<=ox<=512 and -512<=oy<=512)
if __name__=="__main__":unittest.main(verbosity=2)
