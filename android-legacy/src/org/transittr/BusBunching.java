package org.transittr;
import java.util.*;
/** A hint based on distinct, recent live ETA reports; not observed headways or certainty. */
public final class BusBunching {
 private BusBunching(){}
 private static String id(JourneyData.Vehicle v){return v.id.length()>0?v.id:VehicleTelemetry.canonicalPlate(v.plate);}
 public static String warning(JourneyData.Snapshot s,long now){
  if(s==null||s.sourceAgeSeconds>180||s.receivedAt<=0||now<s.receivedAt||now-s.receivedAt>120000)return null;
  ArrayList<JourneyData.Vehicle> rows=s.rows;
  for(int i=0;i<rows.size();i++){
   JourneyData.Vehicle a=rows.get(i);
   if(!usable(a)||LiveTrackingAssistant.remaining(s,a,a.arrivalStop,now)<0)continue;
   for(int j=i+1;j<rows.size();j++){
    JourneyData.Vehicle b=rows.get(j);
    if(!usable(b)||LiveTrackingAssistant.remaining(s,b,b.arrivalStop,now)<0||!a.arrivalStop.equals(b.arrivalStop)||!a.line.equals(b.line)||a.direction!=b.direction||id(a).equals(id(b)))continue;
    long gap=Math.abs(a.etaSeconds-b.etaSeconds);
    if(gap<=180){
     long first=Math.min(a.etaSeconds,b.etaSeconds);
     return "Araç kümelenmesi olası · "+a.line+": iki ayrı aracın bildirilen varışları yaklaşık "+Math.max(1,(first+59)/60)+" dk sonra ve "+Math.max(0,(gap+59)/60)+" dk arayla. Yalnız canlı ETA verisinden çıkarılan uyarıdır.";
    }
   }
  }
  return null;
 }
 private static boolean usable(JourneyData.Vehicle v){
  return v!=null&&!v.estimated&&!v.passed&&v.line!=null&&v.line.length()>0&&v.etaSeconds>=0&&v.etaSeconds<=3600&&id(v).length()>0;
 }
}
