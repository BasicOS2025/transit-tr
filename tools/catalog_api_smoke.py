#!/usr/bin/env python3
"""Read-only smoke probes; no credentials, no bulk collection."""
import json, time, urllib.request, urllib.parse, urllib.error
from catalog_refresh import cities, region_map
BASE="https://service.kentkart.com/rl1/"
def probe(label,path,params):
 time.sleep(1.2)
 try:
  url=BASE+path+"?"+urllib.parse.urlencode(params)
  with urllib.request.urlopen(urllib.request.Request(url,headers={"Accept":"application/json","User-Agent":"TransitTR public catalogue smoke test"}),timeout=15) as r:
   status=r.status; raw=r.read(1048577)
  if len(raw)>1048576: raise ValueError("response limit")
  d=json.loads(raw)
  if not isinstance(d,dict): raise ValueError("not object")
  result=d.get("result",{})
  code=result.get("code") if isinstance(result,dict) else None
  print(json.dumps({"test":label,"http":status,"provider_code":code if isinstance(code,(int,str)) and str(code).isdigit() else None,"arrays":{k:len(d[k]) for k in ("routeList","stopList","pathList","busStopList") if isinstance(d.get(k),list)}, "path_stop_counts":[len(p.get("busStopList",[])) for p in d.get("pathList",[]) if isinstance(p,dict)]},ensure_ascii=False),flush=True)
  return d if code is None or str(code)=="0" else {}
 except urllib.error.HTTPError as e: print(label,"HTTP",e.code,flush=True)
 except Exception as e: print(label,type(e).__name__,flush=True)
 return {}
def main():
 try: regions=region_map()
 except Exception as e: print("region discovery",type(e).__name__);return
 for city,name in cities():
  if city not in regions: print(name,"unresolved region");continue
  p={"region":regions[city],"authType":4}
  empty=probe(name+" empty search","api/trip/search",dict(p,keyword=""))
  d=probe(name+" search","api/trip/search",dict(p,keyword="1"))
  rows=d.get("routeList",[])
  if isinstance(rows,list) and rows and isinstance(rows[0],dict):
   code=rows[0].get("displayRouteCode")
   if code:
    for direction in (0,1):
     probe(name+" direction "+str(direction),"api/v2.0/route/info",dict(p,displayRouteCode=code,direction=direction,resultType=111111,shapeId="",busStopId=""))
if __name__=="__main__":main()
