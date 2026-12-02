package org.transittr;
import java.util.Locale;
/** Calendar-only low-confidence proxy, not actual ridership or seat detection. */
public final class CrowdingEstimate {
 private CrowdingEstimate(){}
 public static int level(String route,int dayOfWeek,int hour){
  if(hour<0||hour>23||dayOfWeek<1||dayOfWeek>7)return -1;
  boolean weekday=dayOfWeek>=2&&dayOfWeek<=6;
  int value=hour<6||hour>=22?0:weekday&&(hour>=7&&hour<10||hour>=16&&hour<20)?2:1;
  String name=route==null?"":route.toLowerCase(new Locale("tr","TR"));
  if(name.indexOf("köy")>=0||name.indexOf("kırsal")>=0||name.indexOf("mahalle servisi")>=0)value=Math.max(0,value-1);
  return value;
 }
 public static String explain(String route,int dayOfWeek,int hour){
  int level=level(route,dayOfWeek,hour);
  if(level<0)return "Belirsiz · saat veya hat bilgisi eksik; ölçüm yok.";
  String[] labels={"Düşük olası · oturma ihtimali görece yüksek","Orta olası · oturma ihtimali belirsiz","Yüksek olası · oturma ihtimali görece düşük"};
  return labels[level]+" · düşük güven · gün/saat ve hat adı varsayımı; yolcu sayımı veya anlık doluluk değil.";
 }
}
