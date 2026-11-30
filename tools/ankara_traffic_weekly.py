"""Bounded, anonymous weekly bus-speed observations from an explicitly approved bulk feed."""
import argparse
import base64
import hashlib
import datetime as dt
import json
import math
import pathlib
import statistics
import time
import urllib.parse
import urllib.request
from collections import defaultdict

TZ = dt.timezone(dt.timedelta(hours=3))
LIMIT = 4 * 1024 * 1024

def fetch(url):
    class NoRedirect(urllib.request.HTTPRedirectHandler):
        def redirect_request(self, *args, **kwargs):
            return None
    p = urllib.parse.urlsplit(url)
    if p.scheme != "https" or not p.hostname or p.username or p.password or p.fragment or p.query:
        raise ValueError("Approved HTTPS bulk endpoint required; no URL credentials")
    opener = urllib.request.build_opener(NoRedirect())
    with opener.open(urllib.request.Request(url, headers={"User-Agent": "TransitTR/weekly-probes", "Accept": "application/json"}), timeout=20) as response:
        raw = response.read(LIMIT + 1)
    if len(raw) > LIMIT:
        raise ValueError("Response too large")
    return json.loads(raw)

def fixes(doc, now):
    if doc.get("schema") != 1 or doc.get("city") != "Ankara":
        raise ValueError("Unexpected source schema or city")
    rows = doc.get("vehicles")
    if not isinstance(rows, list) or len(rows) > 10000:
        raise ValueError("Invalid fleet")
    out = {}
    for row in rows:
        try:
            ident, line = row["id"], row["line"]
            lat, lon, at = float(row["lat"]), float(row["lon"]), float(row["observed_at"])
            if not isinstance(ident, str) or not ident or len(ident)>100 or not isinstance(line,str) or not line or len(line)>40:
                continue
            if row.get("near_stop") is not False or row.get("estimated") is not False:
                continue
            if not (39.0 <= lat <= 41.0 and 31.0 <= lon <= 34.5 and 0 <= now-at <= 120):
                continue
            if ident not in out or at > out[ident][3]:
                out[ident] = (line, lat, lon, at)
        except (KeyError, ValueError, TypeError, OverflowError):
            continue
    return out

def aggregate(first, second, coverage=None):
    groups = defaultdict(list)
    valid_lines = set()
    valid_vehicles = 0
    for ident, (line, lat, lon, at) in second.items():
        old = first.get(ident)
        if not old or old[0] != line:
            continue
        elapsed = at-old[3]
        y = (lat-old[1])*111195
        x = (lon-old[2])*111195*math.cos(math.radians((lat+old[1])/2))
        meters = math.hypot(x,y)
        if not (10 <= elapsed <= 120 and 60 <= meters <= 2000):
            continue
        speed = meters/elapsed*3.6
        if not 5 <= speed <= 100:
            continue
        cell = (math.floor((lat+old[1])*200), math.floor((lon+old[2])*200),
                int((math.degrees(math.atan2(x,y))+382.5)%360//45))
        groups[cell].append(speed)
        valid_lines.add(line)
        valid_vehicles += 1
    if coverage is not None:
        coverage.update(active_lines=len({row[0] for row in second.values()}), fresh_vehicles=len(second), matched_lines=len(valid_lines), matched_vehicles=valid_vehicles)
    return [{"cell":list(cell),"speed_kmh":round(statistics.median(values),1),"count":len(values)}
            for cell,values in sorted(groups.items()) if len(values)>=3]

def slot(hour):
    return "morning" if hour < 12 else "noon" if hour < 18 else "evening"

def sample(url, output):
    started = dt.datetime.now(TZ)
    if started.weekday()!=2 or not 6<=started.hour<24:
        raise ValueError("Outside Wednesday observation window")
    first = fixes(fetch(url),time.time())
    time.sleep(30)
    second = fixes(fetch(url),time.time())
    coverage = {}
    cells = aggregate(first,second,coverage)
    result = {"schema":1,"city":"Ankara","observed_at":started.isoformat(),
              "coverage":coverage,"cells":cells}
    output.write_text(json.dumps(result,separators=(",",":"))+"\n",encoding="utf8")
    print("Anonymous cells:",len(result["cells"]),"coverage:",json.dumps(coverage))

def index(root, day, output):
    groups = defaultdict(list)
    seen = set()
    windows = set()
    period_coverage = defaultdict(lambda: defaultdict(int))
    for p in sorted(root.glob("**/sample.json")):
        doc=json.loads(p.read_text(encoding="utf8"))
        at=dt.datetime.fromisoformat(doc["observed_at"]).astimezone(TZ)
        if doc.get("schema")!=1 or doc.get("city")!="Ankara" or at.date().isoformat()!=day or at.weekday()!=2 or at.hour<6:
            continue
        key=at.replace(minute=(at.minute//15)*15,second=0,microsecond=0)
        if key in seen:
            continue
        seen.add(key)
        period=slot(at.hour)
        windows.add(period)
        report=period_coverage[period]
        report["sample_windows"]+=1
        for key in ("target_terminals","responded_terminals","paired_terminals","requests","errors","skipped_requests"):
            value=doc.get("coverage",{}).get(key,0)
            if isinstance(value,int) and 0<=value<=10000:report[key]+=value
        for key in ("active_lines","fresh_vehicles","matched_lines","matched_vehicles"):
            value=doc.get("coverage",{}).get(key,0)
            if isinstance(value,int) and 0<=value<=10000:report["peak_"+key]=max(report["peak_"+key],value)
        for cell in doc["cells"]:
            c=tuple(cell["cell"])
            v=float(cell["speed_kmh"])
            if len(c)==3 and 15600<=c[0]<=16400 and 12400<=c[1]<=13800 and 0<=c[2]<8 and 5<=v<=100 and cell["count"]>=3:
                groups[(slot(at.hour),c)].append(v)
    if not seen:
        raise ValueError("No valid observation files; no index generated")
    result={"schema":1,"city":"Ankara","sample_day":day,"valid_for_days":7,
            "kind":"weekly historical bus movement proxy, not live road traffic",
            "slots_observed":sorted(windows),"sample_windows":len(seen),
            "expected_windows":72,"coverage_by_period":{period:dict(period_coverage[period]) for period in ("morning","noon","evening")},
            "cells":[{"slot":period,"cell":list(c),"speed_kmh":round(statistics.median(v),1),"windows":len(v)}
                     for (period,c),v in sorted(groups.items()) if len(v)>=3]}
    output.write_text(json.dumps(result,separators=(",",":"))+"\n",encoding="utf8")
    print("Index cells:",len(result["cells"]),"sample windows:",len(seen))

def pack(source, output):
    doc=json.loads(source.read_text(encoding="utf8"))
    if doc["schema"]!=1 or doc["city"]!="Ankara" or doc["valid_for_days"]!=7:
        raise ValueError("Invalid weekly index")
    periods={"morning":0,"noon":1,"evening":2}
    cells=sorted(doc["cells"],key=lambda row:(-row["windows"],row["slot"],row["cell"]))[:4096]
    if not cells:
        raise ValueError("No sufficiently sampled cells; retain previous index")
    payload={"schema":1,"city":0,"day":doc["sample_day"],"cells":[[periods[row["slot"]],*row["cell"],round(row["speed_kmh"]*10),row["windows"]] for row in cells]}
    raw=json.dumps(payload,separators=(",",":")).encode("ascii")
    if len(raw)>196608:
        raise ValueError("Index size limit")
    output.write_text(json.dumps({"sha256":hashlib.sha256(raw).hexdigest(),"payload":base64.b64encode(raw).decode("ascii")},separators=(",",":"))+"\n",encoding="ascii")
    print("Packed cells:",len(cells))

def self_test():
    a={str(i):("1",39.9,32.8,1000) for i in range(3)}
    b={str(i):("1",39.9,32.802,1030) for i in range(3)}
    assert len(aggregate(a,b))==1
    assert not aggregate(a,{"0":b["0"]})
    assert not aggregate(a,{str(i):("1",39.9,32.8,1030) for i in range(3)})
    assert slot(8)=="morning" and slot(13)=="noon" and slot(20)=="evening"
    print("Synthetic probe tests passed")

if __name__=="__main__":
    parser=argparse.ArgumentParser()
    sub=parser.add_subparsers(dest="cmd",required=True)
    s=sub.add_parser("sample");s.add_argument("--url",required=True);s.add_argument("--output",type=pathlib.Path,required=True)
    i=sub.add_parser("index");i.add_argument("--input",type=pathlib.Path,required=True);i.add_argument("--day",required=True);i.add_argument("--output",type=pathlib.Path,required=True)
    p=sub.add_parser("pack");p.add_argument("--input",type=pathlib.Path,required=True);p.add_argument("--output",type=pathlib.Path,required=True)
    sub.add_parser("self-test")
    args=parser.parse_args()
    if args.cmd=="sample":sample(args.url,args.output)
    elif args.cmd=="index":index(args.input,args.day,args.output)
    elif args.cmd=="pack":pack(args.input,args.output)
    else:self_test()
