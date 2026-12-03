package org.transittr;
import java.util.*;

/** Strict live-only boarding evidence for immediate navigation; no scheduled or synthetic fallback. */
public final class LiveBoardingPolicy {
 private LiveBoardingPolicy(){}
 public static final long MAX_AGE_MS=180000L;
 public static final int MAX_STOPS_PER_SEARCH=24;
 /** This is positive evidence of a vehicle, not proof that missing vehicles are out of service. */
 public static long earliest(JourneyData.Snapshot snap,String stop,String line,String route,String direction,long now,long ready){
  if(snap==null||stop==null||line==null||route==null||direction==null||snap.sourceAgeSeconds>180||snap.receivedAt>now+5000||now-snap.receivedAt>MAX_AGE_MS)return -1;
  long best=-1;
  for(JourneyData.Vehicle v:snap.rows){
   if(!JourneyWarnings.freshArrival(snap,v,stop,line,route,direction,now))continue;
   long at=now+v.etaSeconds*1000L;
   if(at<ready)continue;
   if(best<0||at<best)best=at;
  }
  return best;
 }
 public static boolean verified(JourneyPlanner.Plan plan){
  if(plan==null||plan.legs.isEmpty())return false;
  int buses=0;
  for(JourneyPlanner.Leg leg:plan.legs){
   if(leg.stops.isEmpty())return false;
   if(!leg.rail)buses++;
  }
  return plan.liveBoardings==buses&&plan.scheduledBoardings==0&&plan.estimatedBoardings==0;
 }
}
