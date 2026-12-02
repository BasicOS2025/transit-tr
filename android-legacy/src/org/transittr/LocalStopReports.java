package org.transittr;
import android.content.*;
/** Explicit local-only, short-lived user observation. Not a crowdsourced live feed. */
public final class LocalStopReports {
 private LocalStopReports(){}
 private static final String[] LABELS={"Durak kalabalık","Araç gecikiyor","Durak geçici erişime kapalı","Asansör / erişim sorunu"};
 private static String key(int city,String stop){return city+"-"+Integer.toHexString(stop.hashCode());}
 public static void save(Context c,int city,String stop,int type,long now){if(type<0||type>=LABELS.length||stop==null||stop.length()==0||stop.length()>100)return;c.getSharedPreferences("stop-reports-local",0).edit().putInt("type-"+key(city,stop),type).putLong("time-"+key(city,stop),now).commit();}
 public static String summary(Context c,int city,String stop,long now){
  if(stop==null||stop.length()==0)return "Bu durak için kayıt yok.";
  android.content.SharedPreferences pref=c.getSharedPreferences("stop-reports-local",0);String key=key(city,stop);int type=pref.getInt("type-"+key,-1);long time=pref.getLong("time-"+key,0);
  if(type<0||type>=LABELS.length||!LocalReportPolicy.fresh(time,now))return "Bu durak için geçerli yerel kayıt yok.";
  return LABELS[type]+" · "+Math.max(0,(now-time)/60000)+" dk önce · yalnız bu cihazda · doğrulanmadı";
 }
}
