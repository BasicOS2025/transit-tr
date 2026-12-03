package org.transittr;
import java.util.*;
/** Lightweight pedestrian progress: local geometry only, no GPS persistence. */
public final class WalkGuide {
 public static final class Turn {public final JourneyData.Station point;public final String instruction;public Turn(JourneyData.Station p,String i){point=p;instruction=i;}}
 public final ArrayList<JourneyData.Station> points=new ArrayList<JourneyData.Station>();
 public final ArrayList<Turn> turns=new ArrayList<Turn>();
 public double seconds;public boolean routed;public String terrainSummary="";
 public double mappedWalkwayShare=-1;public int mappedCrossings,mappedSteps;public boolean comfortMode,alternativesAvailable;public String walkingNotice="";
 private double[] cumulative;private double[] turnAt;
 public void prepare(){cumulative=new double[points.size()];for(int i=1;i<points.size();i++)cumulative[i]=cumulative[i-1]+JourneyPlanner.distance(points.get(i-1),points.get(i));turnAt=new double[turns.size()];double last=0;for(int i=0;i<turns.size();i++){last=Math.max(last,project(turns.get(i).point,last).along);turnAt[i]=last;}}
 public static WalkGuide direct(JourneyData.Station a,JourneyData.Station b){WalkGuide g=new WalkGuide();g.points.add(a);g.points.add(b);g.seconds=JourneyPlanner.distance(a,b)/1.2;g.prepare();return g;}
 public static final class Progress {public double along,off,remaining,seconds;public String instruction="";public double turnDistance;}
 private Progress project(JourneyData.Station p,double minimum){Progress out=new Progress();out.off=Double.POSITIVE_INFINITY;for(int i=1;i<points.size();i++){JourneyData.Station a=points.get(i-1),b=points.get(i);double scale=Math.cos(p.lat*Math.PI/180)*111195,x=(a.lon-p.lon)*scale,y=(a.lat-p.lat)*111195,dx=(b.lon-a.lon)*scale,dy=(b.lat-a.lat)*111195,len=dx*dx+dy*dy;double t=len<=0?0:Math.max(0,Math.min(1,-(x*dx+y*dy)/len));double along=cumulative[i-1]+t*(cumulative[i]-cumulative[i-1]);if(along+25<minimum)continue;double off=Math.sqrt((x+t*dx)*(x+t*dx)+(y+t*dy)*(y+t*dy));if(off<out.off){out.off=off;out.along=along;}}return out;}
 public Progress progress(JourneyData.Station p,double previous){Progress out=project(p,previous);double total=cumulative[cumulative.length-1];if(Double.isInfinite(out.off)){out.along=Math.min(total,previous);out.off=JourneyPlanner.distance(p,points.get(points.size()-1));}out.along=Math.max(previous,out.along);out.remaining=Math.max(0,total-out.along)+out.off;out.seconds=total>0?seconds*out.remaining/total:out.remaining/1.2;out.instruction=routed?"Yaya rotasını takip et":"Kuş uçuşu hedef yönü; yaya yolunu kendin kontrol et";if(routed)for(int i=0;i<turns.size();i++)if(turnAt[i]>out.along+12){out.instruction=turns.get(i).instruction;out.turnDistance=turnAt[i]-out.along;break;}return out;}
 public static String instruction(String type,String modifier,String name,int exit){String action;if("arrive".equals(type))action="Hedefe ulaş";else if("depart".equals(type))action="Yürümeye başla";else if(type.indexOf("roundabout")>=0||type.indexOf("rotary")>=0)action=exit>0?"Kavşakta "+exit+". çıkışı kullan":"Kavşaktaki yaya yolunu takip et";else if("uturn".equals(modifier))action="Geri dön";else if(modifier.indexOf("left")>=0)action="Sola dön";else if(modifier.indexOf("right")>=0)action="Sağa dön";else action="Düz devam et";return name.length()>0?action+" · "+name:action;}
}
