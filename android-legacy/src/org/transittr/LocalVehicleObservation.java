package org.transittr;
import android.content.Context;
import android.content.SharedPreferences;
/** Vehicle-keyed user note, never uploaded, expires after 45 minutes. */
public final class LocalVehicleObservation {
 private LocalVehicleObservation(){}
 private static final String[] LABELS={"Boş / oturacak yer var","Orta yoğunluk","Kalabalık / çoğu koltuk dolu","Çok kalabalık / ayakta"};
 private static String key(int city,String id){return city+"-"+Integer.toHexString(id.hashCode());}
 public static void save(Context context,int city,String id,int value,long now){
  if(id==null||id.length()==0||id.length()>120||value<0||value>3||now<=0)return;
  String k=key(city,id);context.getSharedPreferences("vehicle-crowd-observations-v1",0).edit().putInt(k+":value",value).putLong(k+":time",now).commit();
 }
 public static String summary(Context context,int city,String id,long now){
  if(id==null||id.length()==0)return "";
  SharedPreferences p=context.getSharedPreferences("vehicle-crowd-observations-v1",0);String k=key(city,id);int type=p.getInt(k+":value",-1);long saved=p.getLong(k+":time",0);
  if(type<0||type>=LABELS.length||!fresh(saved,now))return "";
  return LABELS[type]+" · "+Math.max(0,(now-saved)/60000)+" dk önce · yerel kullanıcı gözlemi, bağımsız doğrulama yok";
 }
 public static boolean fresh(long at,long now){return at>0&&now>=at&&now-at<=2700000L;}
}
