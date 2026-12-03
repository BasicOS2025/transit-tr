package org.transittr;
import java.util.*;
/** Context flags are advisory only. Calendar dates alone never fabricate congestion. */
public final class SpecialDayTraffic {
 private SpecialDayTraffic(){}
 public static final class Context {public final boolean event;public final boolean evidence;public final String label;Context(boolean event,boolean evidence,String label){this.event=event;this.evidence=evidence;this.label=label;}}
 public static Context evaluate(long at,boolean verifiedTrafficAvailable,boolean verifiedEventFlag){
  Calendar c=Calendar.getInstance(TimeZone.getTimeZone("GMT+03:00"));c.setTimeInMillis(at);
  int month=c.get(Calendar.MONTH)+1,day=c.get(Calendar.DAY_OF_MONTH);
  boolean national=(month==1&&day==1)||(month==4&&day==23)||(month==5&&(day==1||day==19))||(month==7&&day==15)||(month==8&&day==30)||(month==10&&day==29);
  boolean candidate=verifiedEventFlag||national;
  // Religious holidays need a maintained authoritative dated calendar; no guess based on the Gregorian month.
  return new Context(candidate,verifiedTrafficAvailable,candidate?(verifiedTrafficAvailable?"Özel gün: ölçülen trafik karşılaştırılıyor":"Özel gün: yoğunluk doğrulanmadı"):"");
 }
 /** Preference for rail is based on a measured alternative, never on a guessed holiday slowdown. */
 public static boolean preferAlternative(double currentSeconds,double railSeconds,boolean observed,long previousSwitchMillis){
  return observed&&JourneyPlanner.worthwhileSwitch(currentSeconds,railSeconds,true,previousSwitchMillis);
 }
}
