package org.transittr;
public final class LocalReportPolicy {
 private LocalReportPolicy(){}
 public static boolean fresh(long timestamp,long now){return timestamp>0&&now>=timestamp&&now-timestamp<=7200000L;}
}
