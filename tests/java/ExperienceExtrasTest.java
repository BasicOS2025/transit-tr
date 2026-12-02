package org.transittr;
import java.util.*;
public final class ExperienceExtrasTest {
 private static JourneyData.Station st(String code,double lat,double lon){JourneyData.Station s=new JourneyData.Station(code,lat,lon);s.code=code;return s;}
 public static void main(String[] args){
  JourneyData.Station center=st("A",39.9255,32.8538);
  ArrayList<JourneyData.Station> list=new ArrayList<JourneyData.Station>();list.add(center);list.add(st("B",39.9258,32.8538));list.add(st("C",39.935,32.8538));list.add(st("B",39.9258,32.8538));
  ArrayList<JourneyData.Station> result=NearbyStopAdvisor.find(list,center,800,5);
  if(result.size()!=1||!"B".equals(result.get(0).code))throw new AssertionError("nearest valid distinct stop");
  if(!LocalReportPolicy.fresh(1000L,7201000L)||LocalReportPolicy.fresh(1000L,7201001L)||LocalReportPolicy.fresh(1000L,999L))throw new AssertionError("2h expiry");
  System.out.println("Nearby stop and local report expiry passed");
 }
}
