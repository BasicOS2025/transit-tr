package org.transittr;
import java.io.*;import java.net.URLEncoder;import java.util.*;import org.json.*;
/**
 * Explicit, on-demand lookup for tagged stop amenities only.
 * Absence of a volunteered OSM tag never proves that an amenity is absent.
 */
public final class StopAmenities {
 private StopAmenities(){}
 public static final class Result {
  public boolean shelter,bench,lit;
  public int mappedItems;public String source="";
  public String label(){
   if(mappedItems==0)return "Bu durak çevresi için haritada konfor kaydı bulunamadı. Bu, özelliklerin olmadığı anlamına gelmez.";
   StringBuilder b=new StringBuilder("Haritada işaretlenenler: ");
   boolean any=false;
   if(shelter){b.append("Kapalı bekleme alanı");any=true;}
   if(bench){if(any)b.append(" · ");b.append("Oturak");any=true;}
   if(lit){if(any)b.append(" · ");b.append("Aydınlatma");any=true;}
   if(!any)b.append("Durak çevresinde konfor bilgisi verilmemiş");
   b.append(". Kayıtlar güncelliği ve gerçek durumu garanti etmez.");
   return b.toString();
  }
 }
 public static Result parse(String json,JourneyData.Station stop)throws Exception {
  if(!JourneyPlanner.valid(stop))throw new IOException("Durak konumu bilinmiyor");
  JSONArray elements=new JSONObject(json).getJSONArray("elements");
  if(elements.length()>200)throw new IOException("Çok fazla harita kaydı");
  Result result=new Result();result.source="OpenStreetMap";
  for(int i=0;i<elements.length();i++){
   JSONObject el=elements.optJSONObject(i);if(el==null)continue;JSONObject tags=el.optJSONObject("tags");if(tags==null)continue;
   double lat=el.optDouble("lat",Double.NaN),lon=el.optDouble("lon",Double.NaN);
   if(Double.isNaN(lat)||Double.isNaN(lon)){JSONObject center=el.optJSONObject("center");if(center!=null){lat=center.optDouble("lat",Double.NaN);lon=center.optDouble("lon",Double.NaN);}}
   JourneyData.Station point=new JourneyData.Station("",lat,lon);
   if(!JourneyPlanner.valid(point)||JourneyPlanner.distance(point,stop)>90)continue;
   String highway=tags.optString("highway",""),amenity=tags.optString("amenity","");
   if(!("bus_stop".equals(highway)||"shelter".equals(amenity)||"bench".equals(amenity)
     ||"platform".equals(tags.optString("public_transport",""))))continue;
   result.mappedItems++;
   if("yes".equals(tags.optString("shelter",""))||"shelter".equals(amenity))result.shelter=true;
   if("yes".equals(tags.optString("bench",""))||"bench".equals(amenity))result.bench=true;
   if("yes".equals(tags.optString("lit","")))result.lit=true;
  }
  return result;
 }
 public static Result fetch(JourneyData.Station stop)throws Exception {
  if(!JourneyPlanner.valid(stop))throw new IOException("Durak koordinatı doğrulanamadı");
  String query=String.format(Locale.US,
    "[out:json][timeout:12];(node[\"highway\"=\"bus_stop\"](around:85,%.6f,%.6f);node[\"amenity\"~\"^(bench|shelter)$\"](around:85,%.6f,%.6f);node[\"public_transport\"=\"platform\"](around:85,%.6f,%.6f);way[\"amenity\"=\"shelter\"](around:85,%.6f,%.6f););out center 100;",
    stop.lat,stop.lon,stop.lat,stop.lon,stop.lat,stop.lon,stop.lat,stop.lon);
  String address="https://overpass.kumi.systems/api/interpreter?data="+URLEncoder.encode(query,"UTF-8");
  return parse(new String(MapHttp.request(address,null,"",98304),"UTF-8"),stop);
 }
}
