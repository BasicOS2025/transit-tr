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
  BusMotion probes=new BusMotion();JourneyData.Snapshot fleet=new JourneyData.Snapshot();for(int i=0;i<2;i++){JourneyData.Vehicle bus=new JourneyData.Vehicle();bus.id="probe:"+i;bus.line="A";bus.lat=39.9;bus.lon=32.801;bus.observedAt=now-60000;fleet.rows.add(bus);}probes.observe(0,fleet,now);for(JourneyData.Vehicle bus:fleet.rows){bus.lon=32.802;bus.observedAt=now;bus.sourceSpeedKmh=5;}probes.observe(0,fleet,now);java.util.ArrayList<BusMotion.Sample> observations=probes.samples(0,now);if(observations.size()!=2||!observations.get(0).reported||observations.get(0).kmh!=5)throw new AssertionError("source speed preference");JourneyData.Station a=new JourneyData.Station("A",39.9,32.800),b=new JourneyData.Station("B",39.9,32.803);JourneyPlanner.Line line=new JourneyPlanner.Line("A","A",false,new int[]{1,2});BusMotion.Costs costs=new BusMotion.Costs(observations,JourneyPlanner.DEFAULT_COSTS);if(costs.ride(line,a,b)<=JourneyPlanner.DEFAULT_COSTS.ride(line,a,b)||costs.ride(line,b,a)!=JourneyPlanner.DEFAULT_COSTS.ride(line,b,a))throw new AssertionError("probe direction and delay");
  MapAnimation.Motion visual=new MapAnimation.Motion();JourneyData.Vehicle moving=new JourneyData.Vehicle();moving.id="v";moving.line="A";moving.lat=39.9;moving.lon=32.8;moving.observedAt=now-30000;visual.snap(moving,0);moving.lon=32.802;moving.observedAt=now;visual.update(moving,1000,now);if(!visual.moving(1000)||visual.lon(1000)<32.7999||visual.lon(2000)<=32.8||Math.abs(visual.lon(5000)-32.802)>0.000001||Math.abs(visual.heading-90)>1)throw new AssertionError("bounded visual interpolation");moving.lon=32.9;moving.observedAt=now-1000;visual.update(moving,6000,now);if(Math.abs(visual.lon(6000)-32.802)>0.000001)throw new AssertionError("out of order source sample");if(Math.abs(MapAnimation.scale(13.5,13)-Math.sqrt(2))>0.000001)throw new AssertionError("fractional zoom");
  System.out.println("JourneyPlanner: four transfers and directed routing OK");
 }
}
