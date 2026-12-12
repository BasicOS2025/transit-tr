package org.transittr;
import java.util.Calendar;
import java.util.TimeZone;
/** Time-budget estimate only; no claim of a future scheduled departure. */
public final class ArrivalPlan {
 public static final int BUFFER_MINUTES=10;
 public static long target(long now,int day,int hour,int minute){if(day<0||day>7||hour<0||hour>23||minute<0||minute>59)throw new IllegalArgumentException("time");Calendar c=Calendar.getInstance(TimeZone.getTimeZone("GMT+03:00"));c.setTimeInMillis(now);c.add(Calendar.DATE,day);c.set(Calendar.HOUR_OF_DAY,hour);c.set(Calendar.MINUTE,minute);c.set(Calendar.SECOND,0);c.set(Calendar.MILLISECOND,0);return c.getTimeInMillis();}
 public static long leaveAt(long target,double seconds){if(target<=0||Double.isNaN(seconds)||Double.isInfinite(seconds)||seconds<0||seconds>172800)return -1;return target-(long)Math.ceil(seconds/60.0)*60000L-BUFFER_MINUTES*60000L;}
 public static boolean future(long at,long now){return at>now;}
}
