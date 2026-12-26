package org.transittr;
import java.util.*;
/** Bounded visual interpolation between actual source fixes, never extrapolation. */
public final class MapAnimation {
 public static double ease(double t){t=Math.max(0,Math.min(1,t));return t*t*(3-2*t);}
 public static double scale(double zoom,int tileZoom){return Math.pow(2,zoom-tileZoom);}
 public static double wrap(double v){return ((v+180)%360+360)%360-180;}
 public static double lerpLon(double a,double b,double t){return wrap(a+wrap(b-a)*t);}
 public static double heading(double aLat,double aLon,double bLat,double bLon){return (Math.toDegrees(Math.atan2(wrap(bLon-aLon)*Math.cos((aLat+bLat)*Math.PI/360),bLat-aLat))+360)%360;}
 public static final class Motion {
  public double fromLat,fromLon,toLat,toLon,heading=Double.NaN;public long start,end,observedAt;public String variant="",line="";
  public double fraction(long now){return end<=start?1:ease((now-start)/(double)(end-start));}
  public double lat(long now){return fromLat+(toLat-fromLat)*fraction(now);}
  public double lon(long now){return lerpLon(fromLon,toLon,fraction(now));}
  public boolean moving(long now){return now<end&&end>start;}
  public double motionBlurStrength(long now){long elapsed=now-start;return elapsed<0||elapsed>=100?0:1-elapsed/100.0;}
  public void snap(JourneyData.Vehicle v,long now){fromLat=toLat=v.lat;fromLon=toLon=v.lon;start=end=now;observedAt=v.observedAt;variant=v.routeCode;line=v.line;heading=Double.NaN;}
  public void update(JourneyData.Vehicle v,long now,long wall){
   if(v.observedAt<=0||observedAt<=0||v.observedAt>wall+5000||wall-v.observedAt>180000||!line.equals(v.line)||!variant.equals(v.routeCode)){snap(v,now);return;}
   if(v.observedAt<=observedAt)return;
   JourneyData.Station a=new JourneyData.Station("",toLat,toLon),b=new JourneyData.Station("",v.lat,v.lon);
   double distance=JourneyPlanner.distance(a,b);long dt=v.observedAt-observedAt;
   if(dt>180000||distance>2000||distance/(dt/1000.0)>45){snap(v,now);return;}
   double currentLat=lat(now),currentLon=lon(now);
   if(distance>=12)heading=heading(toLat,toLon,v.lat,v.lon);
   fromLat=currentLat;fromLon=currentLon;toLat=v.lat;toLon=v.lon;start=now;end=now+(distance<3?0:Math.min(1800,Math.max(350,Math.round(distance*12))));observedAt=v.observedAt;
  }
 }
}
