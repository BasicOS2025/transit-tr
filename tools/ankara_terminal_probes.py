"""Rate-limited EGO terminal/line probe adapter, gated by permission in Actions."""
import argparse
import concurrent.futures
import threading
import os
import datetime as dt
import gzip
import json
import math
import pathlib
import re
import struct
import time
import urllib.error
import urllib.parse
import urllib.request
from collections import defaultdict
import ankara_traffic_weekly as core

ROOT=pathlib.Path(__file__).resolve().parents[1]
ASSETS=ROOT/"android-legacy/assets"
BASE="https://egocptsrvand.ego.gov.tr/mblSrv14/service.asp"

def terminals():
    pairs=[]
    missing=[]
    codes=sorted({r["code"] for r in json.loads((ROOT/"data/raw/ankara-lines.json").read_text(encoding="utf8")) if r.get("type")=="Otobüs"})
    for code in codes:
        if not re.fullmatch(r"[A-Za-z0-9-]{1,16}",code):
            missing.append(code);continue
        p=ASSETS/"ego-times"/(code+".json")
        try:
            row=json.loads(p.read_text(encoding="utf8"))
            if row["code"]!=code:raise ValueError("line mismatch")
            stops=row["stops"]
            last=max(stops,key=lambda x:int(x["seq"]))
            stop=str(last["code"])
            if not re.fullmatch(r"[0-9]{5}",stop):raise ValueError("stop code")
            pairs.append((code,stop))
        except (OSError,ValueError,KeyError,TypeError):
            missing.append(code)
    return pairs,missing

def stop_grid():
    grid=defaultdict(list)
    with gzip.open(ASSETS/"catalog-stream-0.dbz","rb") as f:
        def integer():return struct.unpack(">i",f.read(4))[0]
        def string():return f.read(struct.unpack(">H",f.read(2))[0])
        magic,routes,stops=integer(),integer(),integer()
        if magic!=0x54524331 or not 0<=routes<=4000 or not 0<=stops<=30000:raise ValueError("catalog")
        for _ in range(routes):
            integer();string();string();string();integer()
        for _ in range(stops):
            integer();string();string();lat,lon=struct.unpack(">dd",f.read(16));integer()
            if 39<=lat<=41 and 31<=lon<=34.5:grid[(int(lat*1000),int(lon*1000))].append((lat,lon))
    if not grid:raise ValueError("no static stop coordinates")
    return grid

def near_stop(grid,lat,lon):
    x,y=int(lat*1000),int(lon*1000)
    for dx in (-1,0,1):
        for dy in (-1,0,1):
            for a,b in grid.get((x+dx,y+dy),()):
                if math.hypot((lat-a)*111195,(lon-b)*111195*math.cos(math.radians(lat)))<=50:return True
    return False

def source_timestamp(value):
    stamp=str(value or "").strip()
    try:
        parsed=dt.datetime.fromisoformat(stamp.replace("Z","+00:00"))
        if parsed.tzinfo is None:parsed=parsed.replace(tzinfo=core.TZ)
        return parsed.timestamp()
    except ValueError:
        pass
    for fmt in ("%d.%m.%Y %H:%M:%S","%d.%m.%Y %H:%M:%S.%f"):
        try:return dt.datetime.strptime(stamp,fmt).replace(tzinfo=core.TZ).timestamp()
        except ValueError:pass
    return None

def batch(pairs,slot):
    if not 0<=slot<24:raise ValueError("invalid slot")
    selected=pairs[slot::24]
    if len(selected)>32:raise ValueError("batch exceeds approved bounded design")
    return selected

def parse(doc,line,now,grid,max_rows=100):
    if not isinstance(doc,dict) or str(doc.get("status","")).upper()!="TRUE" or not isinstance(doc.get("table"),list) or len(doc["table"])>max_rows:
        raise ValueError("EGO response schema/status")
    result={}
    for row in doc["table"]:
        try:
            if not isinstance(row,dict):continue
            ident=str(row.get("arac_no") or "").strip()
            if not ident or ident=="-" or len(ident)>80:continue
            codes={str(row.get(k) or "").strip() for k in ("hat_kisa_kod","hat_no","hat_kod")}
            if line.casefold() not in {code.casefold() for code in codes}:continue
            lat=float(str(row["lat"]).replace(",","."));lon=float(str(row["lng"]).replace(",","."))
            observed=source_timestamp(row.get("konum_tarihi"))
            if observed is None or not 0<=now-observed<=120 or not (39<=lat<=41 and 31<=lon<=34.5):continue
            if near_stop(grid,lat,lon):continue
            if ident not in result or observed>result[ident][3]:result[ident]=(line,lat,lon,observed)
        except (ValueError,KeyError,TypeError):continue
    return result

class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self,*args,**kwargs):return None

def fetch(line,stop):
    params={"FNC":"Otobus" if line else "Otobusler","VER":"3.1.0","LAN":"tr","DURAK":stop}
    if line:params["HAT"]=line
    url=BASE+"?"+urllib.parse.urlencode(params)
    opener=urllib.request.build_opener(NoRedirect())
    req=urllib.request.Request(url,headers={"User-Agent":"TransitTR/weekly-research","Accept":"application/json","Accept-Encoding":"identity"})
    with opener.open(req,timeout=12) as response:raw=response.read(262145)
    if len(raw)>262144:raise ValueError("response limit")
    try:text=raw.decode("utf8")
    except UnicodeDecodeError:text=raw.decode("cp1254")
    return json.loads(text)

def merge(target,rows):
    for ident,row in rows.items():
        if ident not in target or row[3]>target[ident][3]:target[ident]=row

def collect(pairs,grid,started,output,probe=fetch):
    first,second={},{}
    ok=set()
    responded=set()
    active=set()
    observed_vehicles=set()
    attempts=0
    failures=0
    deadline=min(started+dt.timedelta(minutes=10),started.replace(minute=(started.minute//15)*15,second=0,microsecond=0)+dt.timedelta(minutes=15))
    # Groups of five keep repeat observation intervals bounded; no concurrency.
    for i in range(0,len(pairs),5):
        if dt.datetime.now(core.TZ)>=deadline-dt.timedelta(seconds=18):break
        group=pairs[i:i+5]
        local={}
        for repeat in (0,1):
            if repeat:
                if dt.datetime.now(core.TZ)>=deadline-dt.timedelta(seconds=48):break
                time.sleep(30)
            for line,stop in group:
                if dt.datetime.now(core.TZ)>=deadline-dt.timedelta(seconds=18):
                    break
                try:
                    attempts+=1
                    rows=parse(probe(line,stop),line,time.time(),grid)
                    responded.add((line,stop))
                    if rows:active.add(line);observed_vehicles.update(rows)
                    if repeat and (line,stop) in local:
                        # Preserve matched pairs together when a bus appears in multiple queries.
                        for ident,new in rows.items():
                            old=local[(line,stop)].get(ident)
                            if not old or not 10<=new[3]-old[3]<=120:continue
                            if ident not in second or new[3]>second[ident][3]:
                                first[ident]=old;second[ident]=new
                        ok.add((line,stop))
                    elif not repeat:local[(line,stop)]=rows
                except urllib.error.HTTPError as e:
                    failures+=1
                    if e.code in (401,403,429,503):raise RuntimeError("Provider denied or throttled; stop collection") from None
                except (OSError,ValueError,TypeError):failures+=1
                if failures>=3:raise RuntimeError("Repeated provider errors; stop collection")
                time.sleep(5)
    coverage={}
    cells=core.aggregate(first,second,coverage)
    coverage.update(target_lines=len({line for line,_ in pairs}),target_terminals=len(pairs),responded_terminals=len(responded),queried_lines=len({line for line,_ in ok}),paired_terminals=len(ok),active_lines=len(active),fresh_vehicles=len(observed_vehicles),requests=attempts,errors=failures,skipped_requests=2*len(pairs)-attempts)
    if not ok:raise ValueError("No terminal completed both observations")
    result={"schema":1,"city":"Ankara","observed_at":started.isoformat(),"coverage":coverage,"cells":cells}
    output.write_text(json.dumps(result,separators=(",",":"))+"\n",encoding="utf8")
    print("Terminal probe coverage:",json.dumps(coverage),"anonymous cells:",len(cells))
    return coverage

def terminal_groups(pairs):
    groups=defaultdict(set)
    for line,stop in pairs:groups[stop].add(line)
    return dict(sorted(groups.items()))

def parse_terminal(doc,lines,now,grid):
    if not isinstance(doc,dict) or str(doc.get("status","")).upper()!="TRUE" or not isinstance(doc.get("table"),list) or len(doc["table"])>1000:
        raise ValueError("EGO multi-line response schema/status or size")
    rows={}
    for line in sorted(lines):
        for ident,fix in parse(doc,line,now,grid,max_rows=1000).items():
            old=rows.get(ident)
            if old is None or fix[3]>old[3]:rows[ident]=fix
    return rows

def fleet_merge(first,second):
    a,b={},{}
    for stop in first.keys() & second.keys():
        for ident,new in second[stop].items():
            old=first[stop].get(ident)
            if not old or old[0]!=new[0] or not 10<=new[3]-old[3]<=120:continue
            if ident not in b or new[3]>b[ident][3]:a[ident],b[ident]=old,new
    return a,b

def fleet_result(groups,first,second,started,output):
    a,b=fleet_merge(first,second)
    coverage={}
    cells=core.aggregate(a,b,coverage)
    active={r[0] for sweep in (first,second) for rows in sweep.values() for r in rows.values()}
    vehicles={ident for sweep in (first,second) for rows in sweep.values() for ident in rows}
    both=first.keys() & second.keys()
    coverage.update(target_lines=len(set().union(*groups.values())),target_terminals=len(groups),
                    responded_terminals=len(first.keys() | second.keys()),paired_terminals=len(both),
                    queried_lines=len({line for stop in both for line in groups[stop]}),
                    active_lines=len(active),fresh_vehicles=len(vehicles),requests=len(first)+len(second),
                    errors=0,skipped_requests=2*len(groups)-len(first)-len(second))
    if len(both)!=len(groups):raise ValueError("Incomplete fleet sweep; do not publish")
    result={"schema":1,"city":"Ankara","observed_at":started.isoformat(),"coverage":coverage,"cells":cells}
    output.write_text(json.dumps(result,separators=(",",":"))+"\n",encoding="utf8")
    print("Fleet snapshot coverage:",json.dumps(coverage),"anonymous cells:",len(cells))
    return coverage

def fleet_snapshot(pairs,grid,started,output,rate,workers,probe=fetch):
    # A full-fleet sweep has a separate provider-approved rate and volume budget.
    groups=terminal_groups(pairs)
    if not groups or not 0<rate<=5 or not 1<=workers<=4 or len(groups)/rate>75:
        raise ValueError("Approved rate cannot complete a bounded fleet sweep")
    lock=threading.Lock()
    halted=threading.Event()
    next_call=0.0
    def request(item,deadline):
        nonlocal next_call
        stop,lines=item
        try:
            with lock:
                if halted.is_set():raise RuntimeError("Collection stopped")
                delay=max(0,next_call-time.monotonic())
                if time.monotonic()+delay>=deadline:raise RuntimeError("Sweep deadline")
                if delay:time.sleep(delay)
                if halted.is_set():raise RuntimeError("Collection stopped")
                next_call=time.monotonic()+1/rate
            if halted.is_set():raise RuntimeError("Collection stopped")
            doc=probe(None,stop)
            return stop,parse_terminal(doc,lines,time.time(),grid)
        except Exception:
            halted.set()
            raise
    def sweep():
        deadline=time.monotonic()+90
        with concurrent.futures.ThreadPoolExecutor(max_workers=workers) as pool:
            futures=[pool.submit(request,item,deadline) for item in groups.items()]
            try:return dict(f.result() for f in concurrent.futures.as_completed(futures))
            except Exception:
                halted.set()
                for f in futures:f.cancel()
                raise
    before=time.monotonic()
    first=sweep()
    time.sleep(max(0,30-(time.monotonic()-before)))
    second=sweep()
    return fleet_result(groups,first,second,started,output)

def main():
    p=argparse.ArgumentParser();p.add_argument("mode",choices=["plan","sample","smoke","fleet","fleet-smoke"]);p.add_argument("--output",type=pathlib.Path);args=p.parse_args()
    pairs,missing=terminals()
    print("Catalogue lines:",len(pairs)+len(missing),"terminal pairs:",len(pairs),"missing:",len(missing),"distinct last stops:",len({s for _,s in pairs}))
    if args.mode=="plan":return
    if not args.output:raise ValueError("output required")
    now=dt.datetime.now(core.TZ)
    if args.mode in ("fleet","fleet-smoke"):
        if os.environ.get("ANKARA_FLEET_APPROVED")!="true":raise ValueError("Separate fleet provider approval required")
        if args.mode=="fleet" and (now.weekday()!=2 or not 6<=now.hour<24):raise ValueError("outside observation window")
        if missing:raise ValueError("Missing terminal catalogue entries")
        coverage=fleet_snapshot(pairs,stop_grid(),now,args.output,float(os.environ["ANKARA_FLEET_RPS"]),int(os.environ.get("ANKARA_FLEET_WORKERS","4")))
        if args.mode=="fleet-smoke" and not coverage["matched_vehicles"]:raise ValueError("No real moving GPS pairs; fleet speed not verified")
        return
    if args.mode=="sample":
        if now.weekday()!=2 or not 6<=now.hour<24:raise ValueError("outside observation window")
        slot=((now.hour-6)%6)*4+now.minute//15
        pairs=batch(pairs,slot)
    else:
        pairs=pairs[:1]
        if not pairs:raise ValueError("no terminal")
        if now.minute%15>=13:raise ValueError("retry smoke in next window")
    coverage=collect(pairs,stop_grid(),now,args.output)
    if args.mode=="smoke" and not coverage["matched_vehicles"]:
        raise ValueError("Smoke test: no valid moving GPS pair; real speed not verified")

if __name__=="__main__":main()
