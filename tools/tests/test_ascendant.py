import hashlib,json,re,sys,tempfile,unittest
from pathlib import Path
here=Path(__file__).resolve().parent
for root in (here,here.parents[1]/"custom-assets"/"ascendant"):
 if (root/"ascendant_catalog.py").exists():sys.path.insert(0,str(root));break
from ascendant_catalog import ROWS,audit,ROW_BY_ID
import reforged_catalog as old
from stage_reforged import stage
from encode_smooth import encode
from economy_audit import expected,allowed
def block(i,n,slot):
 return f"Item Id: {i}\nName: {n}\nEquipment type: {slot}\nIs Weapon: {str(slot=='WEAPON').lower()}\nStackable: false\nNoted: false\nfinish\n"
class Tests(unittest.TestCase):
 def setUp(self):
  self.t=tempfile.TemporaryDirectory();self.addCleanup(self.t.cleanup);self.root=Path(self.t.name)
  self.items=self.root/"items.txt";self.source="".join(block(i,n,s) for i,n,c,s,a in old.ROWS+ROWS)+block(7995,"Owner cape","CAPE")
  self.items.write_text(self.source)
 def test_audit(self):
  s,t,_,_=audit(self.items);self.assertEqual(128,len(t));self.assertEqual(55,s["additional_equipment_targets"])
  self.assertNotIn(7995,{x["item_id"] for x in t})
 def test_mismatch(self):
  self.items.write_text(self.source.replace("Name: Magic helm","Name: Different helm"))
  with self.assertRaises(ValueError):audit(self.items)
 def test_duplicate(self):
  self.items.write_text(self.source+block(23021,"Magic helm","FULL_HELMET"))
  with self.assertRaises(ValueError):audit(self.items)
 def test_stage(self):
  models=self.root/"inventory";models.mkdir();raw=self.root/"client/data/raw";raw.mkdir(parents=True);(raw/"200000.dat").write_bytes(b"existing")
  payload=encode([(-70,-110,0),(70,-110,0),(0,110,0)],[(0,1,2,32100)])
  rec=[]
  for a in sorted({r[4] for r in old.ROWS+ROWS}):
   (models/(a+".dat")).write_bytes(payload);rec.append({"name":a,"sha256":hashlib.sha256(payload).hexdigest()})
  (models/"model_staging_manifest.json").write_text(json.dumps({"centered_inventory":True,"models":rec}))
  inv=self.root/"verified.json";inv.write_text(json.dumps({"verified_complete_model_inventory":True,"occupied_model_ids":[200000,200001]}))
  p=stage(self.items,[models],raw,inv,self.root/"stage",audit_fn=audit)
  self.assertEqual(128,len(p["items"]));self.assertEqual(120,p["unique_model_files"]);self.assertFalse(p["enabled"])
  self.assertEqual(b"existing",(raw/"200000.dat").read_bytes());self.assertEqual(1,len(list(raw.iterdir())))
 def test_java_mapping(self):
  c=[here/"patch"/"AscendantAppearance.java",here.parents[1]/"Levincia-Client-Master/Levincia-Client/src/main/java/org/necrotic/client/cache/definition/AscendantAppearance.java"]
  j=next(p for p in c if p.exists()).read_text()
  names={int(i):n for i,n in re.findall(r'case (\d+): return "([^"]+)";',j)}
  self.assertEqual(names,{i:c for i,s,c,slot,a in ROWS})
 def test_loot_math(self):
  rows=[{"id":1,"chance":1,"count":[1]},{"id":2,"chance":2,"count":[1]},{"id":3,"chance":2,"count":[1]},{"id":4,"chance":4,"count":[1]}]
  d=expected(rows)
  self.assertEqual(d[1],1);self.assertAlmostEqual(d[2],.21875);self.assertAlmostEqual(d[3],.21875);self.assertAlmostEqual(d[4],.1875)
  self.assertFalse(allowed(9001,22603));self.assertTrue(allowed(9005,22603));self.assertTrue(allowed(9200,22603))
if __name__=="__main__":unittest.main(verbosity=2)
