package org.transittr;
import android.content.Context;
import android.os.SystemClock;
import java.net.*;
import java.util.*;
import java.io.*;
import org.json.*;
/** Explicit, cached OSM place lookup; no autocomplete or location upload. */
public final class OsmPlaces {
 private static final LinkedHashMap<String,ArrayList<JourneyData.Station>> cache=new LinkedHashMap<String,ArrayList<JourneyData.Station>>(16,.75f,true);
 private static long lastRequest;
 public static String endpoint(Context c){return c.getSharedPreferences("osm-places",0).getString("endpoint","");}
 public static void configure(Context c,String value)throws Exception{value=value.trim();if(value.length()>0){URI u=new URI(value);if(!"https".equalsIgnoreCase(u.getScheme())||u.getHost()==null||u.getUserInfo()!=null||u.getQuery()!=null||u.getFragment()!=null)throw new IOException("HTTPS arama adresi gerekli");String path=u.getPath();if(path==null||path.length()==0||path.equals("/"))value="https://"+u.getRawAuthority()+"/search";else if(!path.endsWith("/search")&&!path.endsWith("/search.php"))throw new IOException("Nominatim /search adresi gerekli");}c.getSharedPreferences("osm-places",0).edit().putString("endpoint",value).commit();}
 public static synchronized ArrayList<JourneyData.Station> search(Context c,String city,String query)throws Exception{
  String base=endpoint(c);if(base.length()==0)throw new IOException("Önce OSM arama sunucusunu yapılandır.");
  String q=(query+" "+city).trim();if(q.length()>160||query.trim().length()<2)throw new IOException("En az iki karakter yaz.");
  String key=base+"|"+q.toLowerCase(new Locale("tr","TR"));ArrayList<JourneyData.Station> old=cache.get(key);if(old!=null)return new ArrayList<JourneyData.Station>(old);
  long delay=1100-(SystemClock.elapsedRealtime()-lastRequest);if(delay>0)Thread.sleep(delay);lastRequest=SystemClock.elapsedRealtime();
  String url=base+"?format=jsonv2&countrycodes=tr&limit=8&accept-language=tr&q="+URLEncoder.encode(q,"UTF-8");
  JSONArray json=new JSONArray(new String(MapHttp.request(url,null,"",65536),"UTF-8"));ArrayList<JourneyData.Station> out=new ArrayList<JourneyData.Station>();
  for(int i=0;i<json.length()&&i<8;i++){JSONObject p=json.getJSONObject(i);JourneyData.Station s=new JourneyData.Station(p.optString("display_name"),Double.parseDouble(p.getString("lat")),Double.parseDouble(p.getString("lon")));if(JourneyPlanner.valid(s)&&s.name.length()>0)out.add(s);}
  cache.put(key,out);while(cache.size()>16)cache.remove(cache.keySet().iterator().next());return new ArrayList<JourneyData.Station>(out);
 }
}
