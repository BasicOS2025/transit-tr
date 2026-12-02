package org.transittr;
/** Coarse elevation model statistics, not a measurement of the pavement or accessible grade. */
public final class ElevationSample {
 private ElevationSample(){}
 public static final class Summary {
  public final double ascent,descent,maxSegmentGrade;
  Summary(double a,double d,double g){ascent=a;descent=d;maxSegmentGrade=g;}
  public String label(){return "Yaklaşık arazi: +"+Math.round(ascent)+" m / -"+Math.round(descent)+" m · örneklenen en dik kesit ≈ %"+Math.round(maxSegmentGrade)+" · Open-Meteo/Copernicus 90 m, yaya yolu eğimi teyitsiz";}
 }
 public static Summary calculate(double[] heights,double[] cumulativeMeters){
  if(heights==null||cumulativeMeters==null||heights.length!=cumulativeMeters.length||heights.length<2||heights.length>30)return null;
  double up=0,down=0,max=0;
  for(int i=1;i<heights.length;i++){
   double a=heights[i-1],b=heights[i],distance=cumulativeMeters[i]-cumulativeMeters[i-1];
   if(Double.isNaN(a)||Double.isInfinite(a)||Double.isNaN(b)||Double.isInfinite(b)||a< -500||a>6000||b< -500||b>6000||distance<30||Double.isNaN(distance)||Double.isInfinite(distance))return null;
   double change=b-a;if(change>3)up+=change;else if(change< -3)down-=change;
   if(Math.abs(change)>3)max=Math.max(max,Math.abs(change)*100/distance);
  }
  return new Summary(up,down,max);
 }
}
