import test from 'node:test';
import assert from 'node:assert/strict';
import http from 'node:http';
import {readFileSync} from 'node:fs';
import {createHash} from 'node:crypto';
import handler from '../../api/v2/[route].js';

test('Same-origin function serves local contracts without a separate deployment or bypass secret',async()=>{
 const server=http.createServer(handler);
 await new Promise(resolve=>server.listen(0,'127.0.0.1',resolve));
 const base='http://127.0.0.1:'+server.address().port;
 try{
  const health=await (await fetch(base+'/api/v2/health')).json();
  assert.equal(health.version,'2.4.0');
  assert.equal(health.transport,'direct-provider');
  assert.equal(health.runtime,'serverless');
  const cities=await (await fetch(base+'/api/v2/cities')).json();
  assert.ok(cities.length>0);
  assert.ok(cities.every(c=>!Object.hasOwn(c,'key')));
  assert.equal((await fetch(base+'/api/v2/live?city=0&stop=12')).status,400);
  assert.equal((await fetch(base+'/api/v2/catalog?city=999999')).status,400);
  const cat=await (await fetch(base+'/api/v2/catalog?city=0&kind=stops&offset=0')).json();
  assert.ok(Array.isArray(cat.items));
  const m=await (await fetch(base+'/api/v2/offline-manifest?city=0')).json();
  assert.equal(m.packages.length,1);
  const bytes=Buffer.from(await (await fetch(base+m.packages[0].url)).arrayBuffer());
  assert.equal(createHash('sha256').update(bytes).digest('hex'),m.packages[0].sha256);
  const sync=await (await fetch(base+'/api/v2/sync')).json();
  assert.equal(sync.available,false);
  assert.equal((await fetch(base+'/api/v2/sync',{method:'POST'})).status,503);
  assert.equal((await fetch(base+'/api/v2/unknown')).status,404);
  assert.equal((await fetch(base+'/web-service/data/atus-bootstrap.json')).status,404);
 }finally{await new Promise(resolve=>server.close(resolve));}
});

test('Deployment exposes only the web directory and bundles the private server data',()=>{
 const config=JSON.parse(readFileSync(new URL('../../vercel.json',import.meta.url),'utf8'));
 assert.equal(config.outputDirectory,'web');
 assert.equal(config.functions['api/v2/*.js'].includeFiles,'web-service/data/**');
 const source=readFileSync(new URL('../../api/v2/[route].js',import.meta.url),'utf8');
 assert.match(source,/handleRequest\(request,response,\{serverless:true\}\)/);
 assert.doesNotMatch(source,/vercel\.app|VERCEL_AUTOMATION_BYPASS_SECRET|x-vercel-protection-bypass/);
});
