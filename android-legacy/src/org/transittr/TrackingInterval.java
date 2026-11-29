package org.transittr;
/** Foreground query cadence, not a guarantee of provider GPS freshness. */
public final class TrackingInterval {
 public static long delay(boolean fast,long source,long preference,int failures,boolean throttled){
  long normal=fast?(preference>0?Math.max(5000,preference):20000):Math.max(Math.max(5000,source),preference);
  if(failures<=0)return normal;
  long retry=Math.min(300000L,30000L*(1L<<Math.min(4,failures-1)));
  if(throttled)retry=Math.max(120000L,retry);
  return Math.max(normal,retry);
 }
}
