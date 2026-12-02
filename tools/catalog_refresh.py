#!/usr/bin/env python3
"""Conservative Kentkart catalog collector. Never replace a city on incomplete acquisition."""
import argparse, gzip, hashlib, json, pathlib, re, time, unicodedata, urllib.request, urllib.parse
ROOT=pathlib.Path(__file__).resolve().parents[1]
BASE="https://service.kentkart.com/rl1/"
OUT=ROOT/"data"/"catalog-ota"
def norm(x):
 return ''.join(c for c in unicodedata.normalize('NFKD',str(x).lower().replace('ı','i')) if c.isascii() and c.isalnum())
def get(path,params=None):
 time.sleep(1.0)
 url=BASE+path+("?" + urllib.parse.urlencode(params) if params else "")
 with urllib.request.urlopen(urllib.request.Request(url,headers={"User-Agent":"TransitTR-catalog/2.0 (public timetable; github.com/BasicOS2025/transit-tr)","Accept":"application/json"}),timeout=25) as r:
  raw=r.read(4194305)
 if len(raw)>4194304: raise ValueError("response limit")
 d=json.loads(raw)
 if not isinstance(d,dict) or ("result" in d and isinstance(d["result"],dict) and str(d["result"].get("code"))!="0"): raise ValueError("source error (code %s)" % (d.get("result",{}).get("code","unknown") if isinstance(d,dict) and isinstance(d.get("result"),dict) else "unknown"))
 return d
def rows(d,key,limit):
 a=d.get(key)
 if not isinstance(a,list) or not a or len(a)>limit: raise ValueError("missing/oversized "+key)
 return a
def cities():
 text=(ROOT/"android-legacy/src/org/transittr/CityRegistry.java").read_text()
 return [(int(i),n) for i,n in re.findall(r'new City\((\d+),"([^"]+)",[^,]+,[^,]+,"kent(?:-public)?",',text)]
def region_map():
 a=rows(get("api/v2.0/city"),"city",250)
 out={}
 for i,name in cities():
  if i in (3,8): out[i]="004" if i==3 else "026";continue
  names={norm(name)}
  if i==2008:names.update(("eregli","karadenizeregli","zonguldakeregli"))
  match={str(x["id"]).zfill(3) for x in a if norm(x.get("name","")) in names and str(x.get("id","")).isdigit() and 0<int(x["id"])<1000}
  if len(match)==1:out[i]=match.pop()
 return out
def collect(city,region):
 params={"region":region,"lang":"tr"}
 source=get("web/nearest/find",params)
 routes=rows(source,"routeList",4000)
 # Do not claim completeness if the provider advertises additional pages.
 for key in ("hasMore","nextPage","next","nextPageToken"):
  if source.get(key):raise ValueError("route pagination not resolved")
 for key in ("totalCount","routeCount"):
  if key in source and int(source[key])>len(routes):raise ValueError("route count mismatch")
 route_map={};stop_map={};links={}
 for r in routes:
  code=str(r.get("displayRouteCode","")).strip(); external=str(r.get("routeCode",code)).strip()
  if not code or not external:raise ValueError("missing route identifier")
  if code in route_map:
   if route_map[code]["routeCode"]!=external:raise ValueError("ambiguous route "+code)
   continue
  route_map[code]={"displayRouteCode":code,"routeCode":external,"name":str(r.get("name") or r.get("displayName") or code)}
  variants=[]
  for direction in (0,1):
   d=get("api/v2.0/route/info",dict(params,authType=4,displayRouteCode=code,direction=direction,resultType=111111,shapeId="",busStopId=""))
   paths=rows(d,"pathList",64)
   for p in paths:
    seq=[]
    for st in rows(p,"busStopList",1000):
     sid=str(st.get("stopId") or st.get("busStopId") or "").strip()
     name=str(st.get("stopName") or st.get("busStopName") or st.get("name") or "").strip()
     lat,lon=float(st["lat"]),float(st["lng"])
     if not sid or not name or not (35<=lat<=43 and 25<=lon<=45):raise ValueError("invalid stop "+code)
     old=stop_map.get(sid)
     if old and (abs(old["lat"]-lat)>.002 or abs(old["lng"]-lon)>.002):raise ValueError("conflicting stop "+sid)
     stop_map[sid]={"stopId":sid,"name":name,"lat":lat,"lng":lon};seq.append(sid)
    if len(seq)<2:raise ValueError("short route "+code)
    if seq not in variants:variants.append(seq)
  if not variants:raise ValueError("missing variants "+code)
  links[code]=variants
 if len(route_map)>4000 or len(stop_map)>30000 or sum(len(seq) for v in links.values() for seq in v)>200000:raise ValueError("catalog limit")
 return {"schema":1,"city":city,"source":"Kentkart","routes":list(route_map.values()),"stops":list(stop_map.values()),"routeStops":links}
def publish(city,data):
 OUT.mkdir(parents=True,exist_ok=True)
 target=OUT/("city-%d.json.gz"%city)
 if target.exists():
  old=json.loads(gzip.decompress(target.read_bytes()))
  if len(data["routes"])<len(old["routes"]) or len(data["stops"])<len(old["stops"]):raise ValueError("coverage regression; manual review required")
 raw=json.dumps(data,ensure_ascii=False,separators=(",",":")).encode()
 if len(raw)>4194304:raise ValueError("decoded limit")
 packed=gzip.compress(raw,compresslevel=9,mtime=0)
 if len(packed)>1048576:raise ValueError("compressed limit")
 tmp=target.with_suffix(".tmp");tmp.write_bytes(packed);tmp.replace(target)
 checksum=target.with_name(target.name+".sha256"); checksum.write_text(hashlib.sha256(packed).hexdigest()+"\n")
 print(city,len(data["routes"]),len(data["stops"]),hashlib.sha256(packed).hexdigest())
def main():
 p=argparse.ArgumentParser();p.add_argument("--city",type=int);p.add_argument("--collect",action="store_true");a=p.parse_args()
 regions=region_map();failed=0
 for city,name in cities():
  if a.city is not None and city!=a.city:continue
  try:
   if city not in regions:raise ValueError("region not confirmed")
   if a.collect:publish(city,collect(city,regions[city]))
   else:
    d=get("api/trip/search",{"region":regions[city],"authType":4,"keyword":""})
    r=d.get("routeList");st=d.get("stopList")
    if not isinstance(r,list) or not isinstance(st,list):raise ValueError("search schema")
    if not r:
     d=get("api/trip/search",{"region":regions[city],"authType":4,"keyword":"1"})
     r=d.get("routeList");st=d.get("stopList")
     if not isinstance(r,list) or not isinstance(st,list):raise ValueError("search schema")
    if not r and not st:raise ValueError("no records in sample")
    print(name,regions[city],len(r),"sample routes",len(st),"sample stops (not full coverage)")
  except Exception as e:failed+=1;print(name,"FAILED",str(e))
 if failed:raise SystemExit(1)
if __name__=="__main__":main()
