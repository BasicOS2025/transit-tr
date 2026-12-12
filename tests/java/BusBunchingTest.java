package org.transittr;
public final class BusBunchingTest {
 private static JourneyData.Vehicle bus(String id,String line,int direction,long eta){
  JourneyData.Vehicle v=new JourneyData.Vehicle();v.id=id;v.line=line;v.direction=direction;v.etaSeconds=eta;v.etaIsStopArrival=true;v.arrivalStop="12345";v.signalAgeSeconds=0;return v;
 }
 public static void main(String[] args){
  JourneyData.Snapshot s=new JourneyData.Snapshot();long now=s.receivedAt;
  s.rows.add(bus("A","413",0,120));s.rows.add(bus("B","413",0,240));
  if(BusBunching.warning(s,now)==null)throw new AssertionError("two fresh distinct buses should raise possible bunching");
  s.rows.get(1).id="A";if(BusBunching.warning(s,now)!=null)throw new AssertionError("same vehicle must not duplicate");
  s.rows.get(1).id="B";s.rows.get(1).direction=1;if(BusBunching.warning(s,now)!=null)throw new AssertionError("different direction");
  s.rows.get(1).direction=0;s.rows.get(1).estimated=true;if(BusBunching.warning(s,now)!=null)throw new AssertionError("estimated vehicle");
  s.rows.get(1).estimated=false;if(BusBunching.warning(s,now+180001)!=null)throw new AssertionError("stale snapshot");
  s.rows.get(1).arrivalStop="98765";if(BusBunching.warning(s,now)!=null)throw new AssertionError("different stop");
  s.rows.get(1).arrivalStop="12345";s.rows.get(1).signalAgeSeconds=-1;if(BusBunching.warning(s,now)!=null)throw new AssertionError("unknown freshness");
  System.out.println("Bus bunching evidence checks passed");
 }
}
