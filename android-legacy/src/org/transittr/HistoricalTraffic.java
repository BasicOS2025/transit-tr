package org.transittr;
import java.util.Calendar;
import java.util.TimeZone;
/** User-imported historical city profile. No provider dataset or network access. */
public final class HistoricalTraffic {
 private final double[] minutes;private final double mean;
 private HistoricalTraffic(double[] values){minutes=values;double sum=0;for(double v:values)sum+=v;mean=sum/values.length;}
 public static HistoricalTraffic parse(String csv){if(csv==null||csv.length()>8192)throw new IllegalArgumentException("size");String[] rows=csv.trim().split("\\r?\\n");int offset=rows.length==25&&rows[0].trim().equalsIgnoreCase("hour,mon,tue,wed,thu,fri,sat,sun")?1:0;if(rows.length-offset!=24)throw new IllegalArgumentException("rows");double[] result=new double[168];for(int hour=0;hour<24;hour++){String[] f=rows[hour+offset].trim().split(",",-1);if(f.length!=8||Integer.parseInt(f[0].trim())!=hour)throw new IllegalArgumentException("hour");for(int day=0;day<7;day++){double n=Double.parseDouble(f[day+1].trim());if(Double.isNaN(n)||Double.isInfinite(n)||n<1||n>180)throw new IllegalArgumentException("minutes");result[day*24+hour]=n;}}return new HistoricalTraffic(result);}
 public double minutesAt(long at){Calendar c=Calendar.getInstance(TimeZone.getTimeZone("GMT+03:00"));c.setTimeInMillis(at);return minutes[((c.get(Calendar.DAY_OF_WEEK)+5)%7)*24+c.get(Calendar.HOUR_OF_DAY)];}
 public double factor(long at){return Math.min(1.5,1.0+0.5*Math.max(0,minutesAt(at)/mean-1.0));}
 public void adjust(JourneyPlanner.Plan p,long reference){double extra=0;double factor=factor(reference);for(JourneyPlanner.Leg l:p.legs){if(!l.rail){double delay=l.rideSeconds*(factor-1);l.rideSeconds+=delay;extra+=delay;}}p.rideSeconds+=extra;p.seconds+=extra;p.historicalTraffic=true;}
}
