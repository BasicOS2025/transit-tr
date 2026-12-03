package org.transittr;
public final class TransitIntelligenceTest {
 private static void check(boolean x,String n){if(!x)throw new AssertionError(n);}
 public static void main(String[] args){
  check(TransitIntelligence.catchState(180,390,1.2,60)==TransitIntelligence.COMFORTABLE,"safe catch");
  check(TransitIntelligence.catchState(180,270,1.2,60)==TransitIntelligence.TIGHT,"borderline");
  check(TransitIntelligence.catchState(180,170,1.2,60)==TransitIntelligence.UNREACHABLE,"unreachable");
  check(TransitIntelligence.catchState(180,-1,1.2,60)==TransitIntelligence.UNKNOWN,"unknown live feed");
  check(TransitIntelligence.catchState(180,10,0,60)==TransitIntelligence.UNKNOWN,"invalid pace");
  check(TransitIntelligence.pace(5,4)==1.2,"reject too fast");
  check(TransitIntelligence.pace(1.4,1)==1.2,"need enough samples");
  check(TransitIntelligence.pace(1.4,3)==1.4,"learned pace");
  check(TransitIntelligence.observePace(1.2,8,60,45,4)>1.2,"learn");
  check(TransitIntelligence.observePace(1.2,8,180,15,2)==1.2,"reject running");
  check(TransitIntelligence.observePace(1.2,8,60,45,30)==1.2,"reject inaccurate fix");
  check(!TransitIntelligence.faster(2100,1900,false),"needs confirmed comparison");
  check(TransitIntelligence.faster(2100,1760,true),"faster with confirmation");
  check(!TransitIntelligence.faster(2100,2000,true),"small difference no switch");
  JourneyData.Vehicle v=new JourneyData.Vehicle();v.id="ego:42";v.lat=39.9;v.lon=32.85;v.observedAt=10000;
  check(TransitIntelligence.staleSignal(v,210000),"old location");
  check(TransitIntelligence.signal(v,210000).contains("iptal kanıtı değil"),"not phantom cancellation");
  check(TransitIntelligence.transferRisk(10000,11000).contains("risk"),"last connection risk");
  JourneyData.Station a=new JourneyData.Station("",39.92,32.85),b=new JourneyData.Station("",39.93,32.85);
  check(Math.abs(TransitIntelligence.bearing(a,b))<1,"north bearing");
  check(TransitIntelligence.cardinal(89.9).equals("Doğu"),"east");
  check(TransitIntelligence.scenarioCarbonKg(10000)>0.89,"carbon scenario");
  check(TransitIntelligence.weatherDifference(900,300,true).contains("10 dk"),"reduced outdoor exposure");
  System.out.println("TransitIntelligenceTest passed");
 }
}
