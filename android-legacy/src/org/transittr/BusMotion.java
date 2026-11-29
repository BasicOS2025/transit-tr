package org.transittr;
import java.util.*;
/** Local, transient probe measurements. Not road congestion or traffic sensor data. */
public final class BusMotion {
 private static final long MAX_AGE=180000L;
 private static final int MAX=256;
 private int city=-1;
 private static final class Fix {final JourneyData.Station position;final long at;final String line,variant;Fix(JourneyData.Vehicle v){position=new JourneyData.Station("",v.lat,v.lon);at=v.observedAt;line=v.line;variant=v.routeCode;}}
 public static final class Sample {public final JourneyData.Station a,b;public final double kmh;public final long at;Sample(Fix a,Fix b,double speed){this.a=a.position;this.b=b.position;kmh=speed;at=b.at;}}
 private final LinkedHashMap<String,Fix> fixes=new LinkedHashMap<String,Fix>();
 private final LinkedHashMap<String,Sample> speeds=new LinkedHashMap<String,Sample>();
 public void clear(){fixes.clear();speeds.clear();city=-1;}
 public void observe(int chosen,JourneyData.Snapshot snapshot,long now){
  if(chosen!=city){clear();city=chosen;}
  expire(now);
  if(snapshot==null)return;
  for(JourneyData.Vehicle v:snapshot.mapVehicles()){
   if(v==null||v.estimated||!v.hasPosition()||v.id==null||v.id.length()==0||v.id.endsWith(":")||v.line==null||v.line.length()==0||v.observedAt<=0||v.observedAt>now||now-v.observedAt>MAX_AGE)continue;
   Fix next=new Fix(v),old=fixes.get(v.id);
   if(old!=null&&next.at<=old.at)continue;
   if(old!=null&&next.line.equals(old.line)&&next.variant.equals(old.variant)){
    double seconds=(next.at-old.at)/1000.0,meters=JourneyPlanner.distance(old.position,next.position),speed=meters/seconds*3.6;
    // Skip stationary/idling buses and points close to known stops, never interpret lack of movement as congestion.
    if(seconds>=10&&seconds<=120&&meters>=60&&meters<=2500&&speed>=5&&speed<=100&&!nearStop(old.position,snapshot.busStops)&&!nearStop(next.position,snapshot.busStops)){
     speeds.remove(v.id);speeds.put(v.id,new Sample(old,next,speed));
    }else speeds.remove(v.id);
   }else speeds.remove(v.id);
   fixes.remove(v.id);fixes.put(v.id,next);while(fixes.size()>MAX){String key=fixes.keySet().iterator().next();fixes.remove(key);speeds.remove(key);}
  }
 }
 private static boolean nearStop(JourneyData.Station point,ArrayList<JourneyData.Station> stops){for(JourneyData.Station s:stops)if(JourneyPlanner.valid(s)&&JourneyPlanner.distance(point,s)<=50)return true;return false;}
 private void expire(long now){Iterator<Map.Entry<String,Fix>> i=fixes.entrySet().iterator();while(i.hasNext()){Map.Entry<String,Fix> e=i.next();if(now-e.getValue().at>MAX_AGE||now<e.getValue().at){speeds.remove(e.getKey());i.remove();}}}
 public ArrayList<Sample> samples(int chosen,long now){expire(now);return chosen==city?new ArrayList<Sample>(speeds.values()):new ArrayList<Sample>();}
}
