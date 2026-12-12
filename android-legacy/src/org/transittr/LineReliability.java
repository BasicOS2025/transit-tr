package org.transittr;
import java.util.*;
/** Bounded, in-memory stability of provider ETA forecasts for the same stop and vehicle.
 * No claim of actual punctuality, cancelled runs, or fleet-wide reliability. */
public final class LineReliability {
 private static final class Fix {long at,eta;Fix(long t,long e){at=t;eta=e;}}
 private static final class Score {int count,stable;long at;}
 private final LinkedHashMap<String,Fix> fixes=new LinkedHashMap<String,Fix>();
 private final LinkedHashMap<String,Score> scores=new LinkedHashMap<String,Score>();
 private static <T> void trim(LinkedHashMap<String,T> map,int cap){while(map.size()>cap)map.remove(map.keySet().iterator().next());}
 public void observe(int city,String stop,JourneyData.Snapshot s,long now){
  for(JourneyData.Vehicle v:s.rows){long eta=LiveTrackingAssistant.remaining(s,v,stop,now);String id=JourneyWarnings.stableVehicleId(v);
   if(eta<0||id.length()==0||v.line.length()==0)continue;
   String group=city+"|"+stop+"|"+v.line+"|"+v.direction,key=group+"|"+id;Fix old=fixes.get(key);
   if(old!=null&&s.receivedAt-old.at<60000)continue;
   long projected=now+eta*1000;fixes.put(key,new Fix(s.receivedAt,projected));
   if(old!=null&&s.receivedAt-old.at<=300000&&old.eta>=now){Score a=scores.get(group);if(a==null||now-a.at>86400000L){a=new Score();scores.put(group,a);}if(a.count>=100){a.count/=2;a.stable/=2;}a.count++;if(Math.abs(projected-old.eta)<=120000)a.stable++;a.at=now;}
  }trim(fixes,160);trim(scores,80);
 }
 public String summary(int city,String stop,String line,long now){
  int n=0,ok=0;String prefix=city+"|"+stop+"|"+line+"|";
  for(Map.Entry<String,Score> e:scores.entrySet())if(e.getKey().startsWith(prefix)&&now-e.getValue().at<=86400000L){n+=e.getValue().count;ok+=e.getValue().stable;}
  return n<5?"Hat güvenilirliği: yeterli gözlem yok ("+n+"/5)":"Hat ETA tutarlılığı: "+Math.round(ok*100f/n)+"/100 · "+n+" karşılaştırma (gerçek zamanında varış ölçümü değil)";
 }
}
