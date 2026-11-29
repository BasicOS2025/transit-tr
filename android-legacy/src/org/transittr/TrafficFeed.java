package org.transittr;
import android.content.Context;
import java.util.*;
import java.net.URL;
import org.json.*;
/** Optional licensed HTTPS city feed. No fabricated congestion and no device coordinates sent. */
public final class TrafficFeed implements JourneyPlanner.Costs {
 public static final class Segment {public JourneyData.Station a,b;public double ratio;public String from,to,line;}
 public final ArrayList<Segment> segments=new ArrayList<Segment>();public long observedAt;public String source="";
 private final HashMap<String,Double> factors=new HashMap<String,Double>();
 public static String endpoint(Context c){return c.getSharedPreferences("traffic-v1",0).getString("endpoint","");}
 public static void configure(Context c,String endpoint)throws Exception{endpoint=endpoint.trim();if(endpoint.length()>0){URL u=new URL(endpoint);if(!"https".equals(u.getProtocol())||u.getHost().length()==0||u.getUserInfo()!=null||u.getQuery()!=null||u.getRef()!=null)throw new IllegalArgumentException("HTTPS adresi gerekli");}c.getSharedPreferences("traffic-v1",0).edit().putString("endpoint",endpoint).commit();}
 public boolean fresh(){long age=System.currentTimeMillis()-observedAt;return age>=-30000&&age<=180000&&segments.size()>0;}
 private static String key(String line,String a,String b){return line+"\u001f"+a+"\u001f"+b;}
 public static TrafficFeed load(Context c,int city)throws Exception{
  String endpoint=endpoint(c);if(endpoint.length()==0)throw new IllegalStateException("Trafik kaynağı yapılandırılmadı");
  TrafficFeed feed=new TrafficFeed();JSONObject json=new JSONObject(new String(MapHttp.request(endpoint+"?city="+city,null,"",262144),"UTF-8"));
  if(json.getInt("city")!=city)throw new IllegalArgumentException("Şehir eşleşmiyor");feed.observedAt=json.getLong("observedAt");feed.source=json.getString("source").trim();if(feed.source.length()==0||feed.source.length()>100)throw new IllegalArgumentException("Kaynak belirtilmeli");
  JSONArray list=json.getJSONArray("segments");if(list.length()>2000)throw new IllegalArgumentException("Segment sınırı");for(int i=0;i<list.length();i++){JSONObject o=list.getJSONObject(i);Segment s=new Segment();s.a=new JourneyData.Station("",o.getDouble("lat1"),o.getDouble("lon1"));s.b=new JourneyData.Station("",o.getDouble("lat2"),o.getDouble("lon2"));s.ratio=o.getDouble("durationFactor");if(!JourneyPlanner.valid(s.a)||!JourneyPlanner.valid(s.b)||!(s.ratio>=1&&s.ratio<=8)||JourneyPlanner.distance(s.a,s.b)>5000)continue;s.line=o.optString("line");s.from=o.optString("fromStop");s.to=o.optString("toStop");feed.segments.add(s);if(s.line.length()>0&&s.from.length()>0&&s.to.length()>0)feed.factors.put(key(s.line,s.from,s.to),Double.valueOf(s.ratio));}
  if(!feed.fresh())throw new IllegalArgumentException("Güncel trafik verisi yok");return feed;
 }
 public boolean hasRoutingFactors(){return !factors.isEmpty();}
 public double wait(JourneyPlanner.Line line,JourneyData.Station stop,double at){return JourneyPlanner.DEFAULT_COSTS.wait(line,stop,at);}
 public double ride(JourneyPlanner.Line line,JourneyData.Station a,JourneyData.Station b){double base=JourneyPlanner.DEFAULT_COSTS.ride(line,a,b);if(line.rail)return base;Double factor=factors.get(key(line.code,a.code,b.code));return factor==null?base:base*factor.doubleValue();}
}
