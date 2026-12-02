package org.transittr;
/** Battery-aware polling limits; no permission, network, or wake lock required. */
public final class BatteryThrottle {
 private BatteryThrottle(){}
 public static boolean shouldSave(int level,int scale,int plugged){return plugged==0&&scale>0&&level>=0&&level<=scale&&100L*level<=15L*scale;}
 public static long periodMillis(long base,boolean saving){return saving?Math.max(base,60000L):base;}
}
