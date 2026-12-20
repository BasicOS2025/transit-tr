package org.transittr;
import android.content.Context;import android.os.SystemClock;import java.util.*;import java.net.URLEncoder;import java.io.IOException;import org.json.*;
/** On-demand place discovery. Only bounded in-memory results; no media or local database. */
public final class ExplorePlaces {
 public static boolean enabled(Context c){return c.getSharedPreferences("journey-experience",0).getBoolean("explore",true);}
 public static void enabled(Context c,boolean value){c.getSharedPreferences("journey-experience",0).edit().putBoolean("explore",value).commit();}
 public static final class Place{
  public JourneyData.Station station;public String name="",address="",category="",type="";public long id;public final LinkedHashMap<String,String> tags=new LinkedHashMap<String,String>();
  public String osmUrl(){return id>0&&type.length()>0?"https://www.openstreetmap.org/"+type+"/"+id:"https://www.openstreetmap.org/?mlat="+station.lat+"&mlon="+station.lon;}
 }
 private static long last;
 private static void throttle()throws InterruptedException{long delay=1500-(SystemClock.elapsedRealtime()-last);if(delay>0)Thread.sleep(delay);last=SystemClock.elapsedRealtime();}
 private static String safe(String s){s=s.trim();return s.length()>700?s.substring(0,700):s;}
 private static String first(JSONObject o,String a,String b){String s=o.optString(a,"");return s.length()>0?s:o.optString(b,"");}
 private static String type(String s){return "N".equalsIgnoreCase(s)||"node".equalsIgnoreCase(s)?"node":"W".equalsIgnoreCase(s)||"way".equalsIgnoreCase(s)?"way":"R".equalsIgnoreCase(s)||"relation".equalsIgnoreCase(s)?"relation":"";}
 private static String join(JSONObject p,String[] keys){StringBuilder b=new StringBuilder();for(String k:keys){String v=safe(p.optString(k,""));if(v.length()>0&&b.indexOf(v)<0){if(b.length()>0)b.append(", ");b.append(v);}}return b.toString();}
 public static synchronized ArrayList<Place> search(Context c,int city,String q)throws Exception{
  q=q.trim();if(q.length()<2||q.length()>120)throw new IOException("2–120 karakter gir.");CityRegistry.City area=CityRegistry.get(city);
  String base=OsmPlaces.endpoint(c);boolean photon=base.endsWith("/api")||base.endsWith("/api/");String query=URLEncoder.encode(q+" "+area.name,"UTF-8");
  String url=base+(photon?"?limit=12&bbox=25,35,45,43&lat="+area.lat+"&lon="+area.lon+"&q=":"?format=jsonv2&countrycodes=tr&addressdetails=1&extratags=1&limit=12&accept-language=tr&q=")+query;
  throttle();String raw=new String(MapHttp.request(url,null,"",196608),"UTF-8");JSONArray rows=photon?new JSONObject(raw).getJSONArray("features"):new JSONArray(raw);ArrayList<Place> out=new ArrayList<Place>();
  for(int i=0;i<rows.length()&&out.size()<12;i++)try{JSONObject row=rows.getJSONObject(i),p=photon?row.getJSONObject("properties"):row;Place x=new Place();double lat,lon;if(photon){JSONObject geom=row.getJSONObject("geometry");if(!"Point".equals(geom.optString("type")))continue;JSONArray xy=geom.getJSONArray("coordinates");lon=xy.getDouble(0);lat=xy.getDouble(1);x.address=join(p,new String[]{"street","housenumber","district","city","state"});x.category=safe(p.optString("osm_value",""));}else{lat=row.getDouble("lat");lon=row.getDouble("lon");x.address=safe(row.optString("display_name",""));x.category=safe(row.optString("type",""));copyTags(x,row.optJSONObject("extratags"));}
   x.name=safe(p.optString("name",""));if(x.name.length()==0)x.name=x.address;if(x.name.length()==0)continue;x.station=new JourneyData.Station(x.name,lat,lon);if(!JourneyPlanner.valid(x.station))continue;
   JourneyData.Station centre=new JourneyData.Station(area.name,area.lat,area.lon);if(JourneyPlanner.distance(x.station,centre)>75000)continue;
   x.type=type(p.optString("osm_type",""));x.id=p.optLong("osm_id",0);out.add(x);
  }catch(Exception ignored){}return out;
 }
 private static final String[] TAGS={"description","opening_hours","phone","contact:phone","website","contact:website","wheelchair","fee","cuisine","operator","addr:street","addr:housenumber","addr:city","internet_access","toilets","wikipedia","image","mapillary","shop"};
 private static void copyTags(Place x,JSONObject tags){if(tags==null)return;for(String key:TAGS){String v=safe(tags.optString(key,""));if(v.length()>0)x.tags.put(key,v);}}
 public static synchronized void details(Place place)throws Exception{
  if(place.id<=0||place.type.length()==0)return;throttle();String url="https://api.openstreetmap.org/api/0.6/"+place.type+"/"+place.id+".json";JSONObject root=new JSONObject(new String(MapHttp.request(url,null,"",262144),"UTF-8"));JSONArray elements=root.getJSONArray("elements");for(int i=0;i<elements.length();i++){JSONObject e=elements.getJSONObject(i);if(place.id==e.optLong("id",0)&&place.type.equals(e.optString("type"))) {copyTags(place,e.optJSONObject("tags"));return;}}
 }
 public static boolean isMall(Place p){String category=p.category==null?"":p.category.toLowerCase(java.util.Locale.US);String shop=p.tags.get("shop");return "mall".equalsIgnoreCase(shop)||"shopping_centre".equalsIgnoreCase(shop)||"mall".equals(category)||"shopping_centre".equals(category);}
 public static String detailsText(Place p){StringBuilder b=new StringBuilder();if(p.category.length()>0)b.append("Kategori: ").append(p.category).append("\n");if(p.address.length()>0)b.append("Adres: ").append(p.address).append("\n");String[] labels={"Açıklama","Çalışma saatleri (OSM kaydı)","Telefon","İletişim telefonu","Web sitesi","İletişim sitesi","Tekerlekli sandalye erişimi","Ücret","Mutfak","İşletmeci","Sokak","Kapı no","Şehir","İnternet","Tuvalet","Vikipedi","Fotoğraf kaynağı","Mapillary","Mağaza türü"};for(int i=0;i<TAGS.length;i++){String v=p.tags.get(TAGS[i]);if(v!=null)b.append(labels[i]).append(": ").append(v).append("\n");}if(p.tags.isEmpty())b.append("Ek ayrıntılar kaynakta bulunmayabilir.\n");return b.append("\n© OpenStreetMap katkıcıları · Bilgiler değişmiş olabilir; çalışma saatleri ve erişilebilirliği yerinde doğrula.").toString();}
}
