import test from 'node:test';
import assert from 'node:assert/strict';
import {defaultLiveServer,getLiveServer,pagesApi,setLiveServer} from '../../web/pages-api.js';
import {server} from '../server.mjs';
const storage=()=>{const values=new Map();return {getItem:key=>values.has(key)?values.get(key):null,setItem:(key,value)=>values.set(key,String(value)),removeItem:key=>values.delete(key)};};
test('Pages live requests use the Transit TR server by default',async()=>{
 const originalFetch=globalThis.fetch,originalStorage=globalThis.localStorage,requests=[];
 globalThis.localStorage=storage();
 globalThis.fetch=async input=>{
  const url=String(input);requests.push(url);
  if(url.startsWith(defaultLiveServer+'/api/v2/live?'))return Response.json({source:'EGO',rows:[{line:'481',eta:'4 dk',etaSeconds:240}],mapRows:[],receivedAt:Date.now()});
  throw Error('Unexpected request: '+url);
 };
 try{
  assert.equal(getLiveServer(),defaultLiveServer);
  const result=await pagesApi('live',{city:0,stop:'12167',line:''});
  assert.equal(result.rows.length,1);
  assert.equal(result.rows[0].line,'481');
  assert.ok(result.source.includes('Transit TR sunucusu'));
  assert.equal(requests.length,1);
  assert.ok(requests[0].startsWith(defaultLiveServer+'/api/v2/live?'));
 }finally{globalThis.fetch=originalFetch;if(originalStorage===undefined)delete globalThis.localStorage;else globalThis.localStorage=originalStorage;}
});
test('Pages falls back to direct provider APIs when the Transit TR server fails',async()=>{
 const originalFetch=globalThis.fetch,originalStorage=globalThis.localStorage,requests=[];
 globalThis.localStorage=storage();
 globalThis.fetch=async input=>{
  const url=String(input);requests.push(url);
  if(url.startsWith(defaultLiveServer+'/'))throw TypeError('Failed to fetch');
  if(url.startsWith('https://egocptngapi.ego.gov.tr/'))return Response.json({success:true,arrivals:[{routeId:'481',remainingMinutes:4,busId:'123'}]});
  if(url.startsWith('https://egocptsrvand.ego.gov.tr/'))return Response.json({status:'TRUE',table:[]});
  throw Error('Unexpected request: '+url);
 };
 try{
  const result=await pagesApi('live',{city:0,stop:'12167',line:''});
  assert.equal(result.rows.length,1);
  assert.equal(result.rows[0].line,'481');
  assert.equal(requests.filter(url=>url.startsWith('https://egocpt')).length,2);
  assert.ok(requests[0].startsWith(defaultLiveServer+'/api/v2/live?'));
  assert.ok(requests.slice(1,3).every(url=>url.startsWith('https://egocpt')));
 }finally{globalThis.fetch=originalFetch;if(originalStorage===undefined)delete globalThis.localStorage;else globalThis.localStorage=originalStorage;}
});
test('Pages can disable or restore its configurable live server',()=>{
 const originalStorage=globalThis.localStorage;
 globalThis.localStorage=storage();
 try{
  assert.equal(setLiveServer(''), '');
  assert.equal(getLiveServer(),'');
  assert.equal(setLiveServer(defaultLiveServer),defaultLiveServer);
  assert.equal(getLiveServer(),defaultLiveServer);
 }finally{if(originalStorage===undefined)delete globalThis.localStorage;else globalThis.localStorage=originalStorage;}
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
