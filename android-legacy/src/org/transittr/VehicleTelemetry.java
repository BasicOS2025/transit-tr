package org.transittr;
import org.json.JSONObject;
import java.util.Locale;
/** Only explicit vehicle plate fields and unit-labelled speeds are normalized. */
public final class VehicleTelemetry {
 private static String field(JSONObject row,String key){Object value=row.opt(key);return value==null||value==JSONObject.NULL?"":String.valueOf(value).trim();}
 private static String fieldFirst(JSONObject row,String... keys){for(String key:keys){String value=field(row,key);if(value.length()>0&&value.length()<100)return value;}return "";}
 private static String safeLabel(String s){return s.replaceAll("[\\r\\n\\t]"," ").trim();}
 public static void read(JourneyData.Vehicle v,JSONObject row,String... plateFields){
  v.manufacturer=safeLabel(fieldFirst(row,"vehicleMake","manufacturer","marka","ARAC_MARKA"));
  v.vehicleModel=safeLabel(fieldFirst(row,"vehicleModel","modelName","model_adi","arac_model","ARAC_MODEL"));
  String year=fieldFirst(row,"modelYear","model_yili","arac_model_yili","MODEL_YILI");
  if(year.matches("(19[7-9][0-9]|20[0-9][0-9])"))v.modelYear=year;
  if(v.vehicleModel.length()>0)v.modelDataSource="Belediye kaydı · ayrıca doğrulanmadı";
  v.occupancy=safeLabel(fieldFirst(row,"occupancyStatus","doluluk_durumu","DOLULUK_DURUMU"));
  v.airConditioning=safeLabel(fieldFirst(row,"airConditioning","klima_durumu","KLIMA_DURUMU"));
  v.accessibility=accessibility(fieldFirst(row,"wheelchairAccessible","wheelchair_accessible","wheelchair","engelliErisimi","engelli_erisimi","engelliDurumu","engelli_durumu","engelli_durum","ENGELLI_DURUMU","ERISILEBILIRLIK","erisebilirlik","erisilebilirlik_durumu","erisebilirlikDurumu","rampaDurumu","rampa_durumu","rampaVar","rampa_var"));

  for(String key:plateFields){String raw=field(row,key).toUpperCase(Locale.US).replaceAll("[ -]","");if(raw.matches("(0[1-9]|[1-7][0-9]|8[01])[A-Z]{1,3}[0-9]{2,5}")){v.plate=displayPlate(raw);break;}}
  String[] keys={"speedKmh","speed_kmh","SpeedKmh","speedKMH","vehicleSpeedKmh","hizKmh","HizKmh","HIZ_KMH","speedMps","speed_mps","SpeedMps","speed","Speed","vehicleSpeed","VehicleSpeed","hiz","Hiz","HIZ","hız","HIZI","HIZ_DEGERI","SON_HIZ","SpeedValue","speedValue"};
  for(String key:keys){String raw=field(row,key);if(raw.length()==0||raw.length()>32)continue;
   double value;try{value=Double.parseDouble(raw.replace(',','.'));}catch(Exception ignored){continue;}
   if(Double.isNaN(value)||Double.isInfinite(value)||value<0||value>200)continue;
   v.speedField=key;v.speedRaw=raw;
   String lower=key.toLowerCase(Locale.US),unit=field(row,"speedUnit");if(unit.length()==0)unit=field(row,"speed_unit");if(unit.length()==0)unit=field(row,"HIZ_BIRIMI");unit=unit.toLowerCase(Locale.US).replace(" ","");
   if(lower.endsWith("kmh")||lower.endsWith("_kmh")||unit.equals("km/h")||unit.equals("kmh")||unit.equals("km/sa")||unit.equals("km/saat")||unit.equals("kph"))v.sourceSpeedKmh=value;
   else if(lower.endsWith("mps")||lower.endsWith("_mps")||unit.equals("m/s")||unit.equals("mps"))v.sourceSpeedKmh=value*3.6;
   if(v.sourceSpeedKmh>140)v.sourceSpeedKmh=Double.NaN;
   if(!Double.isNaN(v.sourceSpeedKmh))break;
  }
 }
  private static String accessibility(String value){
   String normalized=value.toLowerCase(new Locale("tr","TR")).trim();
   if(normalized.equals("1")||normalized.equals("true")||normalized.equals("yes")||normalized.equals("var")||normalized.equals("uygun")||normalized.equals("mevcut")||normalized.equals("accessible"))return "Tekerlekli sandalye erişimi var";
   if(normalized.equals("0")||normalized.equals("false")||normalized.equals("no")||normalized.equals("yok")||normalized.equals("uygun değil")||normalized.equals("erişilemez")||normalized.equals("not accessible"))return "Tekerlekli sandalye erişimi yok";
   if(normalized.equals("limited")||normalized.equals("sınırlı"))return "Erişilebilirlik sınırlı";
   return safeLabel(value);
  }
  public static String displayPlate(String plate){
   String value=plate==null?"":plate.toUpperCase(Locale.US).replaceAll("[ -]","");
   java.util.regex.Matcher match=java.util.regex.Pattern.compile("^(0[1-9]|[1-7][0-9]|8[01])([A-Z]{1,3})([0-9]{2,5})$").matcher(value);
   return match.matches()?match.group(1)+" "+match.group(2)+" "+match.group(3):plate==null?"":plate.trim();
  }
  public static String canonicalPlate(String plate){return plate==null?"":plate.replaceAll("[^A-Za-z0-9]","").toUpperCase(Locale.US);}
 public static boolean freshSpeed(JourneyData.Vehicle v,long now){return !v.estimated&&v.observedAt>0&&now>=v.observedAt&&now-v.observedAt<=180000&&v.sourceSpeedKmh>=0&&v.sourceSpeedKmh<=140;}
 public static String detail(JourneyData.Vehicle v){if(v.estimated)return "";StringBuilder b=new StringBuilder("\n"+JourneyWarnings.freshness(v,System.currentTimeMillis()));if(v.plate.length()>0)b.append("\nPlaka: ").append(displayPlate(v.plate));if(v.fleetNumber.length()>0)b.append("\nAraç / kapı no: ").append(v.fleetNumber);if(v.speedRaw.length()>0){b.append("\nKaynak hız: ");if(!Double.isNaN(v.sourceSpeedKmh)){b.append(String.format(Locale.US,"%.1f km/sa",v.sourceSpeedKmh));if(!freshSpeed(v,System.currentTimeMillis()))b.append(" (ölçüm zamanı eski veya bilinmiyor)");}else b.append(v.speedRaw).append(" (birim doğrulanmadı: ").append(v.speedField).append(")");}else b.append("\nKaynak hız: yok");return b.toString();}
}
