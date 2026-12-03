package org.transittr;
/**
 * Privacy-first travel assistant calculations. These are conservative recommendations,
 * not evidence that a bus is running, a pavement is safe or an arrival is guaranteed.
 */
public final class TransitIntelligence {
 private TransitIntelligence(){}
 private static boolean finite(double x){return !Double.isNaN(x)&&!Double.isInfinite(x);}
 public static final int UNKNOWN=0, COMFORTABLE=1, TIGHT=2, UNREACHABLE=3;
 public static final double DEFAULT_WALK_MPS=1.2;
 public static double pace(double stored,int samples){
  return samples>=3&&finite(stored)&&stored>=.65&&stored<=1.9?stored:DEFAULT_WALK_MPS;
 }
 /** Accept GPS-derived pace only for short, accurate pedestrian segments. */
 public static double observePace(double old,int count,double meters,double seconds,double accuracy){
  if(!finite(meters)||!finite(seconds)||accuracy>20||accuracy<0||meters<15||meters>160||seconds<8||seconds>150)return old;
  double speed=meters/seconds;
  if(speed<.65||speed>1.9)return old;
  if(count<=0||!finite(old)||old<.65||old>1.9)return speed;
  return Math.min(1.9,Math.max(.65,(old*Math.min(count,12)+speed)/(Math.min(count,12)+1)));
 }
 /** The ETA and walking estimate must both be real and source fresh; never recommend running. */
 public static int catchState(double walkingMeters,long arrivalSeconds,double walkingMps,long uncertaintySeconds){
  if(!finite(walkingMeters)||walkingMeters<0||!finite(walkingMps)||walkingMps<.5||walkingMps>2.5||arrivalSeconds<0||uncertaintySeconds<0)return UNKNOWN;
  double walking=walkingMeters/walkingMps;
  double margin=arrivalSeconds-walking-uncertaintySeconds;
  if(margin>=180)return COMFORTABLE;
  if(margin>=60)return TIGHT;
  return UNREACHABLE;
 }
 public static String catchLabel(int state){
  if(state==COMFORTABLE)return "Yürüyerek yetişme payın var (tahmini).";
  if(state==TIGHT)return "Zaman dar. Koşmayı veya güvensiz geçişleri önermiyoruz.";
  if(state==UNREACHABLE)return "Bu araca normal yürüyüşle yetişmek zor görünüyor. Sonrakini kontrol et.";
  return "Yetişme değerlendirmesi için güncel araç ve yürüyüş bilgisi gerekiyor.";
 }
 public static boolean faster(double current,double alternative,boolean verified){
  return verified&&JourneyPlanner.worthwhileSwitch(current,alternative,true,Long.MAX_VALUE);
 }
 public static long minutesSaved(double current,double alternative,boolean verified){
  return faster(current,alternative,verified)?Math.max(0,Math.round((current-alternative)/60)):0;
 }
 public static String signal(JourneyData.Vehicle v,long now){
  if(v==null||v.estimated||!v.hasPosition())return "Doğrulanmış araç konumu yok; araç iptal edildi denilemez.";
  if(v.observedAt<=0||v.observedAt>now+5000)return "Konum zaman damgası bilinmiyor; araç iptali çıkarılamaz.";
  long age=now-v.observedAt;
  if(age<0)return "Konum zaman damgası tutarsız.";
  if(age<=120000)return "Araç konumu "+(age/1000)+" sn önce bildirilmiş.";
  return "Konum "+((age+59999)/60000)+" dk önce bildirilmiş. Veri eskimiş; iptal kanıtı değil.";
 }
 public static boolean staleSignal(JourneyData.Vehicle v,long now){
  return v!=null&&!v.estimated&&v.hasPosition()&&v.observedAt>0&&v.observedAt<=now&&now-v.observedAt>180000;
 }
 public static String weatherDifference(double normalWalking,double alternativeWalking,boolean rainy){
  if(!rainy)return "Yağış uyarısı doğrulanmadı; yalnız yürüme süreleri karşılaştırılabilir.";
  if(!finite(normalWalking)||!finite(alternativeWalking)||normalWalking<0||alternativeWalking<0)return "Yürüme verisi eksik.";
  if(normalWalking-alternativeWalking<120)return "Daha az yürüyüş sağlayan belirgin alternatif saptanmadı.";
  return "Açık havadaki planlı yürüyüş yaklaşık "+Math.round((normalWalking-alternativeWalking)/60)+" dk azalabilir. Durak sığınağı bilgisi teyitsiz.";
 }
 /** Bearing relative to north; not an AR overlay or phone-orientation compass. */
 public static double bearing(JourneyData.Station from,JourneyData.Station to){
  if(!JourneyPlanner.valid(from)||!JourneyPlanner.valid(to))return Double.NaN;
  double lat1=Math.toRadians(from.lat),lat2=Math.toRadians(to.lat),delta=Math.toRadians(to.lon-from.lon);
  double y=Math.sin(delta)*Math.cos(lat2),x=Math.cos(lat1)*Math.sin(lat2)-Math.sin(lat1)*Math.cos(lat2)*Math.cos(delta);
  return (Math.toDegrees(Math.atan2(y,x))+360)%360;
 }
 public static String cardinal(double bearing){
  if(!finite(bearing))return "Yön bilinmiyor";
  String[] names={"Kuzey","Kuzeydoğu","Doğu","Güneydoğu","Güney","Güneybatı","Batı","Kuzeybatı"};
  return names[(int)Math.floor(((bearing%360+360)%360+22.5)/45)%8];
 }
 public static double scenarioCarbonKg(double rideMeters){
  if(!finite(rideMeters)||rideMeters<0)return -1;
  return rideMeters/1000.0*.09; // explicitly labelled scenario, not measured savings
 }
 public static String transferRisk(long lastDeparture,long estimatedReady){
  if(lastDeparture<=0||estimatedReady<=0)return "Son aktarma saati veya yürüme tahmini doğrulanamadı.";
  if(estimatedReady>=lastDeparture)return "Planlanan son bağlantıya yetişememe riski var (tarife tahmini).";
  if(lastDeparture-estimatedReady<=300000)return "Son bağlantı için 5 dakikadan az pay var (tarife tahmini).";
  return "Son bağlantı için tahmini zaman payı var. Canlı sefer teyidi değil.";
 }
}
