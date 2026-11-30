package org.transittr;
import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;
import java.io.*;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.*;
import org.json.*;
/** Optional first-party weekly data update, separate from APK OTA. Never sends device coordinates. */
public final class WeeklyTraffic {
 private static final String URL="https://api.github.com/repos/BasicOS2025/transit-tr/contents/data/traffic/ankara-weekly.json?ref=main",PREF="weekly-traffic-v1";
 private static final int MAX=196608,MAX_ENVELOPE=270000,MAX_API=420000;
 private static boolean busy;
 public interface Result {void done(String message);}
 private final HashMap<Long,Integer> cells=new HashMap<Long,Integer>();private final ArrayList<Cell> display=new ArrayList<Cell>();private long start,end;private String day;
 public static final class Cell {public final int period,direction,windows;public final double lat,lon,kmh;Cell(int t,int y,int x,int d,int v,int n){period=t;lat=(y+.5)/400;lon=(x+.5)/400;direction=d;kmh=v/10.0;windows=n;}}
 public List<Cell> displayCells(){return Collections.unmodifiableList(display);}
 public boolean validAt(long at){return at>=start+86400000L&&at<end;}
 public String measurementDay(){return day;}
 public static int periodAt(long at){int h=calendar(at).get(Calendar.HOUR_OF_DAY);return h<6?-1:h<12?0:h<18?1:2;}
 public static String periodName(int p){return p==0?"06–12":p==1?"12–18":p==2?"18–24":"00–06 · ölçüm yok";}
 private static long key(int period,int lat,int lon,int dir){return (((long)period*20000+lat)*20000+lon)*8+dir;}
 private static Calendar calendar(long at){Calendar c=Calendar.getInstance(TimeZone.getTimeZone("GMT+03:00"));c.setTimeInMillis(at);return c;}
 private static long date(String day)throws Exception{if(!day.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}"))throw new IOException("date");SimpleDateFormat f=new SimpleDateFormat("yyyy-MM-dd",Locale.US);f.setLenient(false);f.setTimeZone(TimeZone.getTimeZone("GMT+03:00"));return f.parse(day).getTime();}
 private static String sha(byte[] data)throws Exception{StringBuilder s=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(data)){int v=b&255;if(v<16)s.append('0');s.append(Integer.toHexString(v));}return s.toString();}
 private static WeeklyTraffic parse(byte[] envelope,long now,boolean fresh)throws Exception{
  if(envelope.length>MAX_ENVELOPE)throw new IOException("index limit");JSONObject outer=new JSONObject(new String(envelope,"UTF-8"));byte[] data=Base64.decode(outer.getString("payload"),Base64.DEFAULT);if(data.length>MAX||!sha(data).equals(outer.getString("sha256")))throw new IOException("index SHA-256");JSONObject p=new JSONObject(new String(data,"UTF-8"));if(p.getInt("schema")!=1||p.getInt("city")!=0)throw new IOException("index schema");
  WeeklyTraffic w=new WeeklyTraffic();w.day=p.getString("day");w.start=date(w.day);w.end=w.start+8*86400000L;if(calendar(w.start).get(Calendar.DAY_OF_WEEK)!=Calendar.WEDNESDAY||w.start+86400000L>now||(fresh&&now>=w.end))throw new IOException("index date");
  JSONArray rows=p.getJSONArray("cells");if(rows.length()==0||rows.length()>4096)throw new IOException("cell count");for(int i=0;i<rows.length();i++){JSONArray a=rows.getJSONArray(i);if(a.length()!=6)throw new IOException("cell shape");int t=a.getInt(0),y=a.getInt(1),x=a.getInt(2),d=a.getInt(3),v=a.getInt(4),n=a.getInt(5);if(t<0||t>2||y<15600||y>16400||x<12400||x>13800||d<0||d>7||v<50||v>1000||n<3||n>24)throw new IOException("cell value");if(w.cells.put(Long.valueOf(key(t,y,x,d)),Integer.valueOf(v))!=null)throw new IOException("duplicate");w.display.add(new Cell(t,y,x,d,v,n));}return w;
 }
 private static File file(Context c){return new File(c.getFilesDir(),"ankara-weekly-traffic.json");}
 private static byte[] read(File f)throws Exception{if(!f.isFile()||f.length()<=0||f.length()>MAX_ENVELOPE)throw new IOException("no index");byte[] b=new byte[(int)f.length()];DataInputStream in=new DataInputStream(new FileInputStream(f));try{in.readFully(b);if(in.read()!=-1)throw new IOException("size");}finally{in.close();}return b;}
 public static WeeklyTraffic load(Context c){try{return parse(read(file(c)),System.currentTimeMillis(),true);}catch(Exception e){return null;}}
 public static String status(Context c){try{WeeklyTraffic w=parse(read(file(c)),System.currentTimeMillis(),false);return "Ölçüm: "+w.day+" · "+w.cells.size()+" bölge/yön kaydı"+(System.currentTimeMillis()>=w.end?" · süresi doldu":" · tarihsel tahmin");}catch(Exception e){return "Haftalık Ankara verisi henüz yok.";}}
 public static boolean automatic(Context c){return c.getSharedPreferences(PREF,0).getBoolean("automatic",true);}
 public static void automatic(Context c,boolean enabled){c.getSharedPreferences(PREF,0).edit().putBoolean("automatic",enabled).commit();}
 public static synchronized void check(Context context,boolean manual,final Result result){
  final Context c=context.getApplicationContext();final SharedPreferences prefs=c.getSharedPreferences(PREF,0);long now=System.currentTimeMillis(),last=prefs.getLong("attempt",0);
  if(busy||(!manual&&!automatic(c))||(now>=last&&now-last<(manual?60000:21600000))){if(manual&&result!=null)result.done("Kontrol kısa süre önce yapıldı veya devam ediyor.");return;}
  busy=true;prefs.edit().putLong("attempt",now).commit();new Thread(new Runnable(){public void run(){String message;File temp=new File(c.getFilesDir(),"ankara-weekly-traffic.tmp");try{
   JSONObject meta=new JSONObject(new String(MapHttp.request(URL,null,"",MAX_API),"UTF-8"));if(!"base64".equals(meta.getString("encoding"))||meta.getInt("size")>MAX_ENVELOPE||!"data/traffic/ankara-weekly.json".equals(meta.getString("path")))throw new IOException("source");byte[] raw=Base64.decode(meta.getString("content"),Base64.DEFAULT);if(raw.length!=meta.getInt("size"))throw new IOException("size");WeeklyTraffic next=parse(raw,System.currentTimeMillis(),true);WeeklyTraffic old=null;try{old=parse(read(file(c)),System.currentTimeMillis(),false);}catch(Exception ignored){}if(old!=null&&next.start<=old.start){message="Haftalık trafik verisi zaten güncel.";}else{FileOutputStream out=new FileOutputStream(temp);try{out.write(raw);out.getFD().sync();}finally{out.close();}if(!temp.renameTo(file(c)))throw new IOException("replace");message="Haftalık trafik verisi güncellendi · "+next.day;}
   }catch(Exception e){message="Yeni doğrulanmış haftalık veri alınamadı. Geçerli yerel veri korunuyor.";}finally{temp.delete();synchronized(WeeklyTraffic.class){busy=false;}}if(result!=null)result.done(message);}},"TransitWeeklyTraffic").start();
 }
 public boolean adjust(JourneyPlanner.Plan p,long at){if(at<start+86400000L||at>=end)return false;int hour=calendar(at).get(Calendar.HOUR_OF_DAY);if(hour<6)return false;int period=hour<12?0:hour<18?1:2;double extra=0;boolean matched=false;for(JourneyPlanner.Leg leg:p.legs){if(leg.rail)continue;double delta=0;for(int i=1;i<leg.stops.size();i++){JourneyData.Station a=leg.stops.get(i-1),b=leg.stops.get(i);double m=JourneyPlanner.distance(a,b);if(m<60||m>1000)continue;double y=b.lat-a.lat,x=(b.lon-a.lon)*Math.cos((a.lat+b.lat)*Math.PI/360);int dir=(int)((Math.toDegrees(Math.atan2(x,y))+382.5)%360/45);Integer speed=cells.get(Long.valueOf(key(period,(int)Math.floor((a.lat+b.lat)*200),(int)Math.floor((a.lon+b.lon)*200),dir)));if(speed==null)continue;double normal=m/4+20,measured=m/(speed.intValue()/36.0)+20;delta+=Math.max(normal*.7,Math.min(normal*3,(normal+measured)/2))-normal;matched=true;}leg.rideSeconds=Math.max(0,leg.rideSeconds+delta);extra+=delta;}p.rideSeconds+=extra;p.seconds+=extra;p.historicalTraffic=matched;return matched;}
}
