package org.transittr;
public final class LineReliabilityTest{
 public static void main(String[] args){
  long now=1700000000000L;LineReliability r=new LineReliability();
  for(int i=0;i<6;i++){JourneyData.Snapshot s=new JourneyData.Snapshot();s.receivedAt=now+i*60000L;JourneyData.Vehicle v=new JourneyData.Vehicle();v.id="ego:123";v.line="481";v.arrivalStop="12345";v.etaIsStopArrival=true;v.signalAgeSeconds=0;v.etaSeconds=900-i*60;s.rows.add(v);r.observe(0,"12345",s,s.receivedAt);}
  if(!r.summary(0,"12345","481",now+300000).contains("100/100"))throw new AssertionError("stable same-vehicle forecasts");
  if(!r.summary(0,"99999","481",now+300000).contains("yeterli gözlem yok"))throw new AssertionError("stop isolation");
  if(!r.summary(0,"12345","481",now+90000000L).contains("yeterli gözlem yok"))throw new AssertionError("expiry");
  System.out.println("Line ETA stability checks passed");
 }
}
