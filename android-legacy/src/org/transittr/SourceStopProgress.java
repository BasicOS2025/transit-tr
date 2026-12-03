package org.transittr;
import java.util.*;

/**
 * Advances only from a fresh, identity-matched source position at an ordered stop.
 * Coordinate-only proximity is never labelled a confirmed stop passage.
 * Call on a foreground, already-authorized user-triggered snapshot.
 */
public final class SourceStopProgress {
 private SourceStopProgress(){}
 public static final class Match {public final int index;public final boolean confirmed;
  Match(int i,boolean c){index=i;confirmed=c;}}
 public static Match match(List<JourneyData.Station> stops,int current,int destination,String vehicleId,JourneyData.Snapshot snap,long now){
  if(stops==null||snap==null||vehicleId==null||!vehicleId.equals(JourneyWarnings.stableVehicleId(newIdentity(vehicleId)))||current<0||destination<0||current>=stops.size()||destination>=stops.size())return new Match(current,false);
  int step=destination>current?1:-1;
  for(JourneyData.Vehicle v:snap.mapVehicles()){
   if(!vehicleId.equals(JourneyWarnings.stableVehicleId(v))||v.estimated||v.observedAt<=0||v.observedAt>now+5000||now-v.observedAt>180000)continue;
   // Explicit source stop identifiers indicate nearest stop, not an actual crossing.
   // Never automatically mark a stop passed from closestStop alone.
   if(!v.hasPosition())continue;
   int found=current;
   for(int i=current+step;i>=0&&i<stops.size()&&(step>0?i<=destination:i>=destination);i+=step){
    JourneyData.Station s=stops.get(i);
    if(!JourneyPlanner.valid(s)||JourneyPlanner.distance(s,new JourneyData.Station("",v.lat,v.lon))>40)continue;
    found=i;break;
   }
   if(found!=current)return new Match(found,false); // GPS proximity is approximate only
  }
  return new Match(current,false);
 }
 private static JourneyData.Vehicle newIdentity(String id){JourneyData.Vehicle v=new JourneyData.Vehicle();v.id=id;return v;}
}
