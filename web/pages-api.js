// Static-host transport: only public read-only endpoints, never embedded auth or proxy bypass.
import {staticURL,packURL} from './pages-mode.js';
const local=new Map();
async function json(url,options={}){
 const response=await fetch(url,{...options,credentials:'omit',referrerPolicy:'no-referrer'});
 if(!response.ok)throw Error('Kaynak HTTP '+response.status);
 return response.json();
}
async function asset(name){return json(staticURL(name));}
async function unpack(url){const r=await fetch(url);if(!r.ok||!globalThis.DecompressionStream)throw Error('Paket alınamadı');return new Response(r.body.pipeThrough(new DecompressionStream('gzip'))).json();}
async function cityData(city){if(!local.has(city)){const promise=unpack(packURL(city)).catch(e=>{local.delete(city);throw e;});local.set(city,promise);while(local.size>2)local.delete(local.keys().next().value);}return local.get(city);}
const norm=s=>String(s??'').toLocaleLowerCase('tr-TR').replaceAll('ı','i').normalize('NFD').replace(/[\u0300-\u036f]/g,'');
const position=r=>r&&r.lat!=null&&r.lon!=null&&Number.isFinite(Number(r.lat))&&Number.isFinite(Number(r.lon))&&Number(r.lat)>=35&&Number(r.lat)<=43&&Number(r.lon)>=25&&Number(r.lon)<=45;
const safeId=id=>/^[A-Za-z0-9_-]{1,80}$/.test(String(id));
const sourceError='Bu sağlayıcı GitHub Pages tarayıcısına açık canlı veri sunmuyor veya CORS erişimi engellendi. Android uygulamasını kullanabilirsin.';
async function direct(url,options={}){try{return await json(url,options);}catch(e){if(e.name==='AbortError')throw e;throw Error(sourceError);}}
const match=(a,b)=>!b||String(a).toUpperCase()===String(b).toUpperCase();
const eta=s=>Number.isFinite(s)&&s>=0&&s<86400?s:-1;
const row=(line,name,seconds,extra={})=>({line:String(line??''),name:String(name??''),etaSeconds:eta(seconds),eta:eta(seconds)>=0?Math.ceil(seconds/60)+' dk':'Dakika yok',lat:null,lon:null,...extra});
async function live(city,stop,line,direction,options){
 if(!/^\d{1,8}$/.test(stop)||city===0&&stop.length!==5||!/^[A-Za-z0-9ÇĞİÖŞÜçğıöşü_-]{0,32}$/.test(line))throw Error('Geçersiz durak/hat');
 const s={source:'',rows:[],mapRows:[],separateMapRows:false,receivedAt:Date.now(),refreshMillis:city===1?60000:30000,message:''};
 if(city===0){
  const d=await direct('https://egocptngapi.ego.gov.tr/api/arrivals?stopId='+stop,options);
  if(!d.success||!Array.isArray(d.arrivals)||d.arrivals.length>200)throw Error('EGO varış yanıtı geçersiz');
  s.source='EGO Cepte · durak tahmini';s.rows=d.arrivals.filter(r=>r.routeId!=null&&match(r.routeId,line)&&r.remainingMinutes!=null&&Number(r.remainingMinutes)>=0&&Number(r.remainingMinutes)<1440).map(r=>row(r.routeId,'',Number(r.remainingMinutes)*60,{id:String(r.busId??''),signalAgeSeconds:r.signalAgeSeconds??-1}));s.message='EGO kaynak tahmini; araç GPS konumu bu uçta yok.';
 }else if(city===2){
  const d=await direct('https://openapi.izmir.bel.tr/api/iztek/duragayaklasanotobusler/'+stop,options);
  if(!Array.isArray(d)||d.length>500)throw Error('İzmir kaynak yanıtı geçersiz');
  s.source='İzmir açık veri · durak sayısı';s.rows=d.filter(r=>match(r.HatNumarasi??r.HatNo??r.Hat,line)).map(r=>{const n=r.KalanDurakSayisi==null?NaN:Number(r.KalanDurakSayisi),lat=Number(String(r.KoorX??'').replace(',','.')),lon=Number(String(r.KoorY??'').replace(',','.'));return row(r.HatNumarasi??r.HatNo??r.Hat,r.HatAdi,-1,{eta:Number.isFinite(n)&&n>=0?n+' durak':'Dakika yok',lat,lon});});s.message='Durak sayısı dakika değildir; kaynak GPS zamanı belirtilmiyorsa tazelik doğrulanamaz.';
 }else if(city===1){
  const d=await direct('https://otobusum.metkm.win/v1/stop/'+stop+'/arrivals?city=istanbul',options);
  if(!Array.isArray(d)||d.length>500)throw Error('İETT üçüncü taraf yanıtı geçersiz');
  s.source='İETT / Otobüsüm Anlık (üçüncü taraf)';s.rows=d.filter(r=>match(r.line_code,line)&&(!direction||String(r.route_code).includes('_'+direction+'_'))).map(r=>row(r.line_code,r.line_name,r.minutes_left==null?-1:Number(r.minutes_left)*60,{id:String(r.door_no??''),routeCode:r.route_code,lat:r.lat==null?null:Number(r.lat),lon:r.lng==null?null:Number(r.lng),sourceTime:r.last_location_time}));
 }else throw Error(sourceError);
 s.rows.sort((a,b)=>(a.etaSeconds<0?Infinity:a.etaSeconds)-(b.etaSeconds<0?Infinity:b.etaSeconds));s.mapRows=s.rows.filter(position);
 try{s.stop=(await cityData(city)).stops.find(r=>String(r.code)===stop);}catch{}
 return s;
}
async function schedule(code){if(!/^[A-Za-z0-9-]{1,16}$/.test(code))throw Error('Geçersiz hat');return asset('schedule/'+code+'.json');}
async function route(city,code,variant,direction){
 const d=await cityData(city);const candidates=d.routes.filter(r=>String(r.code)===code||String(r.id)===code);
 const local=candidates.find(r=>variant&&(r.external===variant||d.external?.[r.id]===variant))||candidates.find(r=>String(r.external||d.external?.[r.id]||'').includes('_'+direction+'_'))||candidates[0];
 if(!local)throw Error('Hat katalogda bulunamadı');
 const byId=new Map(d.stops.map(s=>[String(s.id),s]));
 let stops=(d.routeStops?.[local.id]||[]).map(id=>byId.get(String(id))).filter(Boolean),parts=[],schematic=true;
 if(city===0){try{const sch=await schedule(local.code),byCode=new Map(d.stops.map(s=>[String(s.code),s]));stops=sch.stops.map(st=>({...st,lat:byCode.get(String(st.code))?.lat,lon:byCode.get(String(st.code))?.lon}));}catch{}}
 if(safeId(local.id))try{const shape=await unpack(staticURL('route-shapes/'+local.id+'.dbz'));parts=[shape.map(p=>({lat:p[0],lon:p[1]})).filter(position)];schematic=false;}catch{}
 if(!parts.some(p=>p.length>1)){parts=[stops.filter(position)];schematic=true;}
 if(stops.length<2||!parts.some(p=>p.length>1))throw Error('Bu hattın sıralı durak/geometri verisi statik katalogda yok.');
 return {code,name:local.name,stops,parts,schematic,source:'Yerel katalog',notice:schematic?'Şematik durak bağlantısı; gerçek yol geometrisi değildir.':''};
}
let railPromise;
async function railAssets(){return railPromise??=(Promise.all([asset('rail-networks.json'),asset('rail-estimates.json')]).catch(e=>{railPromise=null;throw e;}));}
async function rail(city,id){const [net]=await railAssets();return {lines:net.lines.filter(l=>l.city===city),trains:[],explanation:'GitHub Pages · paketlenmiş istasyon ağı; canlı tren GPS bilgisi yok.'};}
async function journey(city,code,kind,variant,direction){if(kind!=='rail')return {...await route(city,code,variant,direction),rail:false,profile:null,dwell:20};const [net,model]=await railAssets(),lines=net.lines.filter(l=>l.city===city),get=id=>lines.find(l=>l.id===id)?.stations||[],combined=city===0&&code==='M123',l=lines.find(l=>l.id===code),stops=combined?[...get('M2').slice().reverse(),...get('M1').slice(1),...get('M3').slice(1)]:l?.stations;if(!stops||stops.length<2)throw Error('İstasyon ağı eksik');const p=model.profiles.find(p=>p.city===city&&p.id===code);return {code,name:combined?'Koru – OSB/Törekent':l.name,stops,parts:[stops],schematic:true,rail:true,profile:p?{tripSeconds:p.tripSeconds,kind:p.kind}:null,dwell:model.dwellSeconds||20,source:'Paketlenmiş raylı ağ ve süre modeli'};}
async function departures(city,stop){const d=await cityData(city),s=d.stops.find(r=>String(r.code)===stop),out={items:[],message:'Planlı kalkışlar · canlı değildir; paket tarihleri sınırlıdır.'};if(!s||!safeId(s.id))return out;try{const [rows,meta]=await Promise.all([unpack(staticURL('stop-times/'+s.id+'.dbz')),asset('catalog-meta.json')]),routes=new Map(d.routes.map(r=>[String(r.id),r])),now=new Date(Date.now()+10800000),sec=now.getUTCHours()*3600+now.getUTCMinutes()*60+now.getUTCSeconds();for(let off=-1;off<=1;off++){const date=new Date(+now+off*86400000),key=date.toISOString().slice(0,10).replaceAll('-',''),bit=1<<((date.getUTCDay()+6)%7),active=new Map(meta.services.map(s=>[s.id,s.start<=key&&s.end>=key&&!!(s.mask&bit)]));for(const e of meta.exceptions)if(e.date===key)active.set(e.service,e.type===1);for(const [id,service,time] of rows){const delta=time+off*86400-sec,r=routes.get(String(id));if(delta>=0&&delta<86400&&active.get(service)&&r)out.items.push({delta,time:String(Math.floor(time/3600)%24).padStart(2,'0')+':'+String(Math.floor(time/60)%60).padStart(2,'0'),line:r.code,name:r.name});}}out.items.sort((a,b)=>a.delta-b.delta);out.items=out.items.slice(0,8);}catch{}return out;}
export async function pagesApi(method,p={},options={}){
 const city=Number(p.city??0),line=String(p.line??''),stop=String(p.stop??''),direction=p.direction||'G';
 if(method==='cities')return asset('cities.json');
 if(method==='health')return {version:'2.4.0',transport:'direct-browser',runtime:'github-pages'};
 if(method==='sync')return {available:false,running:false,message:'GitHub Pages statik barındırmadır. Toplu eşitleme yok; paketlenmiş saatler kullanılır.'};
 if(method==='statuses')return direct('https://api.ibb.gov.tr/MetroIstanbul/api/MetroMobile/V2/GetServiceStatuses',options);
 if(method==='izban-times'){if(!/^[1-9]\d{0,2}$/.test(p.from)||!/^[1-9]\d{0,2}$/.test(p.to)||p.from===p.to)throw Error('Geçersiz istasyon');return direct('https://openapi.izmir.bel.tr/api/izban/sefersaatleri/'+p.from+'/'+p.to,options);}
 if(method==='live')return live(city,stop,line,p.direction||'',options);
 if(method==='rail')return rail(city,line);
 if(method==='journey')return journey(city,line,p.kind,p.variant,direction);
 if(method==='route')return route(city,line,p.variant,direction);
 if(method==='schedule'){const d=await schedule(line);return p.refresh==='1'?{...d,stale:true}:d;}
 if(method==='stop-times')return departures(city,stop);
 const d=await cityData(city);
 if(method==='catalog'){const q=norm(p.q),offset=Math.max(0,Number(p.offset)||0),rows=(p.kind==='stops'?d.stops:d.routes).filter(r=>norm(r.code+' '+r.name).includes(q));return {items:rows.slice(offset,offset+50).map(r=>({...r,external:d.external?.[r.id]||r.external})),total:rows.length,offset,routes:d.routes.length,stops:d.stops.length,offline:true,message:'Paketlenmiş katalog'};}
 if(method==='nearby'){const lat=Number(p.lat),lon=Number(p.lon);if(!Number.isFinite(lat)||!Number.isFinite(lon))throw Error('Geçersiz koordinat');const a=Math.PI/180;return {items:d.stops.filter(position).map(r=>({...r,distance:12742000*Math.asin(Math.sqrt(Math.min(1,Math.sin((r.lat-lat)*a/2)**2+Math.cos(lat*a)*Math.cos(r.lat*a)*Math.sin((r.lon-lon)*a/2)**2)))})).filter(r=>r.distance<=2000).sort((a,b)=>a.distance-b.distance).slice(0,50)};}
 throw Error('GitHub Pages üzerinde bu servis yok.');
}
