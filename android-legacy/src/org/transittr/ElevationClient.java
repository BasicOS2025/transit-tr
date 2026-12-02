package org.transittr;
import java.io.*;import java.util.*;import org.json.*;
/** Opt-in sampling of a rough 90 m terrain model along the downloaded pedestrian route. */
public final class ElevationClient {
 private ElevationClient(){}
 public static void enrich(WalkGuide guide)throws Exception{
  if(guide==null||!guide.routed||guide.points.size()<2||guide.points.size()>4096)return;
  ArrayList<JourneyData.Station> points=guide.points;double[] cumulative=new double[points.size()];for(int i=1;i<points.size();i++)cumulative[i]=cumulative[i-1]+JourneyPlanner.distance(points.get(i-1),points.get(i));
  double total=cumulative[cumulative.length-1];if(total<150||total>6000)return;
  int count=Math.min(10,Math.max(3,(int)(total/200)+2));double[] distances=new double[count];StringBuilder lat=new StringBuilder(),lon=new StringBuilder();int segment=1;
  for(int i=0;i<count;i++){double along=total*i/(count-1);distances[i]=along;while(segment<cumulative.length-1&&cumulative[segment]<along)segment++;
   double begin=cumulative[segment-1],length=cumulative[segment]-begin,t=length>0?Math.max(0,Math.min(1,(along-begin)/length)):0;
   JourneyData.Station a=points.get(segment-1),b=points.get(segment);
   double y=a.lat+(b.lat-a.lat)*t,x=a.lon+(b.lon-a.lon)*t;
   if(lat.length()>0){lat.append(',');lon.append(',');}lat.append(String.format(Locale.US,"%.5f",y));lon.append(String.format(Locale.US,"%.5f",x));
  }
  String url="https://api.open-meteo.com/v1/elevation?latitude="+lat+"&longitude="+lon;
  JSONObject data=new JSONObject(new String(MapHttp.request(url,null,"",16384),"UTF-8"));JSONArray values=data.getJSONArray("elevation");if(values.length()!=count)return;
  double[] meters=new double[count];for(int i=0;i<count;i++)meters[i]=values.getDouble(i);
  ElevationSample.Summary estimate=ElevationSample.calculate(meters,distances);
  if(estimate!=null)guide.terrainSummary=estimate.label();
 }
}
