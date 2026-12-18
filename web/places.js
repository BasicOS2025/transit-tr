import {distance} from './journey-core.js';
const DEFAULT='https://photon.komoot.io/api/';
const cache=new Map();let pending=false,lastRequest=0;
export function endpoint(){try{return localStorage.getItem('transit:geocoder')||DEFAULT;}catch{return DEFAULT;}}
export function configure(value){const u=new URL(value.trim()||DEFAULT);if(u.protocol!=='https:'||u.username||u.password||u.search||u.hash)throw Error('HTTPS arama adresi gerekli.');if(u.pathname==='/')u.pathname=u.hostname==='nominatim.openstreetmap.org'?'/search':'/api/';if(!/\/(api\/?|search|search\.php)$/.test(u.pathname))throw Error('Photon /api veya Nominatim /search adresi gerekli.');localStorage.setItem('transit:geocoder',u.href);return u.href;}
export async function searchPlaces(query,city){
 const q=(query.trim()+' '+city.name).trim();if(query.trim().length<2||q.length>160)throw Error('2–160 karakter arası yer adı gir.');
 const u=new URL(endpoint()),ph=/\/api\/?$/.test(u.pathname),key=u.href+'|'+q.toLocaleLowerCase('tr-TR');if(cache.has(key))return cache.get(key);
 if(pending||Date.now()-lastRequest<1500)throw Error('Önceki sorgunun tamamlanmasını bekle.');
 const params=ph?{q,limit:'8',bbox:'25,35,45,43',lat:String(city.lat),lon:String(city.lon)}:{q,limit:'8',format:'jsonv2',countrycodes:'tr','accept-language':'tr'};
 u.search=new URLSearchParams(params);pending=true;lastRequest=Date.now();const abort=new AbortController(),timer=setTimeout(()=>abort.abort(),15000);
 try{const r=await fetch(u,{signal:abort.signal,credentials:'omit',referrerPolicy:'no-referrer'});if(!r.ok)throw Error('Yer arama servisi HTTP '+r.status);const raw=await r.text();if(raw.length>131072)throw Error('Yanıt sınırı aşıldı');const d=JSON.parse(raw);
 const rows=ph?(d.features||[]).filter(f=>f.geometry?.type==='Point'&&(!f.properties?.countrycode||f.properties.countrycode.toUpperCase()==='TR')).map(f=>({name:[...new Set(['name','street','housenumber','district','city','state'].map(k=>f.properties?.[k]).filter(Boolean))].join(', '),lat:f.geometry.coordinates[1],lon:f.geometry.coordinates[0]})):d.map(p=>({name:p.display_name,lat:Number(p.lat),lon:Number(p.lon)}));
 const out=rows.filter(x=>x.name&&Number.isFinite(x.lat)&&Number.isFinite(x.lon)&&x.lat>=35&&x.lat<=43&&x.lon>=25&&x.lon<=45).slice(0,8);cache.set(key,out);while(cache.size>16)cache.delete(cache.keys().next().value);return out;
 }finally{pending=false;clearTimeout(timer);}
}
export function autoRoutes(data,rails,from,to,sparseCodes=new Set()){
 const nodes=new Map(),lines=[];for(const s of data.stops||[])if(distance(s,s)!==null)nodes.set('b'+s.id,s);
 for(const r of data.routes||[]){if(/^7[0-9]{2}/.test(String(r.code||''))||sparseCodes.has(String(r.code||'')))continue;if(r.type&&!/otob|bus/i.test(r.type))continue;const ids=(data.routeStops?.[r.id]||[]).map(id=>'b'+id);if(ids.length>1)lines.push({code:r.code,name:r.name,rail:false,ids});}
 for(const r of rails||[]){const ids=r.stations.map((s,i)=>{const id='r'+r.id+':'+i;nodes.set(id,s);return id;});if(ids.length>1){lines.push({code:r.id,name:r.name,rail:true,ids});lines.push({code:r.id,name:r.name,rail:true,ids:ids.slice().reverse()});}}
 if(nodes.size>30000||lines.length>4000||lines.reduce((n,l)=>n+l.ids.length,0)>200000)throw Error('Şehir ağı tarayıcı arama sınırını aşıyor.');
 const grid=new Map(),key=(x,y)=>x+':'+y,cell=s=>[Math.floor(s.lon*250),Math.floor(s.lat*250)],rank=l=>l.t+Math.max(0,(l.rides||0)-1)*1200,put=(m,l)=>{if(!m.has(l.id)||rank(m.get(l.id))>rank(l))m.set(l.id,l);};
 let frontier=new Map();for(const [id,s] of nodes){if(distance(s,s)===null)continue;const k=key(...cell(s));if(!grid.has(k))grid.set(k,[]);grid.get(k).push(id);const d=distance(from,s);if(d!==null&&d<=1000)put(frontier,{id,t:d/1.2});}
 const boarded=new Map(frontier),ridden=new Map(),results=[];let best=Infinity;
 while(frontier.size){const arrivals=new Map();for(const l of lines){let boarding=null,idx=0,t=0,last=null;for(let i=0;i<l.ids.length;i++){const id=l.ids[i],s=nodes.get(id);if(!s||distance(s,s)===null){boarding=null;last=null;continue;}if(boarding&&last){t+=distance(last,s)/(l.rail?8:4)+20;put(arrivals,{id,t,prev:boarding,line:l,a:idx,b:i,rides:(boarding.rides||0)+1});}const candidate=frontier.get(id),cost=candidate?candidate.t+(l.rail?180:300):Infinity;if(candidate&&(!boarding||cost+(candidate.rides||0)*1200<t+(boarding.rides||0)*1200)){boarding=candidate;idx=i;t=cost;}last=s;}}
 for(const [id,l] of arrivals){if(ridden.has(id)&&rank(ridden.get(id))<=rank(l))arrivals.delete(id);else ridden.set(id,l);}if(!arrivals.size)break;
 let chosen=null,score=best;for(const l of arrivals.values()){const d=distance(nodes.get(l.id),to);if(d!==null&&d<=1000&&rank(l)+d/1.2<score){score=rank(l)+d/1.2;chosen=l;}}
 if(chosen){best=score;const legs=[];let walk=distance(nodes.get(chosen.id),to);for(let l=chosen;l;l=l.prev){if(l.line){legs.unshift({code:l.line.code,name:l.line.name,rail:l.line.rail,stops:l.line.ids.slice(l.a,l.b+1).map(id=>nodes.get(id))});}else walk+=distance(nodes.get(l.id),l.prev?nodes.get(l.prev.id):from)||0;}results.push({legs,seconds:chosen.t+distance(nodes.get(chosen.id),to)/1.2,walkMeters:walk,transfers:Math.max(0,legs.length-1)});if(results.length>3)results.splice(1,1);}
 const next=new Map();for(const l of arrivals.values()){put(next,{...l,t:l.t+60,prev:l,rides:l.rides||0,line:null});const s=nodes.get(l.id),[x,y]=cell(s);for(let a=-1;a<=1;a++)for(let b=-1;b<=1;b++)for(const id of grid.get(key(x+a,y+b))||[]){if(id===l.id)continue;const d=distance(s,nodes.get(id));if(d!==null&&d<=300)put(next,{id,t:l.t+d/1.2+60,prev:l,rides:l.rides||0});}}
 for(const [id,l] of next){if(boarded.has(id)&&rank(boarded.get(id))<=rank(l))next.delete(id);else boarded.set(id,l);}frontier=next;
 }return results.sort((a,b)=>(a.seconds+1200*a.transfers)-(b.seconds+1200*b.transfers));
}
