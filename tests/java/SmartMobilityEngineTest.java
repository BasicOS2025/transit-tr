package org.transittr;
import java.util.*;
public final class SmartMobilityEngineTest {
 public static void main(String[] args){
  long now=1000000L;
  JourneyData.Snapshot s=new JourneyData.Snapshot();s.sourceAgeSeconds=10;s.receivedAt=now;
  JourneyData.Vehicle v=new JourneyData.Vehicle();v.id="ego:123";v.line="413";v.arrivalStop="14045";v.etaIsStopArrival=true;v.etaSeconds=120;v.signalAgeSeconds=10;s.rows.add(v);
  if(LiveBoardingPolicy.earliest(s,"14045","413","413","",now,now)!=now+120000L)throw new AssertionError("live evidence");
  if(LiveBoardingPolicy.earliest(s,"14045","413","413","",now,now+150000L)!=-1)throw new AssertionError("unreachable");
  if(LiveBoardingPolicy.earliest(s,"14046","413","413","",now,now)!=-1)throw new AssertionError("stop mismatch");
  s.sourceAgeSeconds=181;if(LiveBoardingPolicy.earliest(s,"14045","413","413","",now,now)!=-1)throw new AssertionError("stale");
  s.sourceAgeSeconds=10;v.estimated=true;if(LiveBoardingPolicy.earliest(s,"14045","413","413","",now,now)!=-1)throw new AssertionError("synthetic");v.estimated=false;
  JourneyPlanner.Line l=new JourneyPlanner.Line("413","413",false,new int[0]);JourneyPlanner.Plan p=new JourneyPlanner.Plan();JourneyPlanner.Leg leg=new JourneyPlanner.Leg(l);leg.stops.add(new JourneyData.Station("a",39.9,32.8));p.legs.add(leg);p.liveBoardings=1;if(!LiveBoardingPolicy.verified(p))throw new AssertionError("verified boarding");p.estimatedBoardings=1;if(LiveBoardingPolicy.verified(p))throw new AssertionError("fallback must be rejected");
  ArrayList<JourneyData.Station> stops=new ArrayList<JourneyData.Station>();stops.add(new JourneyData.Station("a",39.9,32.8));stops.add(new JourneyData.Station("b",39.9,32.81));v.lat=39.9;v.lon=32.81;v.observedAt=now;s.rows.add(v);
  if(SourceStopProgress.match(stops,0,1,"ego:123",s,now).confirmed)throw new AssertionError("GPS cannot confirm stop passage");
  SpecialDayTraffic.Context day=SpecialDayTraffic.evaluate(1796245200000L,false,false);
  if(day.evidence)throw new AssertionError("calendar cannot prove congestion");
  if(SpecialDayTraffic.preferAlternative(1800,1200,false,180000))throw new AssertionError("unverified reroute");
  System.out.println("SmartMobilityEngineTest: conservative controls PASS");
 }
}
