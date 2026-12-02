package org.transittr;
import android.content.*;import java.io.*;import java.util.*;import java.util.zip.*;import java.security.*;import org.json.*;
/** Selected-city, bounded and validated catalogue snapshots. No download of other cities. */
final class CityCatalogOTA {
 private static final String BASE="https://api.github.com/repos/BasicOS2025/transit-tr/contents/data/catalog-ota/";
 private static final int PACKED=1048576,RAW=4194304;
 private static File file(Context c,int city){return new File(c.getFilesDir(),"catalog-ota-"+city+".gz");}
 private static byte[] read(InputStream in,int max)throws IOException{try{ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){if(out.size()+n>max)throw new IOException("Katalog boyut sınırı");out.write(buf,0,n);}return out.toByteArray();}finally{in.close();}}
 private static String hex(byte[] b){StringBuilder s=new StringBuilder();for(byte v:b)s.append(String.format(Locale.US,"%02x",v&255));return s.toString();}
 static JSONObject validate(byte[] data,int city)throws Exception{
  if(data.length==0||data.length>PACKED)throw new IOException("Katalog sıkıştırılmış boyut");
  JSONObject root=new JSONObject(new String(read(new GZIPInputStream(new ByteArrayInputStream(data)),RAW),"UTF-8"));
  if(root.getInt("schema")!=1||root.getInt("city")!=city)throw new IOException("Katalog kimliği");
  JSONArray routes=root.getJSONArray("routes"),stops=root.getJSONArray("stops");JSONObject links=root.getJSONObject("routeStops");
  if(routes.length()==0||routes.length()>4000||stops.length()==0||stops.length()>30000)throw new IOException("Katalog kapsamı");
  HashSet<String> ids=new HashSet<String>(),codes=new HashSet<String>();int edges=0;
  for(int i=0;i<stops.length();i++){JSONObject row=stops.getJSONObject(i);String id=row.getString("stopId");double lat=row.getDouble("lat"),lon=row.getDouble("lng");if(id.length()==0||id.length()>100||!ids.add(id)||row.getString("name").trim().length()==0||!(lat>=35&&lat<=43&&lon>=25&&lon<=45))throw new IOException("Durak kaydı");}
  for(int i=0;i<routes.length();i++){JSONObject row=routes.getJSONObject(i);String code=row.getString("displayRouteCode");if(code.length()==0||code.length()>100||!codes.add(code))throw new IOException("Hat kaydı");JSONArray variants=links.getJSONArray(code);if(variants.length()==0||variants.length()>128)throw new IOException("Hat yönü");for(int j=0;j<variants.length();j++){JSONArray seq=variants.getJSONArray(j);if(seq.length()<2||seq.length()>1000||(edges+=seq.length())>200000)throw new IOException("Hat dizisi");for(int k=0;k<seq.length();k++)if(!ids.contains(seq.getString(k)))throw new IOException("Eksik durak bağlantısı");}}
  if(links.length()!=codes.size())throw new IOException("Hat bağlantı sayısı");return root;
 }
 static JSONObject load(Context c,int city){try{return validate(read(new FileInputStream(file(c,city)),PACKED),city);}catch(Exception e){return null;}}
 static synchronized void refresh(Context c,int city){
  if(!NetworkCatalog.city(city))return;
  SharedPreferences prefs=c.getSharedPreferences("city-catalog-ota",0);long now=System.currentTimeMillis(),last=prefs.getLong("attempt:"+city,0);
  if(now>=last&&now-last<86400000L)return;prefs.edit().putLong("attempt:"+city,now).commit();
  File tmp=new File(c.getFilesDir(),"catalog-ota-"+city+".tmp");
  try{
   String name="city-"+city+".json.gz";JSONObject manifest=new JSONObject(new String(MapHttp.request(BASE+name+".sha256",null,"",8192),"UTF-8"));
   String hash=new String(android.util.Base64.decode(manifest.getString("content"),android.util.Base64.DEFAULT),"UTF-8").trim().toLowerCase(Locale.US);
   if(!hash.matches("[0-9a-f]{64}")||!("data/catalog-ota/"+name+".sha256").equals(manifest.getString("path")))throw new IOException("Katalog manifesti");
   byte[] raw=MapHttp.request("https://raw.githubusercontent.com/BasicOS2025/transit-tr/main/data/catalog-ota/"+name,null,"",PACKED);
   if(!hash.equals(hex(MessageDigest.getInstance("SHA-256").digest(raw))))throw new IOException("Katalog özeti");
   JSONObject next=validate(raw,city),old=load(c,city);
   if(old!=null&&(next.getJSONArray("routes").length()<old.getJSONArray("routes").length()||next.getJSONArray("stops").length()<old.getJSONArray("stops").length()))throw new IOException("Katalog kapsamı geriledi");
   FileOutputStream out=new FileOutputStream(tmp);try{out.write(raw);out.getFD().sync();}finally{out.close();}
   if(!tmp.renameTo(file(c,city)))throw new IOException("Katalog kaydı");
   File[] files=c.getFilesDir().listFiles();if(files!=null)for(File f:files)if(f.getName().matches("catalog-ota-[0-9]+\\.gz")&&!f.equals(file(c,city)))f.delete();
  }catch(Exception ignored){}finally{tmp.delete();}
 }
 static void network(Context c,int city,JourneyPlanner.Network net)throws IOException{
  refresh(c,city);JSONObject root=load(c,city);if(root==null)throw new IOException("Doğrulanmış şehir kataloğu yok");
  try{JSONArray stops=root.getJSONArray("stops"),routes=root.getJSONArray("routes");JSONObject links=root.getJSONObject("routeStops");HashMap<String,Integer> ids=new HashMap<String,Integer>();
   for(int i=0;i<stops.length();i++){JSONObject st=stops.getJSONObject(i);String code=st.getString("stopId");int id=i+1;ids.put(code,Integer.valueOf(id));net.stop(id,st.getString("name"),code,st.getDouble("lat"),st.getDouble("lng"));}
   for(int i=0;i<routes.length();i++){JSONObject row=routes.getJSONObject(i);String code=row.getString("displayRouteCode");JSONArray variants=links.getJSONArray(code);for(int j=0;j<variants.length();j++){JSONArray seq=variants.getJSONArray(j);int[] a=new int[seq.length()];for(int k=0;k<a.length;k++)a[k]=ids.get(seq.getString(k)).intValue();net.line(code,row.optString("name",code),false,a);}}
  }catch(JSONException e){throw new IOException("Şehir rota dizisi");}
 }
}
