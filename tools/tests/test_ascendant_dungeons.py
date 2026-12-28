import hashlib,json,sys,tempfile,unittest
from pathlib import Path
here=Path(__file__).resolve().parent
for root in (here,here.parents[1]/"custom-assets"/"ascendant"):
 if (root/"stage_dungeons.py").is_file():sys.path.insert(0,str(root));break
from stage_dungeons import allocate,stage,index_read,index_write
from build_dungeons import aetherdeep,verdant,protected_layout
class Tests(unittest.TestCase):
 def test_safe_allocation(self):
  r=allocate([(256,4,5)],[(256,4,5)],{1,2,3},4000,{"aetherdeep":(5,5),"verdant":(8,5)})
  self.assertEqual(18,len(r));self.assertEqual(36,len({i for a in r for i in a[-2:]}))
  self.assertFalse({1,2,3,4,5}&{i for a in r for i in a[-2:]})
 def test_collisions(self):
  for origins in ({"aetherdeep":(5,5),"verdant":(7,7)},{"aetherdeep":(75,15),"verdant":(8,5)},{"aetherdeep":(254,4),"verdant":(8,5)}):
   with self.assertRaises(ValueError):allocate([],[],set(),4000,origins)
  with self.assertRaises(ValueError):allocate([],[],set(),10,{"aetherdeep":(5,5),"verdant":(8,5)})
 def test_fixture_staging(self):
  with tempfile.TemporaryDirectory() as tmp:
   t=Path(tmp);sv=t/"sv";cl=t/"cl";maps=sv/"maps";maps.mkdir(parents=True);cl.mkdir()
   (maps/"1.gz").write_bytes(b"existing");si=sv/"map_index";ci=cl/"map_index"
   index_write(si,[(256,1,2)]);index_write(ci,[(256,1,2)])
   inv=t/"inventory.json";inv.write_text(json.dumps({"verified_complete_index4_inventory":True,"client_map_index_sha256":hashlib.sha256(ci.read_bytes()).hexdigest(),"occupied_map_file_ids":[1,2],"client_map_slot_count":4000}))
   layouts=[protected_layout(m) for m in (aetherdeep(),verdant())];underlays=sorted({x for d in layouts for row in d["tiles"] for x in row});objects=sorted({p["kind"] for d in layouts for p in d["details"]})
   palette=t/"palette.json";palette.write_text(json.dumps({"verified_against_target_cache":True,"underlays":{k:i+1 for i,k in enumerate(underlays)},"objects":{k:{"id":i+1,"type":10} for i,k in enumerate(objects)}}))
   out=t/"stage";r=stage(si,ci,maps,inv,palette,{"aetherdeep":(5,5),"verdant":(8,5)},out)
   self.assertEqual(18,len(r));self.assertEqual(19,len(index_read(out/"client_map_index")));self.assertEqual(36,len(list((out/"maps").glob("*.gz"))));self.assertEqual([(256,1,2)],index_read(ci));self.assertEqual(b"existing",(maps/"1.gz").read_bytes())
   self.assertTrue(all(d["stats"]["all_anchors_accessible"] for d in layouts))
   with self.assertRaises(ValueError):stage(si,ci,maps,inv,palette,{"aetherdeep":(5,5),"verdant":(8,5)},sv/"unsafe")
if __name__=="__main__":unittest.main(verbosity=2)
