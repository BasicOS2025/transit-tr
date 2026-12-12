package org.transittr;
import java.util.*;
/** Multiple accurate moving fixes, compared with local route-stop geometry. Advisory only. */
public final class RouteDeviation {
 private double previous=Double.NaN;private long previousAt,lastAlert;private int reverse,off;
 public void reset(){previous=Double.NaN;previousAt=lastAlert=0;reverse=off=0;}
 public String observe(ArrayList<JourneyData.Station> stops,int current,int step,JourneyData.Station pos,double accuracy,double speed,long at){
  if(stops==null||stops.size()<2||!JourneyPlanner.valid(pos)||accuracy<0||accuracy>35||speed<2||speed>45||at<=previousAt)return null;
  if(previousAt>0&&at-previousAt>45000){previous=Double.NaN;reverse=off=0;}
  double best=Double.POSITIVE_INFINITY,along=0,cumulative=0;
  for(int i=0;i<stops.size()-1;i++){JourneyData.Station a=stops.get(i),b=stops.get(i+1);if(!JourneyPlanner.valid(a)||!JourneyPlanner.valid(b))continue;double len=JourneyPlanner.distance(a,b);if(len<10)continue;
   if(Math.abs(i-current)<=5){double dx=(b.lon-a.lon)*Math.cos(a.lat*Math.PI/180)*111195,dy=(b.lat-a.lat)*111195,px=(pos.lon-a.lon)*Math.cos(a.lat*Math.PI/180)*111195,py=(pos.lat-a.lat)*111195;
   double u=Math.max(0,Math.min(1,(px*dx+py*dy)/(dx*dx+dy*dy)));double d=Math.sqrt(Math.pow(px-u*dx,2)+Math.pow(py-u*dy,2));if(d<best){best=d;along=cumulative+u*len;}}
   cumulative+=len;
  }
  if(Double.isInfinite(best))return null;
  if(previousAt>0&&at-previousAt<5000)return null;
  off=best>220+accuracy?off+1:0;
  if(best<=65+accuracy&&!Double.isNaN(previous)&&(along-previous)*step< -Math.max(35,accuracy*1.5))reverse++;else reverse=0;
  previous=best<=65+accuracy?along:Double.NaN;previousAt=at;
  if((off>=3||reverse>=3)&&(lastAlert==0||at-lastAlert>=180000)){lastAlert=at;return off>=3?"Olası yanlış araç / güzergâh sapması":"Olası ters yönde yolculuk";}return null;
 }
}
