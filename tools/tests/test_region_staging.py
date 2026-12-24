import sys
import json
import hashlib
import tempfile
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[2]/"custom-assets/maps/expansion-v1"))
from stage_regions import allocate, index_read, index_write, origins_parse, stage
from build_maps import home, progression, ashen


class RegionToolsTest(unittest.TestCase):
    def test_allocation_collision_and_round_trip(self):
        origins=origins_parse(["home:8:8","progression:10:8","ashen:12:8"])
        old=[(1, 2, 3)]
        result=allocate(old,[(2,4,5)],{6,7,8},100,origins)
        self.assertEqual(len(result),12)
        ids=[i for row in result for i in row[-2:]]
        self.assertEqual(len(set(ids)),24)
        self.assertFalse(set(ids)&set(range(2,9)))
        with tempfile.TemporaryDirectory() as temp:
            path=Path(temp)/"idx"
            rows=old+[(rid,a,b) for _,_,_,rid,a,b in result]
            index_write(path,rows)
            self.assertEqual(index_read(path),rows)
        with self.assertRaises(ValueError):
            allocate([(8<<8|8,2,3)],[],set(),100,origins)
        with self.assertRaises(ValueError):
            allocate([],[],set(),10,origins)
        with self.assertRaises(ValueError):
            allocate([],[],set(),100,dict(origins,ashen=(75,15)))


    def test_stage_on_synthetic_cache_inventory(self):
        # These fake IDs exist only in a temporary synthetic fixture, never game data.
        with tempfile.TemporaryDirectory() as tmp:
            root=Path(tmp)
            server=root/"server.idx"
            client=root/"client.idx"
            index_write(server,[(1,2,3)])
            index_write(client,[(2,4,5)])
            maps=root/"server_maps"
            maps.mkdir()
            (maps/"6.gz").write_bytes(b"placeholder")
            inv=root/"inventory.json"
            inv.write_text(json.dumps({"verified_complete_index4_inventory":True,
                "client_map_index_sha256":hashlib.sha256(client.read_bytes()).hexdigest(),
                "occupied_map_file_ids":[4,5],
                "client_map_slot_count":100}))
            source=[m.serial() for m in (home(),progression(),ashen())]
            terrains=sorted({t for m in source for row in m["tiles"] for t in row})
            details=sorted({p["kind"] for m in source for p in m["details"]})
            palette=root/"palette.json"
            palette.write_text(json.dumps({"verified_against_target_cache":True,
                "underlays":{t:i+1 for i,t in enumerate(terrains)},
                "objects":{d:{"id":i+1,"type":10} for i,d in enumerate(details)}}))
            origins=origins_parse(["home:8:8","progression:10:8","ashen:12:8"])
            output=root/"staging"
            stage(server,client,maps,inv,palette,origins,output)
            self.assertEqual(len(list((output/"maps").glob("*.gz"))),24)
            self.assertEqual(len(index_read(output/"server_map_index")),13)
            self.assertEqual(len(index_read(output/"client_map_index")),13)
            self.assertEqual(index_read(server),[(1,2,3)])
            self.assertEqual(index_read(client),[(2,4,5)])
            self.assertEqual(len(list(maps.iterdir())),1)


if __name__=="__main__":
    unittest.main()
