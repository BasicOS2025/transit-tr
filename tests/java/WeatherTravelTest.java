package org.transittr;
public class WeatherTravelTest {
 public static void main(String[] args){
  WeatherTravel clear=new WeatherTravel(0,0,0,0,15,10,0);
  if(clear.limitedWalking()||clear.accessMeters()!=1000)throw new AssertionError("clear");
  WeatherTravel snow=new WeatherTravel(0,0,1,1,-2,10,73);
  if(!snow.snow||snow.accessMeters()!=500)throw new AssertionError("snow");
  WeatherTravel storm=new WeatherTravel(0,0,0,0,20,70,95);
  if(!storm.storm||storm.accessMeters()!=350)throw new AssertionError("storm");
  WeatherTravel flood=new WeatherTravel(12,0,0,12,20,20,65);
  if(!flood.floodRisk||flood.transferMeters()!=100)throw new AssertionError("heavy rain");
  WeatherTravel ice=new WeatherTravel(1,0,0,1,-1,10,66);
  if(!ice.ice)throw new AssertionError("ice");
  System.out.println("WeatherTravelTest passed");
 }
}
