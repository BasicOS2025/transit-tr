package org.transittr;
/** Bounded aggregate math, independent of Android or the network. */
public final class NavigationLearningModel {
 private NavigationLearningModel(){}
 public static final int MIN_SAMPLES=5, MAX_SAMPLES=40;
 public static boolean allowed(boolean enabled,boolean visible,boolean navigating){return enabled&&visible&&navigating;}
 public static boolean valid(double x,double min,double max){return !Double.isNaN(x)&&!Double.isInfinite(x)&&x>=min&&x<=max;}
 public static double update(double previous,int count,double observation){return count<=0?observation:previous+(observation-previous)/Math.min(MAX_SAMPLES,count+1);}
 public static double selected(double learned,int count,double fallback,double min,double max){return count>=MIN_SAMPLES&&valid(learned,min,max)?learned:fallback;}
 public static double walkSample(double speed,double accuracy,double progressSpeed,boolean routed){
  if(!routed||!valid(accuracy,0,20)||!valid(speed,.5,2.2)||!valid(progressSpeed,.4,2.4)||Math.abs(speed-progressSpeed)>.65)return -1;
  return Math.min(1.8,Math.max(.6,(speed+progressSpeed)/2));
 }
 public static double transferExtra(double elapsed,double meters,double speed){
  if(!valid(elapsed,10,900)||!valid(meters,0,1000)||!valid(speed,.6,1.8))return -1;
  return Math.min(300,Math.max(60,elapsed-meters/speed));
 }
 public static double rideRatio(double actual,double baseline){
  if(!valid(actual,90,14400)||!valid(baseline,90,14400)||!valid(actual/baseline,.5,3))return -1;
  return Math.max(1,Math.min(1.5,actual/baseline));
 }
}
