package org.transittr;
import java.io.*;import java.util.*;import org.json.*;
/** Explicitly opted-in pedestrian route, no background tracking or stored coordinates. */
public final class PedestrianClient {
 private static long lastRequest;
 public static synchronized WalkGuide fetch(JourneyData.Station from,JourneyData.Station to)throws Exception{
  if(!JourneyPlanner.valid(from)||!JourneyPlanner.valid(to)||JourneyPlanner.distance(from,to)>5000)throw new IOException("Yürüyüş mesafesi sınırı");
  long now=android.os.SystemClock.elapsedRealtime();if(lastRequest>0&&now-lastRequest<60000)throw new IOException("Yaya servisi yeniden sorgulama aralığı");
  lastRequest=now;
  String url=String.format(Locale.US,"https://routing.openstreetmap.de/routed-foot/route/v1/driving/%.5f,%.5f;%.5f,%.5f?overview=full&geometries=geojson&steps=true&alternatives=false",from.lon,from.lat,to.lon,to.lat);
  WalkGuide guide=parse(new String(MapHttp.request(url,null,"",524288),"UTF-8"),from,to);try{ElevationClient.enrich(guide);}catch(Exception ignored){}return guide;
 }
 private static JourneyData.Station point(JSONArray a)throws JSONException,IOException{JourneyData.Station p=new JourneyData.Station("",a.getDouble(1),a.getDouble(0));if(!JourneyPlanner.valid(p))throw new IOException("Geçersiz yaya koordinatı");return p;}
 public static WalkGuide parse(String json,JourneyData.Station from,JourneyData.Station to)throws Exception{
  JSONObject root=new JSONObject(json);if(!"Ok".equals(root.optString("code")))throw new IOException("Yaya yolu bulunamadı");JSONObject route=root.getJSONArray("routes").getJSONObject(0);
  double distance=route.getDouble("distance"),seconds=route.getDouble("duration");if(!(distance>=0&&distance<=15000&&seconds>=0&&seconds<=21600))throw new IOException("Yaya süre sınırı");
  JSONArray coords=route.getJSONObject("geometry").getJSONArray("coordinates");if(coords.length()<2||coords.length()>4096)throw new IOException("Yaya geometri sınırı");
  WalkGuide g=new WalkGuide();for(int i=0;i<coords.length();i++)g.points.add(point(coords.getJSONArray(i)));
  if(JourneyPlanner.distance(g.points.get(0),from)>100||JourneyPlanner.distance(g.points.get(g.points.size()-1),to)>100)throw new IOException("Yaya uç noktaları eşleşmiyor");
  JSONArray steps=route.getJSONArray("legs").getJSONObject(0).getJSONArray("steps");if(steps.length()>256)throw new IOException("Yaya adım sınırı");
  for(int i=0;i<steps.length();i++){JSONObject step=steps.getJSONObject(i),m=step.getJSONObject("maneuver");g.turns.add(new WalkGuide.Turn(point(m.getJSONArray("location")),WalkGuide.instruction(m.optString("type"),m.optString("modifier"),step.optString("name"),m.optInt("exit",0))));}
  g.seconds=seconds;g.routed=true;g.prepare();return g;
 }
}
