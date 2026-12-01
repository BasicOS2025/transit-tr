#!/usr/bin/env python3
"""Discover public Kayseri route detail links and audit ordered stop tables."""
import re, time, urllib.request, urllib.parse, urllib.robotparser
from html.parser import HTMLParser
BASE="https://www.kayseriulasim.com"
UA="TransitTR-CatalogAudit"
class Page(HTMLParser):
 def __init__(self):
  super().__init__(); self.links=[]; self.rows=[]; self.row=None; self.cell=None
 def handle_starttag(self,t,a):
  if t=="a": self.links.append(dict(a).get("href",""))
  if t=="tr": self.row=[]
  if t in ("td","th") and self.row is not None: self.cell=[]
 def handle_data(self,d):
  if self.cell is not None:self.cell.append(d)
 def handle_endtag(self,t):
  if t in ("td","th") and self.cell is not None:
   self.row.append(" ".join("".join(self.cell).split())); self.cell=None
  if t=="tr" and self.row is not None:self.rows.append(self.row);self.row=None
def main():
 robots=urllib.robotparser.RobotFileParser(BASE+"/robots.txt");robots.read()
 def get(path):
  url=urllib.parse.urljoin(BASE,path)
  if urllib.parse.urlsplit(url).netloc!="www.kayseriulasim.com" or not robots.can_fetch(UA,url):raise ValueError("source disallowed")
  time.sleep(2)
  with urllib.request.urlopen(urllib.request.Request(url,headers={"User-Agent":UA}),timeout=25) as r: raw=r.read(2000001)
  if len(raw)>2000000:raise ValueError("page limit")
  page=Page();page.feed(raw.decode("utf-8",errors="replace"));return page
 index=get("/hatlar/otobus")
 codes={m.group(1) for h in index.links if (m:=re.search(r"/HatDetay/([0-9]+)/",h))}
 # Known publicly linked example is a smoke probe, not a complete index.
 print("Discovered route codes:",len(codes),flush=True)
 for code in sorted(codes or {"30"},key=int)[:1000]:
  for direction in ("DEPARTURE","ARRIVAL"):
   page=get("/OtobusTramvayHatlariHatDetay/HatDetay/"+code+"/?HAT_TURU=bus&HAT_YON="+direction)
   rows=[r for r in page.rows if len(r)==2 and r[0].isdigit() and r[1]]
   print(code,direction,"candidate stop rows",len(rows),flush=True)
 if not codes:raise SystemExit("Dynamic index unresolved; no complete catalogue produced")
if __name__=="__main__":main()
