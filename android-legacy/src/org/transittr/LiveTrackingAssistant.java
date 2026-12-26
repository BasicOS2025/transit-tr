package org.transittr;
import java.util.*;
/**
 * Pure, foreground-only insights over one already-fetched provider response.
 * No new network calls, no fleet-wide searches, no manufactured live arrivals.
 */
public final class LiveTrackingAssistant {
 private LiveTrackingAssistant(){}
 public static final long FRESH_MS=180000L;
 private static boolean snapshotFresh(JourneyData.Snapshot s,long now){
  return s!=null&&s.receivedAt>0&&now>=s.receivedAt&&now-s.receivedAt<=FRESH_MS
   &&s.sourceAgeSeconds<=180;
 }
 public static long remaining(JourneyData.Snapshot s,JourneyData.Vehicle v,String stop,long now){
  if(!snapshotFresh(s,now)||v==null||v.estimated||v.passed||stop==null||!stop.equals(v.arrivalStop)
     ||!v.etaIsStopArrival||v.etaSeconds<0||v.etaSeconds>=86400)return -1;
  int signal=v.signalAgeSeconds>=0?v.signalAgeSeconds:JourneyWarnings.age(v,now);
  if(signal<0||signal>180)return -1;
  long elapsed=(now-s.receivedAt+999)/1000;
  if(elapsed>180)return -1;
  return Math.max(0,v.etaSeconds-elapsed);
 }
 public static boolean hasLivePosition(JourneyData.Vehicle v,long now){
  return v!=null&&!v.estimated&&v.hasPosition()&&v.observedAt>0
    &&v.observedAt<=now+5000&&now-v.observedAt<=FRESH_MS;
 }
 public static String status(JourneyData.Snapshot s,JourneyData.Vehicle v,String stop,long now){
  if(v==null)return "Bilgi yok";
  if(s!=null&&!snapshotFresh(s,now))return "Bilgi güncel değil";
  long eta=remaining(s,v,stop,now);
  if(eta>=0)return "Canlı varış tahmini · "+((eta+59)/60)+" dk";
  if(hasLivePosition(v,now))return "Araç konumu güncel · varış süresi bilinmiyor";
  if(v.etaSeconds>=0&&v.etaIsStopArrival)return "Varış bilgisi doğrulanamadı";
  return "Güncel varış süresi yok";
 }
 public static final class Arrival {
  public final String line,id,name;public final long seconds;
  Arrival(String line,String id,String name,long secs){this.line=line;this.id=id;this.name=name;this.seconds=secs;}
 }
 public static ArrayList<Arrival> upcoming(JourneyData.Snapshot snap,String stop,long now,int cap){
  ArrayList<Arrival> result=new ArrayList<Arrival>();
  if(!snapshotFresh(snap,now))return result;
  HashSet<String> ids=new HashSet<String>();
  for(JourneyData.Vehicle v:snap.rows){
   if(result.size()>=160)break;
   long seconds=remaining(snap,v,stop,now);
   if(seconds<0||v.line==null||v.line.length()==0||v.line.length()>24)continue;
   String id=JourneyWarnings.stableVehicleId(v);
   if(id.length()==0)id=VehicleTelemetry.canonicalPlate(v.plate);
   // Without an ID, do not collapse unrelated observations into the same bus.
   String key=v.line+"|"+(id.length()>0?id:"unknown@"+result.size());
   if(!ids.add(key))continue;
   result.add(new Arrival(v.line,id,v.name==null?"":v.name,seconds));
  }
  Collections.sort(result,new Comparator<Arrival>(){public int compare(Arrival a,Arrival b){return a.seconds<b.seconds?-1:a.seconds>b.seconds?1:a.line.compareTo(b.line);}});
  if(cap<1)return new ArrayList<Arrival>();
  if(result.size()>cap)return new ArrayList<Arrival>(result.subList(0,cap));
  return result;
 }
 public static long nextInLine(ArrayList<Arrival> entries,String line,String excludedId){
  if(line==null)return -1;
  for(Arrival a:entries)if(line.equalsIgnoreCase(a.line)&&(!a.id.equals(excludedId)||a.id.length()==0))return a.seconds;
  return -1;
 }
 public static String overview(JourneyData.Snapshot snap,String stop,long now){
  if(snap==null)return "Takibi başlatınca araçlar burada görünecek.";
  if(!snapshotFresh(snap,now))return "Son bilgi güncel değil. Yeniden sorgulanana kadar varış sürelerine güvenme.";
  ArrayList<Arrival> arrivals=upcoming(snap,stop,now,8);
  if(arrivals.isEmpty())return "Doğrulanmış canlı varış yok. Bu, seferlerin durduğu anlamına gelmez.";
  HashSet<String> lines=new HashSet<String>();for(Arrival a:arrivals)lines.add(a.line);
  StringBuilder out=new StringBuilder(arrivals.size()+" doğrulanmış varış · "+lines.size()+" hat");
  for(int i=0;i<arrivals.size()&&i<5;i++){Arrival a=arrivals.get(i);out.append("\n").append(a.line).append(" · ").append((a.seconds+59)/60).append(" dk");}
  if(arrivals.size()>5)out.append("\nDiğer araçlar da listede.");
  return out.toString();
 }
 /** A short-lived memory of source-timestamped vehicle fixes. Nothing is persisted or uploaded. */
 public static final class History {
  private static final class Fix {final double lat,lon;final long at,seen;Fix(JourneyData.Vehicle v,long now){lat=v.lat;lon=v.lon;at=v.observedAt;seen=now;}}
  private final LinkedHashMap<String,ArrayList<Fix>> records=new LinkedHashMap<String,ArrayList<Fix>>();
  public synchronized void clear(){records.clear();}
  public synchronized void observe(JourneyData.Snapshot snap,long now){
   if(!snapshotFresh(snap,now))return;
   for(JourneyData.Vehicle v:snap.mapVehicles()){
    String id=JourneyWarnings.stableVehicleId(v);
    if(id.length()==0||!hasLivePosition(v,now))continue;
    ArrayList<Fix> list=records.get(id);if(list==null){list=new ArrayList<Fix>();records.put(id,list);}
    if(list.isEmpty()||v.observedAt>list.get(list.size()-1).at){
     list.add(new Fix(v,now));if(list.size()>10)list.remove(0);
    }
   }
   Iterator<Map.Entry<String,ArrayList<Fix>>> it=records.entrySet().iterator();
   while(it.hasNext()){ArrayList<Fix> list=it.next().getValue();if(list.isEmpty()||now-list.get(list.size()-1).seen>300000)it.remove();}
   while(records.size()>48)records.remove(records.keySet().iterator().next());
  }
  public synchronized String recent(JourneyData.Vehicle v,long now){
   String id=JourneyWarnings.stableVehicleId(v);ArrayList<Fix> list=records.get(id);
   if(list==null||list.size()<2||now-list.get(list.size()-1).seen>180000)return "Son hareket geçmişi yetersiz";
   Fix last=list.get(list.size()-1),first=list.get(0);long seconds=(last.at-first.at)/1000L;
   if(seconds<15||seconds>300)return "Hareket ölçümleri eşleşmedi";
   double meters=JourneyPlanner.distance(new JourneyData.Station("",first.lat,first.lon),new JourneyData.Station("",last.lat,last.lon));
   if(meters<20)return "Son "+(seconds/60+1)+" dk: belirgin konum değişimi yok (trafik veya duraklama teyitsiz)";
   double kmh=meters/seconds*3.6;
   if(kmh>120)return "Konum sıçraması · hareket doğrulanamadı";
   return "Son "+(seconds/60+1)+" dk: yaklaşık "+Math.round(meters)+" m konum değişimi · ölçülen iki nokta arası";
  }
  public synchronized int size(){return records.size();}
 }
}
