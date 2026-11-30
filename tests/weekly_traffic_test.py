"""Offline pipeline tests; synthetic data only, never publish."""
import base64
import datetime as dt
import hashlib
import json
import pathlib
import sys
import tempfile
import unittest
sys.path.insert(0,str(pathlib.Path(__file__).resolve().parents[1]/"tools"))
import ankara_traffic_weekly as traffic

class Pipeline(unittest.TestCase):
    def test_all_active_lines_pipeline(self):
        with tempfile.TemporaryDirectory() as d:
            root=pathlib.Path(d)
            day=dt.date(2026,11,25)
            for hour in (8,13,19):
                for minute in (7,22,37):
                    at=dt.datetime.combine(day,dt.time(hour,minute),traffic.TZ)
                    stamp=at.timestamp()
                    def doc(offset):
                        return {"schema":1,"city":"Ankara","vehicles":[
                            {"id":f"synthetic-{i}","line":str(i//3),"lat":39.901,
                             "lon":32.801+offset+(i//3)*.005,
                             "observed_at":stamp+(30 if offset else 0),
                             "near_stop":False,"estimated":False} for i in range(120)]}
                    coverage={}
                    rows=traffic.aggregate(traffic.fixes(doc(0),stamp),traffic.fixes(doc(.001),stamp+30),coverage)
                    self.assertEqual(coverage["active_lines"],40)
                    self.assertEqual(coverage["matched_lines"],40)
                    self.assertEqual(coverage["matched_vehicles"],120)
                    self.assertEqual(len(rows),40)
                    folder=root/f"{hour}-{minute}"
                    folder.mkdir()
                    (folder/"sample.json").write_text(json.dumps({"schema":1,"city":"Ankara","observed_at":at.isoformat(),"cells":rows}))
            raw=root/"weekly-index.json"
            packed=root/"envelope.json"
            traffic.index(root,day.isoformat(),raw)
            traffic.pack(raw,packed)
            self.assertEqual(json.loads(raw.read_text())["sample_windows"],9)
            outer=json.loads(packed.read_text())
            payload=base64.b64decode(outer["payload"],validate=True)
            self.assertEqual(hashlib.sha256(payload).hexdigest(),outer["sha256"])
            obj=json.loads(payload)
            self.assertEqual(len(obj["cells"]),120)
            self.assertEqual({c[0] for c in obj["cells"]},{0,1,2})
            self.assertTrue(all(c[5]==3 for c in obj["cells"]))
            self.assertNotIn(b"synthetic-",payload)
            self.assertNotIn(b'"id"',payload)
            self.assertLess(len(payload),196608)
            modified=bytearray(payload);modified[-1]^=1
            self.assertNotEqual(hashlib.sha256(modified).hexdigest(),outer["sha256"])

    def test_reject_invalid_and_sparse(self):
        row={"id":"test","line":"test","lat":39.9,"lon":32.8,"observed_at":1000,"near_stop":False,"estimated":False}
        for bad in (dict(row,near_stop=True),dict(row,estimated=True),dict(row,observed_at=800),dict(row,observed_at=1001),dict(row,lat=0)):
            self.assertFalse(traffic.fixes({"schema":1,"city":"Ankara","vehicles":[bad]},1000))
        with tempfile.TemporaryDirectory() as d:
            root=pathlib.Path(d)
            with self.assertRaises(ValueError):traffic.index(root,"2026-11-25",root/"index.json")
            (root/"index.json").write_text(json.dumps({"schema":1,"city":"Ankara","valid_for_days":7,"sample_day":"2026-11-25","cells":[]}))
            with self.assertRaises(ValueError):traffic.pack(root/"index.json",root/"envelope.json")
            self.assertFalse((root/"envelope.json").exists())

if __name__=="__main__":
    unittest.main(verbosity=2)
