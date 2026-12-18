package org.transittr;
import java.io.*;import java.util.*;import android.content.Context;
/** Bounded GTFS-RT protobuf reader, using explicit operator-provided HTTPS feeds. */
final class GtfsRealtime {
 static final class P {
  final byte[] b;int i,end;P(byte[] b){this(b,0,b.length);}P(byte[] b,int i,int end){this.b=b;this.i=i;this.end=end;}
  long v()throws IOException{long x=0;for(int n=0;n<10;n++){if(i>=end)throw new IOException("truncated protobuf");int c=b[i++]&255;x|=(long)(c&127)<<(7*n);if((c&128)==0)return x;}throw new IOException("varint");}
  P msg()throws IOException{long n=v();if(n<0||n>end-i)throw new IOException("length");P p=new P(b,i,i+(int)n);i+=(int)n;return p;}
  String str()throws IOException{P p=msg();if(p.end-p.i>1024)throw new IOException("string");return new String(b,p.i,p.end-p.i,"UTF-8");}
  float fl()throws IOException{if(end-i<4)throw new IOException("float");int x=(b[i]&255)|((b[i+1]&255)<<8)|((b[i+2]&255)<<16)|((b[i+3]&255)<<24);i+=4;return Float.intBitsToFloat(x);}
  void skip(int w)throws IOException{if(w==0)v();else if(w==2)msg();else if(w==5){if(end-i<4)throw new IOException("fixed32");i+=4;}else if(w==1){if(end-i<8)throw new IOException("fixed64");i+=8;}else throw new IOException("wire");}
 }
 static final class Trip {String route="",id="";int direction=-1,relationship=0;}
 static Trip trip(P p)throws IOException{Trip t=new Trip();while(p.i<p.end){int k=(int)p.v();if(k==10)t.id=p.str();else if(k==42)t.route=p.str();else if(k==48)t.direction=(int)p.v();else if(k==32)t.relationship=(int)p.v();else p.skip(k&7);}return t;}
 static String vehicle(P p)throws IOException{String id="";while(p.i<p.end){int k=(int)p.v();if(k==10)id=p.str();else p.skip(k&7);}return id;}
 static long event(P p)throws IOException{long at=-1;while(p.i<p.end){int k=(int)p.v();if(k==16)at=p.v();else p.skip(k&7);}return at;}
 static final class Stop {String id="";long at=-1;int rel=0;}
 static Stop stop(P p)throws IOException{Stop s=new Stop();while(p.i<p.end){int k=(int)p.v();if(k==18)s.at=event(p.msg());else if(k==26){long d=event(p.msg());if(s.at<0)s.at=d;}else if(k==34)s.id=p.str();else if(k==40)s.rel=(int)p.v();else p.skip(k&7);}return s;}
 static final class Update {Trip trip=new Trip();String id="";long at;ArrayList<Stop> stops=new ArrayList<Stop>();}
 static Update update(P p)throws IOException{Update u=new Update();while(p.i<p.end){int k=(int)p.v();if(k==10)u.trip=trip(p.msg());else if(k==18){if(u.stops.size()>=1000)throw new IOException("stop updates");u.stops.add(stop(p.msg()));}else if(k==26)u.id=vehicle(p.msg());else if(k==32)u.at=p.v();else p.skip(k&7);}return u;}
 static JourneyData.Vehicle position(P p,long now)throws IOException{JourneyData.Vehicle v=new JourneyData.Vehicle();Trip t=new Trip();String id="";long at=0;while(p.i<p.end){int k=(int)p.v();if(k==10)t=trip(p.msg());else if(k==18){P q=p.msg();while(q.i<q.end){int a=(int)q.v();if(a==13)v.lat=q.fl();else if(a==21)v.lon=q.fl();else if(a==45)v.sourceSpeedKmh=q.fl()*3.6;else q.skip(a&7);}}else if(k==40)at=p.v();else if(k==66)id=vehicle(p.msg());else p.skip(k&7);}
 if((t.relationship==3||t.relationship==7)||id.length()==0||t.route.length()==0||!v.hasPosition()||at<=0||at>now/1000||now/1000-at>180)return null;v.id="gtfs:"+id;v.line=t.route;v.routeCode=t.route;v.observedAt=at*1000;return v;}
 static JourneyData.Snapshot parse(byte[] data,String stop,String line,long now)throws IOException{
  if(data.length>4194304)throw new IOException("feed limit");P p=new P(data);long stamp=0;boolean differential=false;ArrayList<P> entities=new ArrayList<P>();
  while(p.i<p.end){int k=(int)p.v();if(k==10){P h=p.msg();while(h.i<h.end){int a=(int)h.v();if(a==24)stamp=h.v();else if(a==16)differential=h.v()!=0;else h.skip(a&7);}}else if(k==18){if(entities.size()>=10000)throw new IOException("entity limit");entities.add(p.msg());}else p.skip(k&7);}
  if(differential||stamp<=0||stamp>now/1000+5||now/1000-stamp>180)throw new IOException("stale or differential GTFS-RT");
  JourneyData.Snapshot s=new JourneyData.Snapshot();s.source="GTFS-Realtime";s.sourceAgeSeconds=(int)Math.max(0,now/1000-stamp);s.separateMapRows=true;HashSet<String> seen=new HashSet<String>();
  for(P e:entities){Update u=null;JourneyData.Vehicle v=null;boolean deleted=false;while(e.i<e.end){int k=(int)e.v();if(k==16)deleted=e.v()!=0;else if(k==26)u=update(e.msg());else if(k==34)v=position(e.msg(),now);else e.skip(k&7);}if(deleted)continue;
   if(v!=null&&seen.add(v.id)){if(s.mapRows.size()>=4000)throw new IOException("fleet limit");s.mapRows.add(v);}
   if(u==null||(u.trip.relationship==3||u.trip.relationship==7)||u.trip.route.length()==0||u.id.length()==0||u.at<=0||u.at>now/1000+5||now/1000-u.at>180||line.length()>0&&!line.equals(u.trip.route))continue;
   for(Stop st:u.stops){if(s.rows.size()>=500)break;if(!stop.equals(st.id)||st.rel!=0||st.at<now/1000||st.at-now/1000>=86400)continue;JourneyData.Vehicle a=new JourneyData.Vehicle();a.id="gtfs:"+u.id;a.line=u.trip.route;a.routeCode=u.trip.route;a.arrivalStop=stop;a.etaIsStopArrival=true;a.etaSeconds=st.at-now/1000;a.eta=((a.etaSeconds+59)/60)+" dk";a.signalAgeSeconds=(int)Math.max(0,now/1000-u.at);s.rows.add(a);if(s.rows.size()>=500)break;}
  }return s;
 }
 static String endpoint(Context c,int city){return c.getSharedPreferences("gtfs-rt",0).getString("feed:"+city,"");}
 static void configure(Context c,int city,String url){if(url.length()>0&&(!url.startsWith("https://")||url.length()>500||url.contains("@")||url.contains("#")))throw new IllegalArgumentException("HTTPS feed gerekli");c.getSharedPreferences("gtfs-rt",0).edit().putString("feed:"+city,url).commit();}
 static boolean usableStop(Context c,int city,String stop,String line){return endpoint(c,city).length()>0&&stop!=null&&stop.length()>0&&stop.length()<=128&&line!=null&&line.length()>0&&line.length()<=128;}
 private static String lastUrl="";private static byte[] cached;private static long cachedAt;
 static synchronized JourneyData.Snapshot fetch(Context c,int city,String stop,String line)throws IOException{String url=endpoint(c,city);if(url.length()==0)throw new IOException("GTFS-RT feed yok");long now=System.currentTimeMillis();if(cached==null||!url.equals(lastUrl)||now-cachedAt>=20000||now<cachedAt){cached=MapHttp.request(url,null,"",4194304);cachedAt=System.currentTimeMillis();lastUrl=url;}return parse(cached,stop,line,System.currentTimeMillis());}
}
