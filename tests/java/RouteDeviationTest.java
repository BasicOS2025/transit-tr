package org.transittr;
import java.util.*;
public final class RouteDeviationTest{
 public static void main(String[] args){ArrayList<JourneyData.Station> stops=new ArrayList<JourneyData.Station>();for(int i=0;i<5;i++)stops.add(new JourneyData.Station("",39.9+i*.005,32.8));RouteDeviation d=new RouteDeviation();long t=100000;String warn=null;for(int i=0;i<3;i++)warn=d.observe(stops,1,1,new JourneyData.Station("",39.905+i*.001,32.81),10,8,t+i*6000);if(warn==null||!warn.contains("sapması"))throw new AssertionError("off-route evidence");d.reset();for(int i=0;i<4;i++)warn=d.observe(stops,1,1,new JourneyData.Station("",39.910-i*.001,32.8),10,8,t+i*6000);if(warn==null||!warn.contains("ters"))throw new AssertionError("reverse movement");d.reset();if(d.observe(stops,1,1,new JourneyData.Station("",39.905,32.81),100,8,t)!=null)throw new AssertionError("low accuracy");System.out.println("Route deviation tests passed");}
}
