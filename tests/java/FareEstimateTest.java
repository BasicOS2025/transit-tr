package org.transittr;
public final class FareEstimateTest{
 private static JourneyPlanner.Plan plan(String a,boolean railA,String b,boolean railB,double ride){
  JourneyPlanner.Plan p=new JourneyPlanner.Plan();JourneyData.Station start=new JourneyData.Station("start",39.9,32.8), interchange=new JourneyData.Station("transfer",39.91,32.8),end=new JourneyData.Station("end",39.92,32.8);
  JourneyPlanner.Leg x=new JourneyPlanner.Leg(new JourneyPlanner.Line(a,"",railA,new int[]{1,2}));x.stops.add(start);x.stops.add(interchange);x.rideSeconds=ride;p.legs.add(x);
  JourneyPlanner.Leg y=new JourneyPlanner.Leg(new JourneyPlanner.Line(b,"",railB,new int[]{2,3}));y.stops.add(interchange);y.stops.add(end);y.waitSeconds=120;p.legs.add(y);return p;
 }
 private static void eq(long expected,long actual){if(expected!=actual)throw new AssertionError(expected+" != "+actual);}
 public static void main(String[] args){
  eq(7500,FareEstimate.cents(2500,3));eq(-1,FareEstimate.cents(-1,1));eq(-1,FareEstimate.cents(2500,0));eq(-1,FareEstimate.cents(999999,1));
  if(!FareEstimate.format(1234).equals("12.34 TL"))throw new AssertionError("display");
  eq(4000,FareEstimate.total(FareEstimate.charges(0,plan("M2",true,"590_G",false,600),4000,2000,75,2)));
  eq(2000,FareEstimate.total(FareEstimate.charges(0,plan("590",false,"M2",true,600),2000,1200,75,2)));
  eq(6000,FareEstimate.total(FareEstimate.charges(0,plan("M2",true,"481",false,600),4000,2000,75,2)));
  eq(6000,FareEstimate.total(FareEstimate.charges(0,plan("590",false,"B1",true,600),4000,2000,75,2)));
  eq(8000,FareEstimate.total(FareEstimate.charges(0,plan("M2",true,"590",false,4800),4000,2000,75,2)));
  eq(6000,FareEstimate.total(FareEstimate.charges(1,plan("M2",true,"590",false,600),4000,2000,75,2)));
  eq(-1,FareEstimate.total(FareEstimate.charges(1,plan("M2",true,"590",false,600),4000,-1,75,2)));
  if(FareEstimate.free(0,2,"M2",true,"590",false))throw new AssertionError("second transfer not free");
  System.out.println("Fare scenarios and ring-transfer checks passed");
 }
}
