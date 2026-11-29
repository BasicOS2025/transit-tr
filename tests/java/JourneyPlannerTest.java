package org.transittr;
public class JourneyPlannerTest {
 public static void main(String[] args){
  JourneyPlanner.Network n=new JourneyPlanner.Network();
  for(int i=0;i<6;i++)n.stop(i+1,"Station "+i,""+i,39.90,32.80+i*.025);
  for(int i=0;i<5;i++)n.line("L"+i,"Line "+i,false,new int[]{i+1,i+2});
  n.line("cycle","Cycle",false,new int[]{3,2,3});
  java.util.ArrayList<JourneyPlanner.Plan> plans=JourneyPlanner.find(n,n.stops.get(1),n.stops.get(6));
  if(plans.isEmpty()||plans.get(0).transfers!=4||plans.get(0).legs.size()!=5)throw new AssertionError("Expected 5 lines and 4 transfers");
  if(!JourneyPlanner.find(n,n.stops.get(6),n.stops.get(1)).isEmpty())throw new AssertionError("Invented reverse service");
  JourneyPlanner.Plan p=plans.get(0);
  if(p.waitSeconds!=1500||p.rideMeters<=0||Math.abs(p.seconds-p.walkSeconds-p.rideSeconds-p.waitSeconds-p.transferSeconds)>0.01)throw new AssertionError("Time/distance breakdown");
  System.out.println("JourneyPlanner: four transfers and directed routing OK");
 }
}
