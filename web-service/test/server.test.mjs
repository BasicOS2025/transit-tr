import test from 'node:test';import assert from 'node:assert/strict';import {server} from '../server.mjs';
test('Standalone HTTP service serves UI, protects internal configuration and validates requests',async()=>{await new Promise(r=>server.listen(0,'127.0.0.1',r));const base='http://127.0.0.1:'+server.address().port;try{
 assert.equal((await fetch(base+'/')).status,200);assert.match(await(await fetch(base+'/live-app.js')).text(),/TransitMap/);
 const cityResponse=await fetch(base+'/api/v2/cities');const data=await cityResponse.json();assert.equal(data.length,39);assert.ok(data.every(c=>!Object.hasOwn(c,'key')));
 assert.ok(data.every(c=>c.status!=='unavailable'));const rail=await(await fetch(base+'/api/v2/rail?city=2&line=%C4%B0ZBAN')).json();assert.equal(rail.lines[0].stations.length,41);assert.equal((await fetch(base+'/api/v2/izban-times?from=1&to=1')).status,400);
 const sparse=await(await fetch(base+'/api/v2/sparse-lines?city=0&day=0')).json();
 assert.equal(sparse.city,0);assert.equal(sparse.day,0);
 assert.ok(sparse.codes.includes('116-1'),'116-1 is one weekday departure');
 assert.ok(!sparse.codes.includes('413'),'413 is a regular service');
 assert.equal((await fetch(base+'/api/v2/sparse-lines?city=0&day=9')).status,400);
 const otherSparse=await(await fetch(base+'/api/v2/sparse-lines?city=1&day=0')).json();
 assert.deepEqual(otherSparse.codes,[],'Unknown-city frequency must not be guessed');
 assert.equal((await fetch(base+'/api/v2/catalog?city=999999')).status,400);
 assert.equal((await fetch(base+'/api/v2/live?city=0&stop=10940&line='+encodeURIComponent('../secret'))).status,400);
 assert.equal((await fetch(base+'/api/v2/nearby?city=0&lat=NaN&lon=32')).status,400);
 assert.equal((await fetch(base+'/api/v2/sync',{method:'POST',headers:{Origin:'https://unrelated.example'}})).status,403);
 assert.equal((await fetch(base+'/api/v2/live',{method:'PUT'})).status,405);
 assert.equal((await fetch(base+'/web-service/data/bursa-bootstrap.json')).status,404);
}finally{await new Promise(r=>server.close(r));}});

// Local-only smoke test: proves integrity of the packaged Transit TR snapshot without contacting a third party.
import {createHash} from 'node:crypto';
import {gunzipSync} from 'node:zlib';
test('Offline manifest and gzip package match SHA-256 and enforce city filter',async()=>{
 await new Promise(resolve=>server.listen(0,'127.0.0.1',resolve));
 const base='http://127.0.0.1:'+server.address().port;
 try{
  const response=await fetch(base+'/api/v2/offline-manifest?city=0');
  assert.equal(response.status,200);
  const manifest=await response.json();
  assert.equal(manifest.version,1);
  assert.equal(manifest.compression,'gzip');
  assert.equal(manifest.packages.length,1);
  const entry=manifest.packages[0];
  assert.equal(entry.city,0);
  assert.equal(entry.source,'Transit TR existing offline catalog');
  assert.equal(entry.providerPermission,'not-independently-verified');
  assert.match(entry.sha256,/^[0-9a-f]{64}$/);
  const pack=await fetch(base+entry.url);
  assert.equal(pack.status,200);
  const bytes=Buffer.from(await pack.arrayBuffer());
  assert.equal(bytes.byteLength,entry.bytes);
  assert.ok(bytes.byteLength<=manifest.maxPackageBytes);
  assert.equal(createHash('sha256').update(bytes).digest('hex'),entry.sha256);
  const payload=JSON.parse(gunzipSync(bytes).toString('utf8'));
  assert.equal(payload.routes.length,entry.routes);
  assert.equal(payload.stops.length,entry.stops);
  assert.equal((await fetch(base+'/api/v2/offline-manifest?city=bad')).status,400);
  const unknown=await(await fetch(base+'/api/v2/offline-manifest?city=9999')).json();
  assert.deepEqual(unknown.packages,[]);
 }finally{await new Promise(resolve=>server.close(resolve));}
});
