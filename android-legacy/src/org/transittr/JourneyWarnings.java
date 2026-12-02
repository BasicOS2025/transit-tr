package org.transittr;
/** Pure helpers: unknown timestamps must never be presented as fresh GPS. */
public final class JourneyWarnings {
 public static int age(JourneyData.Vehicle v,long now){if(v.estimated||v.observedAt<=0||v.observedAt>now+5000)return -1;return (int)Math.min(Integer.MAX_VALUE,Math.max(0,(now-v.observedAt)/1000));}
 public static String freshness(JourneyData.Vehicle v,long now){int a=age(v,now);return v.estimated?"Tahmini konum":!v.hasPosition()?"GPS yok":a<0?"GPS zamanı bilinmiyor":a<=60?"GPS "+a+" sn önce":a<=180?"GPS "+a+" sn önce · gecikmeli":"GPS eski · "+a/60+" dk";}
 public static boolean matchesArrival(JourneyData.Vehicle v,String stop,String line){return v.etaIsStopArrival&&stop.equals(v.arrivalStop)&&!v.passed&&v.etaSeconds>=0&&v.etaSeconds<86400&&v.signalAgeSeconds>=0&&v.signalAgeSeconds<=180&&v.line.equalsIgnoreCase(line);}
 /** Only source-timestamped, stop-specific predictions are eligible for a live journey ETA. */
 public static boolean freshArrival(JourneyData.Snapshot snap,JourneyData.Vehicle v,String stop,String line,String route,String direction,long now){
  if(v==null||v.estimated||v.passed||!v.etaIsStopArrival||!stop.equals(v.arrivalStop)||!line.equalsIgnoreCase(v.line)||v.etaSeconds<0||v.etaSeconds>=86400||snap.sourceAgeSeconds>180)return false;
  if(direction.length()>0&&!route.equalsIgnoreCase(v.routeCode)&&!v.routeCode.contains("_"+direction+"_"))return false;
  int a=v.signalAgeSeconds>=0?v.signalAgeSeconds:age(v,now);return a>=0&&a<=180;
 }
 /** Reject row-index IDs: these cannot identify the same bus at a different stop. */
 public static String stableVehicleId(JourneyData.Vehicle v){
  if(v==null||v.id==null)return "";String id=v.id.trim();int colon=id.indexOf(':');if(colon<1||colon==id.length()-1||id.length()>100)return "";
  String prefix=id.substring(0,colon),value=id.substring(colon+1).trim();
  if(value.length()==0||value.equals("-")||value.equalsIgnoreCase("null")||value.equals("0")||value.indexOf(':')>=0)return "";
  return prefix.equals("gtfs")||prefix.equals("ego")||prefix.equals("iett")||prefix.equals("eshot")||prefix.equals("atus")||prefix.equals("bursa")?id:"";
 }
 public static long sameBusArrival(JourneyData.Snapshot snap,String id,String stop,String line,String route,String direction,long now,long earliest){
  if(id.length()==0)return -1;long best=-1;
  for(JourneyData.Vehicle v:snap.rows){if(!id.equals(stableVehicleId(v))||!freshArrival(snap,v,stop,line,route,direction,now))continue;long at=now+v.etaSeconds*1000L;if(at<earliest)continue;if(best<0||at<best)best=at;}
  return best;
 }
 public static boolean possiblyMissed(long predicted,long now,long nextEta){return predicted>0&&now>=predicted+90000&&nextEta>=180;}
 public static boolean lastRisk(long last,long ready){return last>0&&ready>=last-300000;}
}
