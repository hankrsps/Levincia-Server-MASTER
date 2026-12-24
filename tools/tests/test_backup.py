import json
import sys
import tempfile
import unittest
from pathlib import Path
from zipfile import ZipFile

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from levincia_backup import backup, verify, recover, MANIFEST


class BackupTests(unittest.TestCase):
    def test_backup_recovery_and_no_overwrite(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            server = root / "repo" / "Levincia-Server"
            saves = server / "data" / "saves"
            saves.mkdir(parents=True)
            (saves / "synthetic.json").write_text('{"test":true}')
            (saves / "skip.tmp").write_text("partial")
            (saves / "logs").mkdir()
            (saves / "logs" / "skip").write_text("log")
            archive, count = backup(server, root / "private")
            self.assertEqual(count, 1)
            self.assertEqual(verify(archive), 1)
            self.assertEqual(recover(archive, root / "recovered"), 1)
            self.assertEqual((root / "recovered/data/saves/synthetic.json").read_text(), '{"test":true}')
            self.assertFalse((root / "recovered/data/saves/skip.tmp").exists())
            with self.assertRaises(ValueError):
                recover(archive, root / "recovered")
            with self.assertRaises(ValueError):
                backup(server, root / "repo" / "not-private")

    def test_reject_traversal_and_corruption(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            for name in ("data/saves/../../escape", "data/saves/synthetic"):
                archive = root / "bad.zip"
                with ZipFile(archive, "w") as z:
                    z.writestr(name, "tampered")
                    z.writestr(MANIFEST, json.dumps({"version": 1, "files": [
                        {"path": name, "size": 8, "sha256": "invalid"}]}))
                with self.assertRaises(ValueError):
                    recover(archive, root / "recovery")
                self.assertFalse((root / "recovery").exists())


if __name__ == "__main__":
    unittest.main()
