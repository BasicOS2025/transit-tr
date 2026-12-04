package org.transittr;
import java.io.*;import java.net.URLEncoder;import java.util.*;import org.json.*;
/** Foreground, opt-in foot-profile routing; an alternative is never certified as safe. */
public final class PedestrianClient {
 private static long lastRequest;
 public static synchronized WalkGuide fetch(JourneyData.Station from,JourneyData.Station to)throws Exception{
  if(!JourneyPlanner.valid(from)||!JourneyPlanner.valid(to)||JourneyPlanner.distance(from,to)>5000)throw new IOException("Yürüyüş mesafesi sınırı");
  long now=android.os.SystemClock.elapsedRealtime();if(lastRequest>0&&now-lastRequest<60000)throw new IOException("Yaya servisi yeniden sorgulama aralığı");
  lastRequest=now;
  // routed-foot is a pedestrian graph. OSRM's /driving/ is its protocol profile token on this host.
  String url=String.format(Locale.US,"https://routing.openstreetmap.de/routed-foot/route/v1/driving/%.5f,%.5f;%.5f,%.5f?overview=full&geometries=geojson&steps=true&alternatives=true",from.lon,from.lat,to.lon,to.lat);
  ArrayList<WalkGuide> choices=candidates(new String(MapHttp.request(url,null,"",524288),"UTF-8"),from,to);
  String evidence=null;
  try{String osmUrl=walkingEvidenceUrl(choices);if(osmUrl!=null)evidence=new String(MapHttp.request(osmUrl,null,"",262144),"UTF-8");}catch(Exception ignored){}
  WalkGuide guide=PedestrianEvidence.choose(choices,evidence);
  if(guide==null)throw new IOException("Yaya yolu bulunamadı");
  try{ElevationClient.enrich(guide);}catch(Exception ignored){}
  return guide;
 }
 /** One bounded map lookup for explicitly marked sidewalks, footpaths, crossings and steps. */
 private static String walkingEvidenceUrl(ArrayList<WalkGuide> guides)throws Exception{
  if(guides.isEmpty())return null;
  double south=100,north=-100,west=100,east=-100;
  for(WalkGuide g:guides)for(JourneyData.Station p:g.points){south=Math.min(south,p.lat);north=Math.max(north,p.lat);west=Math.min(west,p.lon);east=Math.max(east,p.lon);}
  if(south>north||west>east||north-south>.022||east-west>.022)return null;
  south-=.00025;north+=.00025;west-=.00025;east+=.00025;
  String box=String.format(Locale.US,"(%.5f,%.5f,%.5f,%.5f)",south,west,north,east);
  String query="[out:json][timeout:12];("
    +"way[\"highway\"~\"^(footway|pedestrian|path|steps|living_street)$\"]"+box+";"
    +"way[\"sidewalk\"~\"^(yes|both|left|right|separate)$\"]"+box+";"
    +"way[\"footway\"~\"^(sidewalk|crossing)$\"]"+box+";"
    +"node[\"highway\"=\"crossing\"]"+box+";"
    +"way[\"highway\"][\"wheelchair\"]"+box+";"
    +"node[\"kerb\"~\"^(raised|high|lowered|flush)$\"]"+box+";"
    +");out geom 220;";
  return "https://overpass.kumi.systems/api/interpreter?data="+URLEncoder.encode(query,"UTF-8");
 }
 private static JourneyData.Station point(JSONArray a)throws JSONException,IOException{
  JourneyData.Station p=new JourneyData.Station("",a.getDouble(1),a.getDouble(0));
  if(!JourneyPlanner.valid(p))throw new IOException("Geçersiz yaya koordinatı");return p;
 }
 private static WalkGuide route(JSONObject route,JourneyData.Station from,JourneyData.Station to)throws Exception{
  double distance=route.getDouble("distance"),seconds=route.getDouble("duration");
  if(!(distance>=0&&distance<=15000&&seconds>=0&&seconds<=21600))throw new IOException("Yaya süre sınırı");
  JSONArray coords=route.getJSONObject("geometry").getJSONArray("coordinates");
  if(coords.length()<2||coords.length()>4096)throw new IOException("Yaya geometri sınırı");
  WalkGuide g=new WalkGuide();for(int i=0;i<coords.length();i++)g.points.add(point(coords.getJSONArray(i)));
  if(JourneyPlanner.distance(g.points.get(0),from)>100||JourneyPlanner.distance(g.points.get(g.points.size()-1),to)>100)throw new IOException("Yaya uç noktaları eşleşmiyor");
  JSONArray steps=route.getJSONArray("legs").getJSONObject(0).getJSONArray("steps");
  if(steps.length()>256)throw new IOException("Yaya adım sınırı");
  for(int i=0;i<steps.length();i++){
   JSONObject step=steps.getJSONObject(i),m=step.getJSONObject("maneuver");
   if("ferry".equals(step.optString("mode"))||"train".equals(step.optString("mode")))throw new IOException("Yaya olmayan bağlantı");
   g.turns.add(new WalkGuide.Turn(point(m.getJSONArray("location")),WalkGuide.instruction(m.optString("type"),m.optString("modifier"),step.optString("name"),m.optInt("exit",0))));
  }
  g.seconds=seconds;g.routed=true;g.prepare();return g;
 }
 public static ArrayList<WalkGuide> candidates(String json,JourneyData.Station from,JourneyData.Station to)throws Exception{
  JSONObject root=new JSONObject(json);if(!"Ok".equals(root.optString("code")))throw new IOException("Yaya yolu bulunamadı");
  JSONArray routes=root.getJSONArray("routes");if(routes.length()==0||routes.length()>6)throw new IOException("Yaya güzergâh sayısı geçersiz");
  ArrayList<WalkGuide> result=new ArrayList<WalkGuide>();
  for(int i=0;i<routes.length()&&i<4;i++)try{result.add(route(routes.getJSONObject(i),from,to));}catch(Exception ignored){}
  if(result.isEmpty())throw new IOException("Geçerli yaya güzergâhı bulunamadı");
  return result;
 }
 /** Parsing is pure and offline: returns a valid foot-route without claiming sidewalk certainty. */
 public static WalkGuide parse(String json,JourneyData.Station from,JourneyData.Station to)throws Exception{
  return PedestrianEvidence.choose(candidates(json,from,to),null);
 }
}
