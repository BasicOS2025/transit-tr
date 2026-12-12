package org.transittr;
import android.content.Context;
import android.content.SharedPreferences;
import java.util.*;
/** Opt-in, device-only aggregate estimates. No coordinates, trip log, network calls or background worker. */
public final class NavigationLearning {
 private static final String PREF="navigation-learning-v1";
 private NavigationLearning(){}
 private static SharedPreferences prefs(Context c){return c.getSharedPreferences(PREF,0);}
 public static boolean enabled(Context c){return prefs(c).getBoolean("enabled",false);}
 public static void enabled(Context c,boolean on){prefs(c).edit().putBoolean("enabled",on).commit();}
 public static void reset(Context c){boolean on=enabled(c);prefs(c).edit().clear().putBoolean("enabled",on).commit();}
 private static String lineKey(int city,String code,boolean rail){return "line:"+city+":"+(rail?"r:":"b:")+code;}
 private static double get(SharedPreferences p,String key,double fallback,double min,double max){
  return NavigationLearningModel.selected(p.getFloat(key+":avg",(float)fallback),p.getInt(key+":n",0),fallback,min,max);
 }
 public static double walkSpeed(Context c,double fallback){return enabled(c)?get(prefs(c),"walk",fallback,.6,1.8):fallback;}
 public static double transferBuffer(Context c,int city){return enabled(c)?get(prefs(c),"transfer:"+city,60,60,300):60;}
 private static void record(Context c,String key,double v){
  if(v<0||!enabled(c))return;SharedPreferences p=prefs(c);int n=p.getInt(key+":n",0);double avg=p.getFloat(key+":avg",0);
  SharedPreferences.Editor e=p.edit();
  if(key.startsWith("line:")&&n==0){int count=0;String oldest=null;long at=Long.MAX_VALUE;for(Map.Entry<String,?> x:p.getAll().entrySet()){String k=x.getKey();if(k.startsWith("line:")&&k.endsWith(":at")&&x.getValue() instanceof Long){count++;long t=((Long)x.getValue()).longValue();if(t<at){at=t;oldest=k.substring(0,k.length()-3);}}}if(count>=64&&oldest!=null)e.remove(oldest+":n").remove(oldest+":avg").remove(oldest+":at");}
  e.putInt(key+":n",Math.min(NavigationLearningModel.MAX_SAMPLES,n+1)).putFloat(key+":avg",(float)NavigationLearningModel.update(avg,n,v));if(key.startsWith("line:"))e.putLong(key+":at",System.currentTimeMillis());e.commit();
 }
 public static void walking(Context c,double sample){if(NavigationLearningModel.valid(sample,.6,1.8))record(c,"walk",sample);}
 public static void transfer(Context c,int city,double sample){if(NavigationLearningModel.valid(sample,60,300))record(c,"transfer:"+city,sample);}
 public static void ride(Context c,int city,String code,boolean rail,double sample){if(code!=null&&code.length()>0&&code.length()<=64&&NavigationLearningModel.valid(sample,1,1.5))record(c,lineKey(city,code,rail),sample);}
 public static JourneyPlanner.Costs costs(Context c,int city,final JourneyPlanner.Costs base){
  if(!enabled(c))return base;final HashMap<String,Double> factors=new HashMap<String,Double>();SharedPreferences p=prefs(c);String prefix="line:"+city+":";
  for(Map.Entry<String,?> e:p.getAll().entrySet()){String k=e.getKey();if(k.startsWith(prefix)&&k.endsWith(":avg")){String root=k.substring(0,k.length()-4);double v=get(p,root,1,1,1.5);if(v>1.02)factors.put(root.substring(prefix.length()),Double.valueOf(v));}}
  return new JourneyPlanner.Costs(){public double wait(JourneyPlanner.Line l,JourneyData.Station s,double arrival){return base.wait(l,s,arrival);}public double ride(JourneyPlanner.Line l,JourneyData.Station a,JourneyData.Station b){double seconds=base.ride(l,a,b);Double ratio=factors.get((l.rail?"r:":"b:")+l.code);return ratio==null?seconds:Math.max(seconds,JourneyPlanner.DEFAULT_COSTS.ride(l,a,b)*ratio.doubleValue());}};
 }
 public static String summary(Context c,int city,double fallback){SharedPreferences p=prefs(c);return !enabled(c)?"Kapalı · öğrenilen değerler kullanılmaz":String.format(Locale.US,"Yürüme: %.2f m/sn (%d örnek) · Aktarma payı: %.0f sn (%d örnek)",walkSpeed(c,fallback),p.getInt("walk:n",0),transferBuffer(c,city),p.getInt("transfer:"+city+":n",0));}
}
