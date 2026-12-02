package org.transittr;
import java.util.*;
/** Selects stop coordinates from a previously loaded city catalogue, not geocoded guesses. */
public final class NearbyStopAdvisor {
 private NearbyStopAdvisor(){}
 public static ArrayList<JourneyData.Station> find(Collection<JourneyData.Station> candidates,JourneyData.Station origin,double radius,int limit){
  ArrayList<JourneyData.Station> out=new ArrayList<JourneyData.Station>();if(!JourneyPlanner.valid(origin)||candidates==null||radius<=0||radius>2000||limit<1||limit>20)return out;
  HashSet<String> seen=new HashSet<String>();
  for(JourneyData.Station s:candidates){if(!JourneyPlanner.valid(s))continue;double d=JourneyPlanner.distance(origin,s);if(d<30||d>radius)continue;String key=s.code.length()>0?s.code:(Math.round(s.lat*100000)+":"+Math.round(s.lon*100000));if(seen.add(key))out.add(s);}
  final JourneyData.Station base=origin;
  Collections.sort(out,new Comparator<JourneyData.Station>(){public int compare(JourneyData.Station a,JourneyData.Station b){return Double.compare(JourneyPlanner.distance(base,a),JourneyPlanner.distance(base,b));}});
  if(out.size()>limit)return new ArrayList<JourneyData.Station>(out.subList(0,limit));return out;
 }
}
