// Static, permission-gated transport data registry. No vendor/private endpoints.
import {createHash} from 'node:crypto';
import {gzipSync} from 'node:zlib';
import {cities,catalog} from './transport.mjs';

const MAX_PACKAGE_BYTES=2*1024*1024;
const MAX_UNCOMPRESSED_BYTES=12*1024*1024;
const MAX_CONFIG_BYTES=64*1024;
const metadata={version:1,format:'transit-tr-offline-v1',compression:'gzip',
 policy:'Only locally held, attributable Transit TR catalogs are served. This endpoint does not query Moovit or other third-party services.'};
const payloads=new Map();
function sha(bytes){return createHash('sha256').update(bytes).digest('hex');}
export function offlinePackage(city){
 if(!cities.some(c=>c.id===city&&c.status!=='unavailable'))return null;
 const known=payloads.get(city);if(known)return known;
 const raw=Buffer.from(JSON.stringify(catalog(city)));
 if(raw.length>MAX_UNCOMPRESSED_BYTES)return null;
 const zipped=gzipSync(raw,{level:9});
 if(zipped.length>MAX_PACKAGE_BYTES)return null;
 const item={city,bytes:zipped,sha256:sha(zipped),size:zipped.length,originalSize:raw.length,
   routeCount:catalog(city).routes.length,stopCount:catalog(city).stops.length};
 payloads.set(city,item);
 while(payloads.size>4)payloads.delete(payloads.keys().next().value);
 return item;
}
export function offlineManifest(city=null){
 const entries=cities.filter(c=>c.status!=='unavailable'&&(city===null||c.id===city)).map(c=>{
  const item=offlinePackage(c.id);
  if(!item)return null;
  return {city:c.id,name:c.name,url:'/api/v2/offline?city='+c.id,
   sha256:item.sha256,bytes:item.size,originalBytes:item.originalSize,
   routes:item.routeCount,stops:item.stopCount,
   source:'Transit TR existing offline catalog',
   providerPermission:'not-independently-verified'};
 }).filter(Boolean);
 return {...metadata,packages:entries,maxPackageBytes:MAX_PACKAGE_BYTES,
  maxConfigBytes:MAX_CONFIG_BYTES,generatedFrom:'local catalog snapshots'};
}
