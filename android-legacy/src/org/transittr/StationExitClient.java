package org.transittr;
import java.io.*;
import java.net.URLEncoder;
import java.util.*;
import org.json.*;
/** Optional on-demand OSM exit lookup: unverified volunteer map data, no accessibility claim. */
public final class StationExitClient {
 private StationExitClient(){}
 public static final class Exit {public final String name;public final double lat,lon,meters;Exit(String n,double a,double b,double m){name=n;lat=a;lon=b;meters=m;}}
 public static ArrayList<Exit> fetch(JourneyData.Station station)throws Exception{
  if(!JourneyPlanner.valid(station))throw new IOException("İstasyon koordinatı gerekli");
  String q=String.format(Locale.US,"[out:json][timeout:12];node[\"railway\"=\"subway_entrance\"](around:350,%.6f,%.6f);out body 60;",station.lat,station.lon);
  String url="https://overpass.kumi.systems/api/interpreter?data="+URLEncoder.encode(q,"UTF-8");
  byte[] body=MapHttp.request(url,null,"",98304);
  return parse(new String(body,"UTF-8"),station);
 }
 public static ArrayList<Exit> parse(String json,JourneyData.Station station)throws JSONException{
  ArrayList<Exit> out=new ArrayList<Exit>();if(!JourneyPlanner.valid(station))return out;
  JSONArray rows=new JSONObject(json).getJSONArray("elements");if(rows.length()>200)return out;
  HashSet<String> seen=new HashSet<String>();
  for(int i=0;i<rows.length();i++){JSONObject item=rows.optJSONObject(i);if(item==null||!"node".equals(item.optString("type")))continue;
   JSONObject tags=item.optJSONObject("tags");if(tags==null||!"subway_entrance".equals(tags.optString("railway")))continue;
   JourneyData.Station s=new JourneyData.Station("",item.optDouble("lat"),item.optDouble("lon"));if(!JourneyPlanner.valid(s))continue;double meters=JourneyPlanner.distance(station,s);if(meters>350)continue;
   String key=String.valueOf(item.optLong("id"));if(!seen.add(key))continue;
   String name=tags.optString("name","");String ref=tags.optString("ref","");if(name.length()==0)name=ref.length()>0?"Çıkış "+ref:"OSM istasyon çıkışı";
   if(name.length()>90)name=name.substring(0,90);out.add(new Exit(name,s.lat,s.lon,meters));
  }
  Collections.sort(out,new Comparator<Exit>(){public int compare(Exit a,Exit b){return Double.compare(a.meters,b.meters);}});
  if(out.size()>12)return new ArrayList<Exit>(out.subList(0,12));return out;
 }
}
