package org.transittr;
import android.content.Context;
import org.json.*;
import java.util.*;
/** Optional, noncommercial weather-model advisory; no traffic-speed inference. */
public final class RoadWeather {
 private static final long TTL=900000L;
 private static final LinkedHashMap<Integer,Result> cache=new LinkedHashMap<Integer,Result>();
 public static final class Result {final long at;public final String description;public final boolean rainy;public final WeatherTravel travel;Result(long at,String s,WeatherTravel t){this.at=at;description=s;travel=t;rainy=t.rain;}}
 public static synchronized Result fetch(Context context,int city)throws Exception{
  long now=System.currentTimeMillis();Integer key=Integer.valueOf(city);Result old=cache.get(key);if(old!=null&&now>=old.at&&now-old.at<TTL)return old;
  double lat=CityRegistry.get(city).lat,lon=CityRegistry.get(city).lon;
  if(!(lat>=35&&lat<=43&&lon>=25&&lon<=45))throw new IllegalArgumentException("Şehir merkezi koordinatı yok");
  String url="https://api.open-meteo.com/v1/forecast?latitude="+lat+"&longitude="+lon+"&current=temperature_2m,precipitation,rain,showers,snowfall,wind_speed_10m,wind_gusts_10m,weather_code&timezone=auto";
  JSONObject current=new JSONObject(new String(MapHttp.request(url,null,"",32768),"UTF-8")).getJSONObject("current");
  double temp=current.getDouble("temperature_2m"),precip=current.getDouble("precipitation"),snow=current.getDouble("snowfall"),wind=current.getDouble("wind_speed_10m");
  if(Double.isNaN(temp)||temp< -80||temp>70||!(precip>=0&&precip<=200)||!(snow>=0&&snow<=100)||!(wind>=0&&wind<=300))throw new IllegalArgumentException("Geçersiz hava modeli");
  double gust=current.getDouble("wind_gusts_10m");if(!(gust>=0&&gust<=400))throw new IllegalArgumentException("Rüzgar hamlesi geçersiz");
  WeatherTravel travel=new WeatherTravel(current.getDouble("rain"),current.getDouble("showers"),snow,precip,temp,gust,current.getInt("weather_code"));
  String description=CityRegistry.get(city).name+" · şehir merkezi\n"+current.getString("time")+" · yerel model zamanı\n"+String.format(Locale.US,"Sıcaklık: %.1f °C\nYağış: %.1f mm\nKar yağışı: %.1f cm\nRüzgâr: %.1f km/h",temp,precip,snow,wind)+"\n\n"+(snow>0?"Kar yağışı modeli var; ulaşım koşulları değişebilir.":precip>0?"Yağış modeli var; ulaşım koşulları değişebilir.":"Modelde yağış görünmüyor.")+"\nBu bir hava modeli, yol durumu veya trafik ölçümü değildir.\nVeri: Open-Meteo (CC BY 4.0).";
  Result result=new Result(System.currentTimeMillis(),description+"\n"+travel.label()+" · Model risk göstergesi; resmi afet veya yol kapanması teyidi değildir.",travel);cache.remove(key);cache.put(key,result);while(cache.size()>4)cache.remove(cache.keySet().iterator().next());return result;
 }
}
