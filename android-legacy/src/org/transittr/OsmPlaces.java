package org.transittr;
import android.content.Context;
import android.os.SystemClock;
import java.net.*;
import java.util.*;
import java.io.*;
import org.json.*;
/** Explicit OSM search, bounded process cache. City bias is public; device GPS is not sent. */
public final class OsmPlaces {
 public static final String DEFAULT="https://photon.komoot.io/api/";
 private static final LinkedHashMap<String,ArrayList<JourneyData.Station>> cache=new LinkedHashMap<String,ArrayList<JourneyData.Station>>(16,.75f,true);
 private static long lastRequest;
 public static String endpoint(Context c){String v=c.getSharedPreferences("osm-places",0).getString("endpoint",DEFAULT);return v.length()==0?DEFAULT:v;}
 public static void configure(Context c,String value)throws Exception{value=value.trim();if(value.length()==0)value=DEFAULT;URI u=new URI(value);if(!"https".equalsIgnoreCase(u.getScheme())||u.getHost()==null||u.getUserInfo()!=null||u.getQuery()!=null||u.getFragment()!=null)throw new IOException("HTTPS arama adresi gerekli");
  String path=u.getPath();if(path==null||path.length()==0||path.equals("/"))value="https://"+u.getRawAuthority()+("nominatim.openstreetmap.org".equalsIgnoreCase(u.getHost())?"/search":"/api/");else if(!path.endsWith("/search")&&!path.endsWith("/search.php")&&!path.endsWith("/api")&&!path.endsWith("/api/"))throw new IOException("Photon /api veya Nominatim /search adresi gerekli");
  c.getSharedPreferences("osm-places",0).edit().putString("endpoint",value).commit();}
 private static boolean photon(String base){return base.endsWith("/api")||base.endsWith("/api/");}
 private static String label(JSONObject p){StringBuilder b=new StringBuilder();String[] keys={"name","street","housenumber","district","city","state"};for(String k:keys){String value=p.optString(k,"");if(value.length()>0&&b.indexOf(value)<0){if(b.length()>0)b.append(", ");b.append(value);}}return b.toString();}
 public static synchronized ArrayList<JourneyData.Station> search(Context c,String city,String query)throws Exception{
  String base=endpoint(c),q=(query+" "+city).trim();if(q.length()>160||query.trim().length()<2)throw new IOException("En az iki karakter yaz.");
  String key=base+"|"+q.toLowerCase(new Locale("tr","TR"));ArrayList<JourneyData.Station> old=cache.get(key);if(old!=null)return new ArrayList<JourneyData.Station>(old);
  long delay=1500-(SystemClock.elapsedRealtime()-lastRequest);if(delay>0)Thread.sleep(delay);lastRequest=SystemClock.elapsedRealtime();
  boolean ph=photon(base);String url=base+(ph?"?limit=8&bbox=25,35,45,43&q=":"?format=jsonv2&countrycodes=tr&limit=8&accept-language=tr&q=")+URLEncoder.encode(q,"UTF-8");
  if(ph)for(CityRegistry.City entry:CityRegistry.ALL)if(city.equals(entry.name)){url+="&lat="+entry.lat+"&lon="+entry.lon;break;}
  String raw=new String(MapHttp.request(url,null,"",131072),"UTF-8");JSONArray json=ph?new JSONObject(raw).getJSONArray("features"):new JSONArray(raw);ArrayList<JourneyData.Station> out=new ArrayList<JourneyData.Station>();
  for(int i=0;i<json.length()&&i<8;i++){try{JSONObject p=json.getJSONObject(i);JourneyData.Station s;if(ph){JSONObject props=p.getJSONObject("properties"),geom=p.getJSONObject("geometry");if(!"Point".equals(geom.optString("type")))continue;String country=props.optString("countrycode","");if(country.length()>0&&!"TR".equalsIgnoreCase(country))continue;JSONArray xy=geom.getJSONArray("coordinates");s=new JourneyData.Station(label(props),xy.getDouble(1),xy.getDouble(0));}else s=new JourneyData.Station(p.optString("display_name"),Double.parseDouble(p.getString("lat")),Double.parseDouble(p.getString("lon")));if(JourneyPlanner.valid(s)&&s.name.length()>0)out.add(s);}catch(Exception ignored){}}
  cache.put(key,out);while(cache.size()>16)cache.remove(cache.keySet().iterator().next());return new ArrayList<JourneyData.Station>(out);
 }
}
