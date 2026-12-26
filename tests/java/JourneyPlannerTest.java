package org.transittr;
public class JourneyPlannerTest {
 public static void main(String[] args){
  if(!JourneyData.canonicalPlate("06 HO 9999").equals("06HO9999")||!JourneyData.canonicalPlate("06ho9999").equals("06HO9999"))throw new AssertionError("Canonical vehicle plate identity");
  JourneyPlanner.Network n=new JourneyPlanner.Network();
  for(int i=0;i<6;i++)n.stop(i+1,"Station "+i,""+i,39.90,32.80+i*.025);
  for(int i=0;i<5;i++)n.line("L"+i,"Line "+i,false,new int[]{i+1,i+2});
  n.line("cycle","Cycle",false,new int[]{3,2,3});
  java.util.ArrayList<JourneyPlanner.Plan> plans=JourneyPlanner.find(n,n.stops.get(1),n.stops.get(6));
  if(plans.isEmpty()||plans.get(0).transfers!=4||plans.get(0).legs.size()!=5)throw new AssertionError("Expected 5 lines and 4 transfers");
  if(!JourneyPlanner.find(n,n.stops.get(6),n.stops.get(1)).isEmpty())throw new AssertionError("Invented reverse service");
  JourneyPlanner.Plan p=plans.get(0);
  if(Math.abs(p.transferSeconds-240)>0.01)throw new AssertionError("Same-stop transfers include four readiness buffers");
  if(p.waitSeconds!=1500||p.rideMeters<=0||Math.abs(p.seconds-p.walkSeconds-p.rideSeconds-p.waitSeconds-p.transferSeconds)>0.01)throw new AssertionError("Time/distance breakdown");
  JourneyPlanner.Network options=new JourneyPlanner.Network();options.stop(1,"A","1",39.9,32.8);options.stop(2,"B","2",39.9,32.83);options.line("bus","Bus",false,new int[]{1,2});options.line("rail","Rail",true,new int[]{1,2});
  JourneyPlanner.Costs traffic=new JourneyPlanner.Costs(){public double wait(JourneyPlanner.Line l,JourneyData.Station s,double at){return l.rail?600:0;}public double ride(JourneyPlanner.Line l,JourneyData.Station a,JourneyData.Station b){return l.rail?60:1200;}};
  if(!JourneyPlanner.find(options,options.stops.get(1),options.stops.get(2),traffic).get(0).legs.get(0).rail)throw new AssertionError("Traffic weighting");
  JourneyPlanner.Network alternatives=new JourneyPlanner.Network();
  alternatives.stop(1,"Near","n",39.9,32.8);alternatives.stop(2,"Far","f",39.9,32.807);alternatives.stop(3,"End","e",39.9,32.84);
  alternatives.line("near","Near",false,new int[]{1,3});alternatives.line("far","Far",false,new int[]{2,3});
  JourneyPlanner.Costs alternativeCosts=new JourneyPlanner.Costs(){public double wait(JourneyPlanner.Line l,JourneyData.Station s,double at){return l.code.equals("near")?1800:0;}public double ride(JourneyPlanner.Line l,JourneyData.Station a,JourneyData.Station b){return 300;}};
  java.util.ArrayList<JourneyPlanner.Plan> diverse=JourneyPlanner.findAlternatives(alternatives,alternatives.stops.get(1),alternatives.stops.get(3),alternativeCosts,1000,300,1.2,60);
  if(diverse.size()!=2||!diverse.get(0).legs.get(0).code.equals("far")||!diverse.get(1).legs.get(0).code.equals("near"))throw new AssertionError("Independent walking alternatives and deduplication");
  // Prefer a single vehicle unless a transfer saves at least twenty minutes.
  JourneyPlanner.Network fewerChanges=new JourneyPlanner.Network();
  fewerChanges.stop(1,"Start","s",39.9,32.8);
  fewerChanges.stop(2,"Transfer","t",39.9,32.82);
  fewerChanges.stop(3,"Finish","f",39.9,32.84);
  fewerChanges.line("direct","Direct",false,new int[]{1,3});
  fewerChanges.line("hop1","First bus",false,new int[]{1,2});
  fewerChanges.line("hop2","Second bus",false,new int[]{2,3});
  final double[] directSeconds={1400};
  JourneyPlanner.Costs zeroWait=new JourneyPlanner.Costs(){
   public double wait(JourneyPlanner.Line l,JourneyData.Station p,double arrival){return 0;}
   public double ride(JourneyPlanner.Line l,JourneyData.Station p,JourneyData.Station q){return l.code.equals("direct")?directSeconds[0]:100;}
  };
  JourneyPlanner.Plan simple=JourneyPlanner.find(fewerChanges,fewerChanges.stops.get(1),fewerChanges.stops.get(3),zeroWait).get(0);
  if(simple.transfers!=0||Math.abs(simple.seconds-1400)>0.01)throw new AssertionError("A 19-minute saving must not force an extra transfer");
  directSeconds[0]=1500;
  JourneyPlanner.Plan fasterTransfer=JourneyPlanner.find(fewerChanges,fewerChanges.stops.get(1),fewerChanges.stops.get(3),zeroWait).get(0);
  if(fasterTransfer.transfers!=1||Math.abs(fasterTransfer.seconds-260)>0.01)throw new AssertionError("A transfer saving over twenty minutes is worthwhile; ETA stays real");
  BusMotion motion=new BusMotion();long now=1000000L;JourneyData.Snapshot snap=new JourneyData.Snapshot();JourneyData.Vehicle v=new JourneyData.Vehicle();v.id="test:1";v.line="A";v.lat=39.9;v.lon=32.8;v.observedAt=now-30000;snap.rows.add(v);motion.observe(0,snap,now);if(!motion.samples(0,now).isEmpty())throw new AssertionError("single fix");v.lon=32.802;v.observedAt=now;motion.observe(0,snap,now);if(motion.samples(0,now).size()!=1||motion.samples(1,now).size()!=0)throw new AssertionError("bus motion isolation");if(!motion.samples(0,now+180001).isEmpty())throw new AssertionError("stale bus motion");
  BusMotion probes=new BusMotion();JourneyData.Snapshot fleet=new JourneyData.Snapshot();for(int i=0;i<2;i++){JourneyData.Vehicle bus=new JourneyData.Vehicle();bus.id="probe:"+i;bus.line="A";bus.lat=39.9;bus.lon=32.801;bus.observedAt=now-60000;fleet.rows.add(bus);}probes.observe(0,fleet,now);for(JourneyData.Vehicle bus:fleet.rows){bus.lon=32.802;bus.observedAt=now;bus.sourceSpeedKmh=5;}probes.observe(0,fleet,now);java.util.ArrayList<BusMotion.Sample> observations=probes.samples(0,now);if(observations.size()!=2||!observations.get(0).reported||observations.get(0).kmh!=5)throw new AssertionError("source speed preference");JourneyData.Station a=new JourneyData.Station("A",39.9,32.800),b=new JourneyData.Station("B",39.9,32.803);JourneyPlanner.Line line=new JourneyPlanner.Line("A","A",false,new int[]{1,2});BusMotion.Costs costs=new BusMotion.Costs(observations,JourneyPlanner.DEFAULT_COSTS);if(costs.ride(line,a,b)<=JourneyPlanner.DEFAULT_COSTS.ride(line,a,b)||costs.ride(line,b,a)!=JourneyPlanner.DEFAULT_COSTS.ride(line,b,a))throw new AssertionError("probe direction and delay");
  MapAnimation.Motion visual=new MapAnimation.Motion();JourneyData.Vehicle moving=new JourneyData.Vehicle();moving.id="v";moving.line="A";moving.lat=39.9;moving.lon=32.8;moving.observedAt=now-30000;visual.snap(moving,0);moving.lon=32.802;moving.observedAt=now;visual.update(moving,1000,now);if(!visual.moving(1000)||visual.lon(1000)<32.7999||visual.lon(2000)<=32.8||Math.abs(visual.lon(5000)-32.802)>0.000001||Math.abs(visual.heading-90)>1)throw new AssertionError("bounded visual interpolation");moving.lon=32.9;moving.observedAt=now-1000;visual.update(moving,6000,now);if(Math.abs(visual.lon(6000)-32.802)>0.000001)throw new AssertionError("out of order source sample");if(Math.abs(MapAnimation.scale(13.5,13)-Math.sqrt(2))>0.000001)throw new AssertionError("fractional zoom");
  if(TrackingInterval.delay(true,60000,0,0,false)!=20000||TrackingInterval.delay(true,60000,5000,0,false)!=5000||TrackingInterval.delay(false,60000,0,0,false)!=60000||TrackingInterval.delay(true,60000,15000,0,false)!=15000||TrackingInterval.delay(true,60000,0,1,false)!=30000||TrackingInterval.delay(true,60000,0,2,false)!=60000||TrackingInterval.delay(true,60000,0,1,true)<120000)throw new AssertionError("Foreground refresh/backoff");
  if(!"v1.9.0".equals(UpdateVersion.releaseVersion("v1.9.0-Android"))||UpdateVersion.compare("v1.10.0","1.9.9")<=0||UpdateVersion.parse("1.9.0-beta")!=null||UpdateVersion.rank("transit-tr-v1.9.0-android12plus.apk","v1.9.0",23)!=0||UpdateVersion.rank("transit-tr-v1.9.0-android12plus.apk","1.9.0",31)!=3||UpdateVersion.rank("Transit-TR-v1.9.0-android6-plus.apk","1.9.0",23)!=2||UpdateVersion.rank("Transit-TR-v1.9.0-android-tv.apk","1.9.0",31)!=0||UpdateVersion.rank("transit-tr-v1.9.0-legacy.apk","1.9.1",8)!=0)throw new AssertionError("OTA selection");
  if(JourneyWarnings.possiblyMissed(100000,189999,300)||!JourneyWarnings.possiblyMissed(100000,190000,300)||JourneyWarnings.lastRisk(0,100000)||!JourneyWarnings.lastRisk(600000,400000))throw new AssertionError("Journey warnings");
  long midnight=ArrivalPlan.target(1796040000000L,1,0,0);
  if(ArrivalPlan.leaveAt(midnight,601)!=midnight-21*60000L||ArrivalPlan.leaveAt(midnight,Double.NaN)!=-1||ArrivalPlan.future(midnight,midnight))throw new AssertionError("arrival time estimate");
  JourneyData.Station distant=new JourneyData.Station("origin",39.9,32.792);
  if(JourneyPlanner.find(options,distant,options.stops.get(2),JourneyPlanner.DEFAULT_COSTS,500,150).size()!=0||JourneyPlanner.find(options,distant,options.stops.get(2)).isEmpty())throw new AssertionError("walking preference");
  StringBuilder csv=new StringBuilder("hour,mon,tue,wed,thu,fri,sat,sun\n");for(int hour=0;hour<24;hour++){csv.append(hour);for(int day=0;day<7;day++)csv.append(hour==8?",30":",15");csv.append("\n");}HistoricalTraffic history=HistoricalTraffic.parse(csv.toString());long at=ArrivalPlan.target(1796040000000L,1,8,0);if(history.minutesAt(at)!=30||history.factor(at)<=1||history.factor(at)>1.5||history.factor(at+3600000)!=1)throw new AssertionError("historical traffic hour");JourneyPlanner.Plan hp=JourneyPlanner.find(options,options.stops.get(1),options.stops.get(2),traffic).get(0);double before=hp.seconds;history.adjust(hp,at);if(!hp.historicalTraffic||hp.seconds!=before)throw new AssertionError("rail unaffected");boolean invalid=false;try{HistoricalTraffic.parse("0,1");}catch(IllegalArgumentException e){invalid=true;}if(!invalid)throw new AssertionError("incomplete profile");
  for(int count:new int[]{2,8,32,64}){
   JourneyPlanner.Network chain=new JourneyPlanner.Network();
   for(int i=0;i<count;i++){
    int id=2*i+1;double lon=30.0+i*.025;
    chain.stop(id,"Board "+i,"b"+i,39.9,lon);
    chain.stop(id+1,"Exit "+i,"e"+i,39.9,lon+.024);
    chain.line("Mix"+i,"Line "+i,i%2==1,new int[]{id,id+1});
   }
   JourneyData.Station origin=chain.stops.get(1),end=chain.stops.get(2*count);
   java.util.ArrayList<JourneyPlanner.Plan> mixed=JourneyPlanner.find(chain,origin,end);
   if(mixed.isEmpty())throw new AssertionError("No mixed route for "+count+" legs");
   JourneyPlanner.Plan plan=mixed.get(0);
   if(plan.legs.size()!=count||plan.transfers!=count-1)throw new AssertionError("Transfer chain truncated: "+plan.transfers);
   int index=0,visited=0;while(index>=0){
    if(!plan.legs.get(index).code.equals("Mix"+visited)||plan.legs.get(index).rail!=(visited%2==1))throw new AssertionError("Leg sequence");
    if(plan.remainingTransfers(index)!=count-1-visited)throw new AssertionError("Remaining transfers");
    visited++;index=plan.nextLeg(index);
   }
   if(visited!=count||plan.transferSeconds<0||plan.waitSeconds<=0||plan.walkMeters<=0)throw new AssertionError("Transfer completion");
   if(!JourneyPlanner.find(chain,end,origin).isEmpty())throw new AssertionError("Reverse route invented");
   System.out.println("PASS: "+count+" mixed legs, "+plan.transfers+" transfers, complete progression");
  }
  long busExit=1000000L,ready=JourneyPlanner.boardingReady(busExit,240,true);
  if(ready!=busExit+260000L)throw new AssertionError("Transfer walk and station allowance");
  if(JourneyPlanner.waitAfterReady(busExit+120000L,ready)!=-1)throw new AssertionError("Unreachable train must be excluded");
  if(JourneyPlanner.waitAfterReady(busExit+440000L,ready)!=180)throw new AssertionError("Metro wait starts after reaching station");
  if(JourneyPlanner.waitAfterReady(busExit+440000L,busExit+300000L)!=140)throw new AssertionError("Recalculate actual station arrival");
  System.out.println("PASS: bus exit, transfer walk, reachable metro departure and platform waiting");
  long sourceNow=1000000L;
  JourneyData.Snapshot arrivals=new JourneyData.Snapshot();arrivals.sourceAgeSeconds=20;
  JourneyData.Vehicle correct=new JourneyData.Vehicle();correct.id="ego:123";correct.line="413";correct.arrivalStop="14045";correct.etaIsStopArrival=true;correct.etaSeconds=900;correct.signalAgeSeconds=15;arrivals.rows.add(correct);
  JourneyData.Vehicle other=new JourneyData.Vehicle();other.id="ego:999";other.line="413";other.arrivalStop="14045";other.etaIsStopArrival=true;other.etaSeconds=60;other.signalAgeSeconds=15;arrivals.rows.add(other);
  if(JourneyWarnings.sameBusArrival(arrivals,"ego:123","14045","413","413","",sourceNow,sourceNow+180000)!=sourceNow+900000)throw new AssertionError("Same bus exit ETA, not earlier different bus");
  if(JourneyWarnings.sameBusArrival(arrivals,"ego:123","14045","413","413","",sourceNow,sourceNow+901000)!=-1)throw new AssertionError("Exit before boarding");
  if(JourneyWarnings.sameBusArrival(arrivals,"ego:123","12345","413","413","",sourceNow,sourceNow)!=-1)throw new AssertionError("Wrong exit stop");
  correct.signalAgeSeconds=181;if(JourneyWarnings.sameBusArrival(arrivals,"ego:123","14045","413","413","",sourceNow,sourceNow)!=-1)throw new AssertionError("Stale exit ETA");
  correct.signalAgeSeconds=15;arrivals.sourceAgeSeconds=181;if(JourneyWarnings.sameBusArrival(arrivals,"ego:123","14045","413","413","",sourceNow,sourceNow)!=-1)throw new AssertionError("Stale snapshot");
  other.id="asis:3:0";if(!JourneyWarnings.stableVehicleId(other).equals(""))throw new AssertionError("Unstable row identity");
  System.out.println("PASS: identical bus live exit ETA, reject earlier different bus, stale and wrong stop");
  JourneyPlanner.Plan full=new JourneyPlanner.Plan();
  JourneyData.Station interchange=new JourneyData.Station("Interchange",39.9,32.8),destination=new JourneyData.Station("Destination",39.9,32.83);
  JourneyPlanner.Leg busLeg=new JourneyPlanner.Leg(new JourneyPlanner.Line("B","Bus",false,new int[0]));
  busLeg.stops.add(interchange);full.legs.add(busLeg);
  JourneyPlanner.Leg metroLeg=new JourneyPlanner.Leg(new JourneyPlanner.Line("M","Metro",true,new int[0]));
  metroLeg.stops.add(interchange);metroLeg.stops.add(destination);metroLeg.waitSeconds=180;metroLeg.rideSeconds=600;full.legs.add(metroLeg);full.destination=destination;
  long leaveBus=2000000L;
  if(JourneyPlanner.destinationArrival(full,0,leaveBus,-1)!=leaveBus+840000L)throw new AssertionError("Whole trip ETA includes transfer allowance, wait and ride");
  if(JourneyPlanner.destinationArrival(full,0,leaveBus,leaveBus+120000L)!=leaveBus+720000L)throw new AssertionError("Use reachable next metro departure");
  if(JourneyPlanner.destinationArrival(full,0,leaveBus,leaveBus+10000L)!=leaveBus+840000L)throw new AssertionError("Ignore unreachable metro");
  if(JourneyPlanner.destinationArrival(full,1,leaveBus,-1)!=leaveBus)throw new AssertionError("Destination after last leg");
  System.out.println("PASS: door-to-door ETA, reachable transfer and missed train fallback");
  JourneyData.Station wa=new JourneyData.Station("Start",39.9,32.80),wb=new JourneyData.Station("Corner",39.9,32.803),wc=new JourneyData.Station("End",39.903,32.803);
  WalkGuide guide=new WalkGuide();guide.points.add(wa);guide.points.add(wb);guide.points.add(wc);guide.turns.add(new WalkGuide.Turn(wb,WalkGuide.instruction("turn","left","Sokak",0)));guide.seconds=500;guide.routed=true;guide.prepare();
  WalkGuide.Progress beforeTurn=guide.progress(wa,0),afterTurn=guide.progress(wb,beforeTurn.along);
  if(!beforeTurn.instruction.contains("Sola dön")||beforeTurn.remaining<=afterTurn.remaining||afterTurn.seconds>=beforeTurn.seconds)throw new AssertionError("Walking turn and progress");
  WalkGuide.Progress endWalk=guide.progress(wc,afterTurn.along);if(endWalk.remaining>1||endWalk.seconds>1)throw new AssertionError("Final pedestrian arrival");
  if(WalkGuide.direct(wa,wc).routed)throw new AssertionError("Offline direct guide is not a routed path");
  WalkGuide unverified=WalkGuide.direct(wa,wc);
  if(unverified.comfortMode||unverified.mappedWalkwayShare!=-1||unverified.walkingNotice.length()!=0)throw new AssertionError("Do not label direct geometry as verified sidewalk or crossing");
  System.out.println("PASS: pedestrian route, turn instructions, GPS progress, final arrival and honest offline fallback");
  if(!JourneyPlanner.worthwhileSwitch(1200,900,true,180000))throw new AssertionError("Live faster alternative");
  if(JourneyPlanner.worthwhileSwitch(1200,900,false,180000)||JourneyPlanner.worthwhileSwitch(1200,900,true,179999)||JourneyPlanner.worthwhileSwitch(1200,1130,true,180000)||JourneyPlanner.worthwhileSwitch(1200,1030,true,180000)||JourneyPlanner.worthwhileSwitch(1200,Double.NaN,true,180000))throw new AssertionError("Reject stale, repeated, insignificant or invalid switches");
  System.out.println("PASS: live alternative gain and anti-oscillation cooldown");
  System.out.println("JourneyPlanner: unlimited mixed transfers and directed routing OK");
 }
}
