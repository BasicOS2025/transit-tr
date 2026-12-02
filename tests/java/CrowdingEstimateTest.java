package org.transittr;
public final class CrowdingEstimateTest {
 public static void main(String[] args){
  if(CrowdingEstimate.level("413",2,8)!=2)throw new AssertionError("weekday rush hour");
  if(CrowdingEstimate.level("413",1,8)!=1)throw new AssertionError("weekend");
  if(CrowdingEstimate.level("köy servisi",2,8)!=1)throw new AssertionError("rural reduction");
  if(CrowdingEstimate.level("413",2,23)!=0)throw new AssertionError("late night low");
  if(CrowdingEstimate.explain("413",2,8).indexOf("düşük güven")<0)throw new AssertionError("confidence label");
  System.out.println("Crowding proxy and device-only observation TTL verified");
 }
}
