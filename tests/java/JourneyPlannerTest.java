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
  JourneyPlanner.Network options=new JourneyPlanner.Network();options.stop(1,"A","1",39.9,32.8);options.stop(2,"B","2",39.9,32.83);options.line("bus","Bus",false,new int[]{1,2});options.line("rail","Rail",true,new int[]{1,2});
  JourneyPlanner.Costs traffic=new JourneyPlanner.Costs(){public double wait(JourneyPlanner.Line l,JourneyData.Station s,double at){return l.rail?600:0;}public double ride(JourneyPlanner.Line l,JourneyData.Station a,JourneyData.Station b){return l.rail?60:1200;}};
  if(!JourneyPlanner.find(options,options.stops.get(1),options.stops.get(2),traffic).get(0).legs.get(0).rail)throw new AssertionError("Traffic weighting");
  BusMotion motion=new BusMotion();long now=1000000L;JourneyData.Snapshot snap=new JourneyData.Snapshot();JourneyData.Vehicle v=new JourneyData.Vehicle();v.id="test:1";v.line="A";v.lat=39.9;v.lon=32.8;v.observedAt=now-30000;snap.rows.add(v);motion.observe(0,snap,now);if(!motion.samples(0,now).isEmpty())throw new AssertionError("single fix");v.lon=32.802;v.observedAt=now;motion.observe(0,snap,now);if(motion.samples(0,now).size()!=1||motion.samples(1,now).size()!=0)throw new AssertionError("bus motion isolation");if(!motion.samples(0,now+180001).isEmpty())throw new AssertionError("stale bus motion");
  System.out.println("JourneyPlanner: four transfers and directed routing OK");
 }
}
