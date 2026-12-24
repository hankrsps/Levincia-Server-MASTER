import contextlib, gzip, importlib.util, io, json, pathlib, struct, tempfile, unittest
P=pathlib.Path(__file__).resolve().parents[1]/"levincia_healthcheck.py"
spec=importlib.util.spec_from_file_location("health",P)
m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m)
def index(rows):return struct.pack(">H",len(rows))+b"".join(struct.pack(">HHH",*r) for r in rows)
class HealthTests(unittest.TestCase):
    def setUp(self):
        self.temp=tempfile.TemporaryDirectory();self.root=pathlib.Path(self.temp.name)/"Levincia-Server"
        for name in m.REQUIRED:
            f=self.root/name;f.parent.mkdir(parents=True,exist_ok=True)
            f.write_bytes(b'[]' if name.endswith(".json") else b'test')
        (self.root/"data/clipping/map_index").write_bytes(index([(1234,1,2)]))
        self.maps=self.root/"data/clipping/maps";self.maps.mkdir()
        for i in (1,2):(self.maps/f"{i}.gz").write_bytes(gzip.compress(b"fixture"))
    def tearDown(self):self.temp.cleanup()
    def run_check(self,*args):
        with contextlib.redirect_stdout(io.StringIO()) as out:result=m.main(["--server-root",str(self.root),*args])
        return result,out.getvalue()
    def test_clean(self):self.assertEqual(self.run_check("--deep")[0],0)
    def test_missing(self):
        (self.maps/"2.gz").unlink()
        code,msg=self.run_check("--strict");self.assertEqual(code,1);self.assertIn("referenced map files missing",msg)
    def test_broken_gzip(self):
        (self.maps/"2.gz").write_bytes(b"broken")
        self.assertEqual(self.run_check("--deep")[0],2)
    def test_index_duplicate(self):
        (self.root/"data/clipping/map_index").write_bytes(index([(1,1,2),(1,3,4)]))
        self.assertEqual(self.run_check()[0],2)
    def test_index_truncated(self):
        (self.root/"data/clipping/map_index").write_bytes(index([(1,1,2)])[:-1])
        self.assertEqual(self.run_check()[0],2)
    def test_client_mismatch(self):
        client=pathlib.Path(self.temp.name)/"client-index";client.write_bytes(index([(1234,1,3)]))
        code,msg=self.run_check("--client-map-index",str(client),"--strict")
        self.assertEqual(code,1);self.assertIn("shared mappings disagree",msg)
    def test_json_invalid(self):
        (self.root/"data/def/json/drops.json").write_text("invalid")
        self.assertEqual(self.run_check()[0],2)
    def test_client_filter(self):
        self.assertTrue(m.client_accepts(3535)); self.assertTrue(m.client_accepts(3700));self.assertTrue(m.client_accepts(5253))
        self.assertFalse(m.client_accepts(3555));self.assertFalse(m.client_accepts(5181))
    def test_missing_required(self):
        (self.root/"data/def/txt/items.txt").unlink();self.assertEqual(self.run_check()[0],2)
if __name__=="__main__":unittest.main()
