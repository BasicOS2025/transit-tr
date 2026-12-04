package org.transittr;
import java.util.*;import org.json.*;
/**
 * Bounded OSM evidence comparison, not a certification of accessible or safe pavement.
 * Never infer a sidewalk or crossing solely from closeness to a roadway.
 */
public final class PedestrianEvidence {
 private PedestrianEvidence(){}
 private static final class Feature {
  final ArrayList<JourneyData.Station> geometry=new ArrayList<JourneyData.Station>();
  boolean walking,stairs,crossing,prohibited,accessible,barrier,steep;
 }
 private static boolean one(String s,String... choices){for(String c:choices)if(c.equals(s))return true;return false;}
 static ArrayList<Feature> parse(String json)throws JSONException {
  ArrayList<Feature> found=new ArrayList<Feature>();
  JSONArray rows=new JSONObject(json).getJSONArray("elements");
  if(rows.length()>400)throw new JSONException("Too many mapped ways");
  for(int i=0;i<rows.length();i++){
   JSONObject e=rows.optJSONObject(i);if(e==null)continue;
   JSONObject tags=e.optJSONObject("tags");if(tags==null)continue;
   String highway=tags.optString("highway",""),footway=tags.optString("footway",""),sidewalk=tags.optString("sidewalk","");
   Feature f=new Feature();
   f.walking=one(highway,"footway","pedestrian","path","living_street")||one(footway,"sidewalk","crossing")||one(sidewalk,"yes","both","left","right","separate");
   f.stairs="steps".equals(highway);f.crossing="crossing".equals(highway)||"crossing".equals(footway);
   f.prohibited="no".equals(tags.optString("foot",""))||one(highway,"motorway","motorway_link");
   String wheelchair=tags.optString("wheelchair",""),kerb=tags.optString("kerb",""),surface=tags.optString("surface","");
   String incline=tags.optString("incline","").trim();
   if(incline.endsWith("%"))try{f.steep=Math.abs(Double.parseDouble(incline.substring(0,incline.length()-1)))>=8;}catch(NumberFormatException ignored){}
   f.accessible="yes".equals(wheelchair)||one(kerb,"lowered","flush");
   f.barrier=one(wheelchair,"no","limited")||one(kerb,"raised","high")||one(surface,"sand","mud")||"no".equals(sidewalk);
   if(!f.walking&&!f.stairs&&!f.crossing&&!f.prohibited&&!f.accessible&&!f.barrier&&!f.steep)continue;
   if("node".equals(e.optString("type",""))){
    JourneyData.Station p=new JourneyData.Station("",e.optDouble("lat",Double.NaN),e.optDouble("lon",Double.NaN));
    if(JourneyPlanner.valid(p))f.geometry.add(p);
   }else if("way".equals(e.optString("type",""))){
    JSONArray shape=e.optJSONArray("geometry");if(shape==null||shape.length()>300)continue;
    for(int k=0;k<shape.length();k++){
     JSONObject node=shape.optJSONObject(k);if(node==null)continue;
     JourneyData.Station p=new JourneyData.Station("",node.optDouble("lat",Double.NaN),node.optDouble("lon",Double.NaN));
     if(JourneyPlanner.valid(p))f.geometry.add(p);
    }
   }
   if(!f.geometry.isEmpty())found.add(f);
  }
  return found;
 }
 private static double segmentDistance(JourneyData.Station p,JourneyData.Station a,JourneyData.Station b){
  double scale=Math.cos(p.lat*Math.PI/180)*111195;
  double ax=(a.lon-p.lon)*scale,ay=(a.lat-p.lat)*111195;
  double bx=(b.lon-p.lon)*scale,by=(b.lat-p.lat)*111195;
  double dx=bx-ax,dy=by-ay,length=dx*dx+dy*dy;
  double t=length<=0?0:Math.max(0,Math.min(1,-(ax*dx+ay*dy)/length));
  double x=ax+t*dx,y=ay+t*dy;return Math.sqrt(x*x+y*y);
 }
 private static boolean near(JourneyData.Station p,Feature f,double radius){
  for(int i=0;i<f.geometry.size();i++){
   if(JourneyPlanner.distance(p,f.geometry.get(i))<=radius)return true;
   if(i>0&&segmentDistance(p,f.geometry.get(i-1),f.geometry.get(i))<=radius)return true;
  }
  return false;
 }
 /** Receives already fetched mapped features; never makes network calls or stores coordinates. */
 public static WalkGuide choose(ArrayList<WalkGuide> candidates,String osmJson) {
  if(candidates==null||candidates.isEmpty())return null;
  WalkGuide quickest=candidates.get(0);for(WalkGuide g:candidates)if(g.seconds<quickest.seconds)quickest=g;
  for(WalkGuide g:candidates)g.alternativesAvailable=candidates.size()>1;
  ArrayList<Feature> features;
  try{features=osmJson==null?new ArrayList<Feature>():parse(osmJson);}catch(Exception e){features=new ArrayList<Feature>();}
  if(features.isEmpty()){
   quickest.walkingNotice="Kaldırım ve yaya geçidi bilgileri doğrulanamadı. Yaya geçişlerini yerinde kontrol et.";
   if(candidates.size()>1)quickest.walkingNotice+=" Konforlu alternatif için yeterli harita kaydı yok.";
   return quickest;
  }
  WalkGuide best=quickest;double top=Double.NEGATIVE_INFINITY,baseline=Double.NEGATIVE_INFINITY;
  for(WalkGuide g:candidates){
   int samples=0,marked=0,steps=0,blocked=0,accessible=0,barriers=0,steepSamples=0;HashSet<Integer> crossings=new HashSet<Integer>();
   int skip=Math.max(1,(g.points.size()+63)/64);
   for(int j=0;j<g.points.size();j+=skip){
    JourneyData.Station p=g.points.get(j);samples++;
    boolean walk=false,stair=false,closed=false,access=false,barrier=false,steep=false;
    for(int i=0;i<features.size();i++){
     Feature f=features.get(i);
     if(!near(p,f,f.crossing?17:12))continue;
     if(f.walking)walk=true;if(f.stairs)stair=true;if(f.prohibited)closed=true;
     if(f.steep)steep=true;if(f.accessible)access=true;if(f.barrier)barrier=true;
     if(f.crossing)crossings.add(Integer.valueOf(i));
    }
    if(walk)marked++;if(stair)steps++;if(closed)blocked++;if(access&&!barrier)accessible++;if(barrier)barriers++;if(steep)steepSamples++;
   }
   g.mappedWalkwayShare=samples>0?marked/(double)samples:0;
   g.mappedCrossings=crossings.size();g.mappedSteps=steps;
   double score=g.mappedWalkwayShare*10+Math.min(4,g.mappedCrossings)*.35-steps*1.8-blocked*9+(samples>0?(6.0*accessible-14.0*barriers-12.0*steepSamples)/samples:0);
   if(g==quickest)baseline=score;
   if(g.seconds<=quickest.seconds*1.65&&score>top){best=g;top=score;}
  }
  // Prefer an alternative only on materially better *mapped* pedestrian evidence.
  if(best!=quickest&&(best.mappedWalkwayShare<.28||top<baseline+1.1))best=quickest;
  best.comfortMode=best!=quickest;
  if(best.comfortMode)best.walkingNotice="Konforlu Yürüyüş: haritada daha çok yaya yolu kaydı olan alternatif seçildi. Geçişleri yerinde kontrol et.";
  else if(best.mappedWalkwayShare>=.45)best.walkingNotice="Haritada yaya yolu ve kaldırım kayıtları var; tüm geçişler doğrulanamaz.";
  else best.walkingNotice="Kaldırım veya yaya geçidi sürekliliği doğrulanamadı; güvenli geçişi yerinde kontrol et.";
  best.walkingNotice+=" Erişilebilirlik etiketleri yaklaşık harita eşleşmesine dayanır; tekerlekli sandalye uygunluğu teyit edilmez.";
  if(best.mappedSteps>0)best.walkingNotice+=" Merdiven bulunabilir.";
  if(!best.comfortMode&&candidates.size()>1&&best.mappedWalkwayShare<.45)best.walkingNotice+=" Konforlu başka yol doğrulanamadı.";
  return best;
 }
}
