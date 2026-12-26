package org.transittr;
import java.util.*;
/** Local, transient probe measurements. Not road congestion or traffic sensor data. */
public final class BusMotion {
 private static final long MAX_AGE=180000L;
 private static final int MAX=256;
 public static final BusMotion RECENT=new BusMotion();
 private int city=-1;
 private static final class Fix {final JourneyData.Station position;final long at;final String line,variant;final double reportedKmh;Fix(JourneyData.Vehicle v){position=new JourneyData.Station("",v.lat,v.lon);at=v.observedAt;line=v.line;variant=v.routeCode;reportedKmh=v.sourceSpeedKmh;}}
 public static final class Sample {public final JourneyData.Station a,b;public final double kmh;public final long at;public final String line;public final boolean reported;Sample(Fix a,Fix b,double speed){this.a=a.position;this.b=b.position;line=b.line;reported=b.reportedKmh>=0&&b.reportedKmh<=140;kmh=reported?b.reportedKmh:speed;at=b.at;}}
 private final LinkedHashMap<String,Fix> fixes=new LinkedHashMap<String,Fix>();
 private final LinkedHashMap<String,Sample> speeds=new LinkedHashMap<String,Sample>();
 public synchronized void clear(){fixes.clear();speeds.clear();city=-1;}
 public synchronized void observe(int chosen,JourneyData.Snapshot snapshot,long now){
  if(chosen!=city){clear();city=chosen;}
  expire(now);
  if(snapshot==null)return;
  for(JourneyData.Vehicle v:snapshot.mapVehicles()){
   if(v==null||v.estimated||!v.hasPosition()||v.id==null||v.id.length()==0||v.id.endsWith(":")||v.line==null||v.line.length()==0||v.observedAt<=0||v.observedAt>now||now-v.observedAt>MAX_AGE)continue;
   String identity=v.plate.length()>0?"plate:"+VehicleTelemetry.canonicalPlate(v.plate):v.id;Fix next=new Fix(v),old=fixes.get(identity);
   if(old!=null&&next.at<=old.at)continue;
   if(old!=null&&next.line.equals(old.line)&&next.variant.equals(old.variant)){
    double seconds=(next.at-old.at)/1000.0,meters=JourneyPlanner.distance(old.position,next.position),speed=meters/seconds*3.6;
    // Skip stationary/idling buses and points close to known stops, never interpret lack of movement as congestion.
    if(seconds>=10&&seconds<=120&&meters>=60&&meters<=2500&&speed>=5&&speed<=100&&!nearStop(old.position,snapshot.busStops)&&!nearStop(next.position,snapshot.busStops)){
     speeds.remove(identity);speeds.put(identity,new Sample(old,next,speed));
    }else speeds.remove(identity);
   }else speeds.remove(identity);
   fixes.remove(identity);fixes.put(identity,next);while(fixes.size()>MAX){String key=fixes.keySet().iterator().next();fixes.remove(key);speeds.remove(key);}
  }
 }
 private static boolean nearStop(JourneyData.Station point,ArrayList<JourneyData.Station> stops){for(JourneyData.Station s:stops)if(JourneyPlanner.valid(s)&&JourneyPlanner.distance(point,s)<=50)return true;return false;}
 private void expire(long now){Iterator<Map.Entry<String,Fix>> i=fixes.entrySet().iterator();while(i.hasNext()){Map.Entry<String,Fix> e=i.next();if(now-e.getValue().at>MAX_AGE||now<e.getValue().at){speeds.remove(e.getKey());i.remove();}}}
 public synchronized ArrayList<Sample> samples(int chosen,long now){expire(now);return chosen==city?new ArrayList<Sample>(speeds.values()):new ArrayList<Sample>();}
 /** A snapshot of distinct fresh probe vehicles, scoped to city, matched to the directed stop segment.
     Only modest adjustments; external verified segment costs take precedence. */
 public static final class Costs implements JourneyPlanner.Costs {
  private final ArrayList<Sample> samples;private final JourneyPlanner.Costs base;
  public Costs(ArrayList<Sample> s,JourneyPlanner.Costs base){samples=s;this.base=base;}
  public boolean hasSamples(){return !samples.isEmpty();}
  public double wait(JourneyPlanner.Line l,JourneyData.Station s,double at){return base.wait(l,s,at);}
  private static String code(String s){return s.split("_")[0].trim().toUpperCase(Locale.US);}
  private static double[] xy(JourneyData.Station p,JourneyData.Station origin){return new double[]{(p.lon-origin.lon)*Math.cos(origin.lat*Math.PI/180)*111195,(p.lat-origin.lat)*111195};}
  private static boolean matches(Sample s,JourneyPlanner.Line line,JourneyData.Station a,JourneyData.Station b){
   if(!code(s.line).equals(code(line.code)))return false;
   double[] e=xy(b,a),p=xy(s.a,a),q=xy(s.b,a);double len=Math.sqrt(e[0]*e[0]+e[1]*e[1]);if(len<60||len>3000)return false;
   double ux=e[0]/len,uy=e[1]/len,alongA=p[0]*ux+p[1]*uy,alongB=q[0]*ux+q[1]*uy;
   if(alongB-alongA<40||alongA< -80||alongB>len+80)return false;
   return Math.abs(p[0]*uy-p[1]*ux)<=80&&Math.abs(q[0]*uy-q[1]*ux)<=80&&Math.min(alongB,len)-Math.max(alongA,0)>=40;
  }
  public double ride(JourneyPlanner.Line line,JourneyData.Station a,JourneyData.Station b){
   double fallback=base.ride(line,a,b);if(line.rail||!JourneyPlanner.valid(a)||!JourneyPlanner.valid(b))return fallback;
   // A non-default external source already weights this segment.
   double normal=JourneyPlanner.DEFAULT_COSTS.ride(line,a,b);if(Math.abs(fallback-normal)>0.01)return fallback;
   ArrayList<Double> speeds=new ArrayList<Double>();for(Sample sample:samples)if(matches(sample,line,a,b))speeds.add(Double.valueOf(Math.max(3,Math.min(100,sample.kmh))));
   if(speeds.size()<2)return fallback;Collections.sort(speeds);int n=speeds.size();double median=n%2==1?speeds.get(n/2).doubleValue():(speeds.get(n/2-1).doubleValue()+speeds.get(n/2).doubleValue())/2;
   double measured=JourneyPlanner.distance(a,b)/(median/3.6)+20;
   return Math.max(normal*.7,Math.min(normal*3,(normal+measured)/2));
  }
 }
}
