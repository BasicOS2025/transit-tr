package org.transittr;
/** Pure helpers: unknown timestamps must never be presented as fresh GPS. */
public final class JourneyWarnings {
 public static int age(JourneyData.Vehicle v,long now){if(v.estimated||v.observedAt<=0||v.observedAt>now+5000)return -1;return (int)Math.min(Integer.MAX_VALUE,Math.max(0,(now-v.observedAt)/1000));}
 public static String freshness(JourneyData.Vehicle v,long now){int a=age(v,now);return v.estimated?"Tahmini konum":!v.hasPosition()?"GPS yok":a<0?"GPS zamanı bilinmiyor":a<=60?"GPS "+a+" sn önce":a<=180?"GPS "+a+" sn önce · gecikmeli":"GPS eski · "+a/60+" dk";}
 public static boolean matchesArrival(JourneyData.Vehicle v,String stop,String line){return v.etaIsStopArrival&&stop.equals(v.arrivalStop)&&!v.passed&&v.etaSeconds>=0&&v.etaSeconds<86400&&v.signalAgeSeconds>=0&&v.signalAgeSeconds<=180&&v.line.equalsIgnoreCase(line);}
 public static boolean possiblyMissed(long predicted,long now,long nextEta){return predicted>0&&now>=predicted+90000&&nextEta>=180;}
 public static boolean lastRisk(long last,long ready){return last>0&&ready>=last-300000;}
}
