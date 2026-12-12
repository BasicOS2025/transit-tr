import test from 'node:test';
import assert from 'node:assert/strict';
import {server} from '../server.mjs';
test('Opt-in Pages CORS permits only Pages origin and read-only live route',async()=>{
 process.env.TRANSIT_PAGES_LIVE='1';
 await new Promise(r=>server.listen(0,'127.0.0.1',r));const base='http://127.0.0.1:'+server.address().port;
 try{
  const origin='https://basicos2025.github.io';
  const pre=await fetch(base+'/api/v2/live',{method:'OPTIONS',headers:{Origin:origin}});
  assert.equal(pre.status,204);assert.equal(pre.headers.get('access-control-allow-origin'),origin);
  const invalid=await fetch(base+'/api/v2/live?city=0&stop=1',{headers:{Origin:origin}});assert.equal(invalid.status,400);assert.equal(invalid.headers.get('access-control-allow-origin'),origin);
  const wrong=await fetch(base+'/api/v2/live?city=0&stop=1',{headers:{Origin:'https://unrelated.example'}});assert.equal(wrong.headers.get('access-control-allow-origin'),null);
  const health=await fetch(base+'/api/v2/health',{headers:{Origin:origin}});assert.equal(health.headers.get('access-control-allow-origin'),null);
 }finally{delete process.env.TRANSIT_PAGES_LIVE;await new Promise(r=>server.close(r));}
});
