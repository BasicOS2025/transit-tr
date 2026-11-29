// Shared deterministic single-line journey calculation; no location history or upstream calls.
export function distance(a,b){
 if(!a||!b||![a.lat,a.lon,b.lat,b.lon].every(Number.isFinite)||Math.abs(a.lat)>85||Math.abs(b.lat)>85||Math.abs(a.lon)>180||Math.abs(b.lon)>180||!a.lat||!b.lat||!a.lon||!b.lon)return null;
 return Math.hypot((a.lon-b.lon)*Math.cos((a.lat+b.lat)*Math.PI/360),a.lat-b.lat)*111195;
}
export function planJourney(stops,board,destination,{rail=false,profile=null,dwell=20}={}){
 if(!Array.isArray(stops)||stops.length<2||!Number.isInteger(board)||!Number.isInteger(destination)||board<0||destination<0||board>=stops.length||destination>=stops.length||board===destination||(!rail&&destination<board))throw new Error('Geçerli biniş, iniş ve yön seç');
 const direction=destination>board?1:-1;
 const distances=stops.slice(1).map((s,i)=>distance(stops[i],s));
 const duration=profile?.tripSeconds?.[direction>0?0:1];
 const timetable=rail&&Number.isFinite(duration)&&duration>0&&distances.every(d=>d!==null)&&distances.reduce((a,b)=>a+b,0)>0;
 const total=timetable?distances.reduce((a,b)=>a+b,0):0;
 const travel=timetable?Math.max(duration*.5,duration-dwell*(stops.length-2)):0;
 const wait=timetable?(duration-travel)/Math.max(1,stops.length-2):0;
 const legs=[];
 for(let i=board;i!==destination;i+=direction){
  const d=distances[Math.min(i,i+direction)],end=direction>0?stops.length-1:0;
  legs.push({from:stops[i],to:stops[i+direction],seconds:d===null?null:Math.max(1,Math.round(timetable?travel*d/total+(i+direction!==end?wait:0):d/(rail?8:4)+20))});
 }
 return {legs,remainingStops:legs.length,seconds:legs.some(l=>l.seconds===null)?null:legs.reduce((sum,l)=>sum+l.seconds,0),timing:timetable?'timetable-estimate':'distance-estimate',estimated:true};
}
