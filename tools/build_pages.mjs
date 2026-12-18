// Offline-only build. Publish an allowlisted UI and sanitized transport snapshots, never server credentials.
import {mkdirSync,cpSync,readFileSync,writeFileSync,existsSync,rmSync,readdirSync} from 'node:fs';
import {resolve,join} from 'node:path';
import {gzipSync,gunzipSync} from 'node:zlib';
import {createHash} from 'node:crypto';
import {cities,catalog,DATA} from '../web-service/transport.mjs';
const out=resolve(process.argv[2]||'_site');
if(out===resolve('.')||out===resolve('web')||out===resolve('web-service'))throw Error('Unsafe output');
mkdirSync(out,{recursive:true});
const dir=join(out,'pages-data');mkdirSync(dir,{recursive:true});
const write=(name,value)=>writeFileSync(join(dir,name),JSON.stringify(value));
const ui=['index.html','style.css','live-app.js','map.js','smart-tools.js','journey.js','journey-core.js','places.js','first-run.js','offline-bootstrap.js','pages-mode.js','pages-api.js','manifest.webmanifest','privacy.txt','terms.txt','favicon.webp','icon-192.png','icon-512.png','icons','fonts'];
for(const name of ui)cpSync(join('web',name),join(out,name),{recursive:true});
const clean=(row,keys)=>Object.fromEntries(keys.filter(k=>Object.hasOwn(row,k)).map(k=>[k,row[k]]));
const list=cities.filter(c=>c.status!=='unavailable').map(c=>clean(c,['id','name','lat','lon','provider','status','routeCount','stopCount']));

const ids=new Set(),stopIds=new Set();
for(const c of list){
 const d=catalog(c.id);if(d.status==='unavailable'||d.status==='partial')console.warn('Catalogue incomplete:',c.id,c.name,d.status);c.catalogStatus=d.status||'catalog';const routes=d.routes.map(r=>clean(r,['id','code','name','type','external','routeNo'])),stops=d.stops.map(r=>clean(r,['id','code','name','type','lat','lon']));
 const routeStops=Object.fromEntries(routes.filter(r=>Array.isArray(d.routeStops?.[r.id])).map(r=>[r.id,d.routeStops[r.id]]));
 const external=Object.fromEntries(routes.filter(r=>typeof d.external?.[r.id]==='string').map(r=>[r.id,d.external[r.id]]));
 const safe={routes,stops,routeStops,external,status:d.status||'catalog'};
 const bytes=gzipSync(JSON.stringify(safe),{level:9});
 if(bytes.length>1048576)throw Error('Catalogue exceeds selected-city package limit: '+c.id);
 writeFileSync(join(dir,'catalog-'+c.id+'.gz'),bytes);
 write('manifest-'+c.id+'.json',{version:1,compression:'gzip',packages:[{city:c.id,url:'./pages-data/catalog-'+c.id+'.gz',bytes:bytes.length,sha256:createHash('sha256').update(bytes).digest('hex'),source:'Transit TR existing offline catalog',providerPermission:'not-independently-verified',routes:routes.length,stops:stops.length}]});
 c.routeCount=routes.length;c.stopCount=stops.length;
 for(const r of routes)ids.add(String(r.id));
 for(const r of stops)stopIds.add(String(r.id));
}
write('cities.json',list);
for(const name of ['rail-networks.json','rail-estimates.json','catalog-meta.json'])cpSync(join(DATA,name),join(dir,name));
// Copy only locally held shapes and stop times referenced by published IDs.
for(const [folder,allowed] of [['route-shapes',ids],['stop-times',stopIds]]){
 const src=join(DATA,folder),dst=join(dir,folder);mkdirSync(dst,{recursive:true});
 for(const id of allowed){if(!/^[A-Za-z0-9_-]{1,80}$/.test(id))continue;const name=id+'.dbz';if(existsSync(join(src,name)))cpSync(join(src,name),join(dst,name));}
}
const raw=gunzipSync(readFileSync(join(DATA,'ego-schedules.dbz')));let offset=4;const count=raw.readInt32BE(0),sparseDays=[[],[],[]];mkdirSync(join(dir,'schedule'),{recursive:true});
for(let i=0;i<count;i++){const n=raw.readUInt16BE(offset);offset+=2;const code=raw.subarray(offset,offset+n).toString('utf8');offset+=n;const size=raw.readInt32BE(offset);offset+=4;const row=JSON.parse(raw.subarray(offset,offset+size).toString('utf8'));offset+=size;if(/^[A-Za-z0-9-]{1,16}$/.test(code)){write('schedule/'+code+'.json',clean(row,['code','name','origin','destination','duration_minutes','days','stops','synced_at','source']));if(row.code===code&&Array.isArray(row.days)&&row.days.length===3)for(let day=0;day<3;day++)if(Array.isArray(row.days[day])&&row.days[day].length<=2)sparseDays[day].push(code);}}
write('sparse-ego.json',{city:0,days:sparseDays});
const html=readFileSync(join(out,'index.html'),'utf8').replace('<head>','<head><meta name="transit-host" content="github-pages">');writeFileSync(join(out,'index.html'),html);
cpSync('web/sw-pages.js',join(out,'sw-v140.js'));writeFileSync(join(out,'.nojekyll'),'');
console.log('Static Pages package:',list.length,'city/operator records; no server runtime.');
