import test from 'node:test';
import assert from 'node:assert/strict';
import {cities,catalog} from '../transport.mjs';
test('Every registered city has a safe catalogue shape, including partial or absent sources',()=>{
 for(const city of cities){
  const data=catalog(city.id);
  assert.ok(Array.isArray(data.routes),'routes: '+city.id);
  assert.ok(Array.isArray(data.stops),'stops: '+city.id);
 }
 assert.ok(catalog(0).routes.length>0);
 assert.ok(catalog(0).stops.length>0);
 const unknown=catalog(99999);
 assert.equal(unknown.status,'unavailable');
 assert.deepEqual(unknown.routes,[]);
 assert.deepEqual(unknown.stops,[]);
});
