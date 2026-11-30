"""Offline pipeline tests; synthetic data only, never publish."""
import base64
import datetime as dt
import hashlib
import json
import pathlib
import sys
import tempfile
import unittest
from unittest.mock import patch
sys.path.insert(0,str(pathlib.Path(__file__).resolve().parents[1]/"tools"))
import ankara_traffic_weekly as traffic
import ankara_terminal_probes as terminal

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

    def test_terminal_catalogue_partition(self):
        pairs,missing=terminal.terminals()
        self.assertGreater(len(pairs),0)
        self.assertEqual(len(pairs),len(set(pairs)))
        partitions=[terminal.batch(pairs,i) for i in range(24)]
        self.assertEqual(sorted(p for part in partitions for p in part),sorted(pairs))
        self.assertTrue(all(len(part)<=32 for part in partitions))
        print("Catalogue terminal pairs:",len(pairs),"missing:",len(missing))

    def test_terminal_parser_and_collection(self):
        at=dt.datetime(2026,11,25,8,7,tzinfo=traffic.TZ)
        stamp=at.timestamp()
        def response(offset,seconds):
            date=(at+dt.timedelta(seconds=seconds)).isoformat()
            return {"status":"TRUE","table":[
                {"arac_no":str(i),"hat_no":"101","lat":"39,901",
                 "lng":str(32.801+offset),"konum_tarihi":date} for i in range(3)
            ]+[{"arac_no":"-","hat_no":"101","lat":39.9,"lng":32.8,"konum_tarihi":date},
               {"arac_no":"wrong","hat_no":"999","lat":39.9,"lng":32.8,"konum_tarihi":date}]}
        self.assertEqual(len(terminal.parse(response(0,0),"101",stamp,{})),3)
        self.assertFalse(terminal.parse(response(0,0),"101",stamp+121,{}))
        self.assertFalse(terminal.parse(response(0,0),"101",stamp,{(39901,32801):[(39.901,32.801)]}))
        self.assertEqual(terminal.source_timestamp("25.11.2026 08:07:00"),stamp)
        with tempfile.TemporaryDirectory() as d:
            out=pathlib.Path(d)/"sample.json"
            with patch.object(terminal.time,"sleep"),patch.object(terminal.time,"time",side_effect=[stamp,stamp+30]),patch.object(terminal.dt,"datetime",wraps=dt.datetime) as clock:
                clock.now.return_value=at
                replies=iter([response(0,0),response(.001,30)])
                terminal.collect([("101","14045")],{},at,out,probe=lambda line,stop:next(replies))
            result=json.loads(out.read_text())
            self.assertEqual(result["coverage"]["paired_terminals"],1)
            self.assertEqual(result["coverage"]["matched_vehicles"],3)
            self.assertEqual(result["coverage"]["requests"],2)
            self.assertEqual(len(result["cells"]),1)

    def test_full_fleet_snapshot(self):
        pairs,missing=terminal.terminals()
        self.assertFalse(missing)
        groups=terminal.terminal_groups(pairs)
        self.assertEqual(sum(len(lines) for lines in groups.values()),len(pairs))
        at=dt.datetime(2026,11,25,8,7,tzinfo=traffic.TZ)
        stamp=at.timestamp()
        def docs(offset,seconds):
            snapshot={}
            for stop,lines in groups.items():
                rows=[{"arac_no":line+":"+str(i),"hat_no":line,"lat":39.901,
                       "lng":32.801+offset,"konum_tarihi":(at+dt.timedelta(seconds=seconds)).isoformat()}
                      for line in sorted(lines) for i in range(3)]
                snapshot[stop]=terminal.parse_terminal({"status":"TRUE","table":rows},lines,stamp+seconds,{})
            return snapshot
        first,second=docs(0,0),docs(.001,60)
        with tempfile.TemporaryDirectory() as d:
            output=pathlib.Path(d)/"sample.json"
            coverage=terminal.fleet_result(groups,first,second,at,output)
            self.assertEqual(coverage["target_lines"],len(pairs))
            self.assertEqual(coverage["paired_terminals"],len(groups))
            self.assertEqual(coverage["matched_vehicles"],len(pairs)*3)
            self.assertEqual(coverage["requests"],len(groups)*2)
            self.assertNotIn("arac_no",output.read_text())
            self.assertGreater(len(json.loads(output.read_text())["cells"]),0)
            with self.assertRaises(ValueError):
                terminal.fleet_result(groups,first,{},at,output)
        print("Full fleet mock snapshot:",len(pairs),"lines,",len(groups),"terminals,",len(pairs)*3,"vehicles")

    def test_fleet_pair_dedup(self):
        a=("101",39.9,32.8,1000)
        b=("101",39.9,32.801,1030)
        c=("101",39.9,32.802,1060)
        first,second=terminal.fleet_merge({"11111":{"bus":a},"22222":{"bus":b}},{"11111":{"bus":b},"22222":{"bus":c}})
        self.assertEqual(first,{"bus":b})
        self.assertEqual(second,{"bus":c})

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
