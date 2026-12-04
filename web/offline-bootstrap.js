// First-launch download of Transit TR's own compressed, versioned catalog snapshots.
// No third-party API is contacted here. Never bypass provider authentication.
export const VERIFIED_PACK_CACHE='transit-verified-packs-v1';
const MAX_PACK_BYTES=2*1024*1024;
const CACHE_BUDGET=6*1024*1024;
const pending=new Map();
function validEntry(entry,city){
 return entry&&entry.city===city&&entry.url==='/api/v2/offline?city='+city&&
 Number.isSafeInteger(entry.bytes)&&entry.bytes>0&&entry.bytes<=MAX_PACK_BYTES&&
 /^[0-9a-f]{64}$/.test(entry.sha256)&&entry.source==='Transit TR existing offline catalog';
}
async function sha256(bytes){
 const digest=await crypto.subtle.digest('SHA-256',bytes);
 return Array.from(new Uint8Array(digest),b=>b.toString(16).padStart(2,'0')).join('');
}
async function verifiedMatch(cache,request,entry){
 const saved=await cache.match(request);
 if(!saved)return false;
 const bytes=await saved.arrayBuffer();
 if(bytes.byteLength===entry.bytes&&(await sha256(bytes))===entry.sha256)return true;
 await cache.delete(request);
 return false;
}
async function limitCache(cache,keep){
 let size=0;
 const keys=await cache.keys();
 const rows=[];
 for(const req of keys){const res=await cache.match(req);if(!res)continue;const bytes=(await res.arrayBuffer()).byteLength;size+=bytes;rows.push({req,bytes});}
 for(const item of rows){if(size<=CACHE_BUDGET)break;if(item.req.url===keep.url)continue;await cache.delete(item.req);size-=item.bytes;}
}
async function download(city){
 if(!Number.isSafeInteger(city)||city<0||!globalThis.caches||!globalThis.crypto?.subtle)return {ok:false,reason:'unsupported'};
 try{
  const manifest=await fetch('/api/v2/offline-manifest?city='+city,{cache:'no-store',credentials:'same-origin'});
  if(!manifest.ok||manifest.redirected)return {ok:false,reason:'manifest-unavailable'};
  const config=await manifest.json();
  if(config.version!==1||config.compression!=='gzip'||!Array.isArray(config.packages))return {ok:false,reason:'invalid-manifest'};
  const entry=config.packages.find(x=>x.city===city);
  if(!validEntry(entry,city)||!entry.routes&&!entry.stops)return {ok:false,reason:'no-usable-package'};
  const url=new URL(entry.url,location.origin);
  if(url.origin!==location.origin)return {ok:false,reason:'cross-origin'};
  const request=new Request(url.href,{credentials:'same-origin'});
  const cache=await caches.open(VERIFIED_PACK_CACHE);
  if(await verifiedMatch(cache,request,entry))return {ok:true,fromCache:true,city};
  const response=await fetch(request,{cache:'no-store'});
  if(!response.ok||response.redirected)return {ok:false,reason:'download-unavailable'};
  const declaredLength=Number(response.headers.get('Content-Length'));
  if(declaredLength&&declaredLength!==entry.bytes)return {ok:false,reason:'size-mismatch'};
  const bytes=await response.arrayBuffer();
  if(bytes.byteLength!==entry.bytes||bytes.byteLength>MAX_PACK_BYTES)return {ok:false,reason:'size-mismatch'};
  if((await sha256(bytes))!==entry.sha256)return {ok:false,reason:'digest-mismatch'};
  await cache.put(request,new Response(bytes,{headers:{'Content-Type':'application/octet-stream','X-Content-SHA256':entry.sha256}}));
  await limitCache(cache,request);
  return {ok:true,fromCache:false,city};
 }catch{return {ok:false,reason:'unavailable'};}
}
export function primeOfflineCity(city){
 if(!pending.has(city)){const promise=download(city).finally(()=>pending.delete(city));pending.set(city,promise);}
 return pending.get(city);
}
export async function readVerifiedOfflineCity(city){
 if(!globalThis.caches||!Number.isSafeInteger(city))return null;
 try{return await(await caches.open(VERIFIED_PACK_CACHE)).match('/api/v2/offline?city='+city)||null;}catch{return null;}
}
