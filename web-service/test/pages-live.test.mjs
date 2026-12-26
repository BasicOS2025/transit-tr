import test from 'node:test';
import assert from 'node:assert/strict';
import {pagesApi} from '../../web/pages-api.js';
import {server} from '../server.mjs';
test('Pages live requests go straight to provider APIs without a Transit TR relay',async()=>{
 const originalFetch=globalThis.fetch,requests=[];
 globalThis.fetch=async input=>{
  const url=String(input);requests.push(url);
  if(url.startsWith('https://egocptngapi.ego.gov.tr/'))return Response.json({success:true,arrivals:[{routeId:'481',remainingMinutes:4,busId:'123'}]});
  if(url.startsWith('https://egocptsrvand.ego.gov.tr/'))return Response.json({status:'TRUE',table:[]});
  throw Error('Unexpected request: '+url);
 };
 try{
  const result=await pagesApi('live',{city:0,stop:'12167',line:''});
  assert.equal(result.rows.length,1);
  assert.equal(result.rows[0].line,'481');
  assert.equal(requests.filter(url=>url.startsWith('https://egocpt')).length,2);
  assert.ok(requests.slice(0,2).every(url=>url.startsWith('https://egocpt')));
  assert.ok(!requests.some(url=>url.includes('vercel.app')));
 }finally{globalThis.fetch=originalFetch;}
});
test('Pages explains that EGO live data is blocked when its endpoints fail CORS',async()=>{
 const originalFetch=globalThis.fetch,requests=[];
 globalThis.fetch=async input=>{requests.push(String(input));throw TypeError('Failed to fetch');};
 try{
  await assert.rejects(pagesApi('live',{city:0,stop:'12167',line:''}),/EGO canlı kaynaklarına tarayıcıdan erişilemedi/);
  assert.equal(requests.length,2);
  assert.ok(requests.every(url=>url.startsWith('https://egocpt')));
 }finally{globalThis.fetch=originalFetch;}
});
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
