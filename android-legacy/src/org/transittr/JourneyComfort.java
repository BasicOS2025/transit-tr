package org.transittr;
/** A transparent route comparison proxy using observable/planned quantities only.
 * Occupancy, seat chance, slope, lift uptime and actual fare are NOT measured. */
public final class JourneyComfort {
 private JourneyComfort(){}
 private static double clamp(double n){return Double.isNaN(n)||Double.isInfinite(n)?1:Math.max(0,Math.min(1,n));}
 public static int score(double walkMeters,double waitSeconds,int transfers,double seconds,boolean badWeather){
  double cost=25*clamp(walkMeters/1200.0)+25*clamp(waitSeconds/1800.0)+
    20*clamp(transfers/3.0)+20*clamp(seconds/7200.0)+(badWeather?10*clamp(walkMeters/700.0):0);
  return (int)Math.round(Math.max(0,Math.min(100,100-cost)));
 }
 public static int score(JourneyPlanner.Plan p){return score(p.walkMeters,p.waitSeconds,p.transfers,p.seconds,p.rainMode);}
 /** Relative effort proxy in equivalent walking metres; not a medical or accessibility assessment. */
 public static double effort(double walkMeters,int transfers,double waitSeconds,double totalSeconds,boolean badWeather){
  if(Double.isNaN(walkMeters)||Double.isInfinite(walkMeters)||walkMeters<0||transfers<0||Double.isNaN(waitSeconds)||Double.isInfinite(waitSeconds)||waitSeconds<0||Double.isNaN(totalSeconds)||Double.isInfinite(totalSeconds)||totalSeconds<0)return Double.POSITIVE_INFINITY;
  return walkMeters*(badWeather?1.5:1.0)+transfers*180.0+waitSeconds*.10+totalSeconds*.025;
 }
 public static double effort(JourneyPlanner.Plan p){return p==null?Double.POSITIVE_INFINITY:effort(p.walkMeters,p.transfers,p.waitSeconds,p.seconds,p.rainMode);}
 public static String description(){return "Yürüme, aktarma, bekleme ve tahmini süreye dayanır. Doluluk, oturma, klima, asansör durumu ve yol güvenliği ölçülmez.";}
}
