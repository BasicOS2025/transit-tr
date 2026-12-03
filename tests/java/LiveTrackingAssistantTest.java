package org.transittr;
import java.util.*;
/** Foreground assistant: no phantom arrivals, stale countdowns or invented vehicle motion. */
public final class LiveTrackingAssistantTest {
 private static void ok(boolean pass,String message){if(!pass)throw new AssertionError(message);}
 private static JourneyData.Vehicle vehicle(String id,String line,String stop,long secs){
  JourneyData.Vehicle v=new JourneyData.Vehicle();v.id=id;v.line=line;v.arrivalStop=stop;v.etaSeconds=secs;v.etaIsStopArrival=true;v.signalAgeSeconds=15;return v;
 }
 public static void main(String[] args){
  final long now=1000000L;
  JourneyData.Snapshot snap=new JourneyData.Snapshot();snap.receivedAt=now;snap.sourceAgeSeconds=10;
  JourneyData.Vehicle a=vehicle("ego:123","413","10001",180);
  JourneyData.Vehicle b=vehicle("ego:124","413","10001",420);
  JourneyData.Vehicle c=vehicle("ego:125","442","10001",90);
  snap.rows.add(a);snap.rows.add(b);snap.rows.add(c);
  ok(LiveTrackingAssistant.remaining(snap,a,"10001",now)==180,"source ETA");
  ok(LiveTrackingAssistant.remaining(snap,a,"10001",now+30000)==150,"countdown from received time");
  ok(LiveTrackingAssistant.remaining(snap,a,"99999",now)==-1,"stop mismatch");
  ok(LiveTrackingAssistant.remaining(snap,a,"10001",now+181000)==-1,"expired snapshot");
  ok(LiveTrackingAssistant.upcoming(snap,"10001",now+181000,4).isEmpty(),"no stale recommendations");
  ok(LiveTrackingAssistant.upcoming(snap,"10001",now,10).size()==3,"live arrivals only");
  ArrayList<LiveTrackingAssistant.Arrival> arrivals=LiveTrackingAssistant.upcoming(snap,"10001",now,10);
  ok(arrivals.get(0).line.equals("442")&&arrivals.get(0).seconds==90,"earliest across lines");
  ok(LiveTrackingAssistant.nextInLine(arrivals,"413","ego:123")==420,"second distinct bus");
  b.signalAgeSeconds=190;ok(LiveTrackingAssistant.remaining(snap,b,"10001",now)==-1,"stale bus");
  b.signalAgeSeconds=15;b.estimated=true;ok(LiveTrackingAssistant.remaining(snap,b,"10001",now)==-1,"synthetic ETA not live");
  b.estimated=false;a.etaIsStopArrival=false;ok(LiveTrackingAssistant.remaining(snap,a,"10001",now)==-1,"not stop-specific");
  a.etaIsStopArrival=true;snap.sourceAgeSeconds=190;ok(LiveTrackingAssistant.remaining(snap,a,"10001",now)==-1,"source too old");
  snap.sourceAgeSeconds=10;
  LiveTrackingAssistant.History history=new LiveTrackingAssistant.History();
  a.observedAt=now-1000;a.lat=39.9255;a.lon=32.85;
  history.observe(snap,now);
  ok(history.recent(a,now).contains("yetersiz"),"one fix is not history");
  snap.receivedAt=now+40000;a.observedAt=now+39000;a.lon=32.851;
  history.observe(snap,now+40000);
  ok(history.recent(a,now+40000).contains("konum değişimi"),"source movement observed");
  history.clear();ok(history.size()==0,"no persistent history");
  System.out.println("LiveTrackingAssistantTest: PASS");
 }
}
