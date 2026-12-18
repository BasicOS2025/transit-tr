package org.transittr;
import java.util.*;
/** Offline route search with no fixed transfer limit; stops on convergence. No permanent index or background worker. */
public final class JourneyPlanner {
 public static final class Line{final String code,name;final boolean rail;final int[] ids;Line(String c,String n,boolean r,int[] i){code=c;name=n;rail=r;ids=i;}}
 public static final class Network{
  final HashMap<Integer,JourneyData.Station> stops=new HashMap<Integer,JourneyData.Station>();final ArrayList<Line> lines=new ArrayList<Line>();int edges=0;
  public void stop(int id,String name,String code,double lat,double lon){if(stops.size()>=30000)return;JourneyData.Station s=new JourneyData.Station(name,lat,lon);s.code=code;stops.put(Integer.valueOf(id),s);}
  public void line(String code,String name,boolean rail,int[] ids){if(ids.length<2||lines.size()>=4000||edges+ids.length>200000)return;edges+=ids.length;lines.add(new Line(code,name,rail,ids));}
  public void rails(ArrayList<JourneyData.RailLine> rails){int id=-1;for(JourneyData.RailLine l:rails){int[] ids=new int[l.stations.size()];for(int i=0;i<ids.length;i++){JourneyData.Station s=l.stations.get(i);ids[i]=id;stop(id--,s.name,s.code,s.lat,s.lon);JourneyData.Station copy=stops.get(Integer.valueOf(ids[i]));copy.elevatorCount=s.elevatorCount;copy.accessibilitySource=s.accessibilitySource;}line(l.id,l.name,true,ids);int[] reverse=ids.clone();for(int i=0;i<ids.length;i++)reverse[i]=ids[ids.length-1-i];line(l.id,l.name,true,reverse);}}
 }
 static final class Label{final int id;final double seconds,score;final int rides;final Label previous;final Line line;final int from,to;Label(int id,double t,Label p,Line l,int a,int b){this(id,t,p,l,a,b,0);}Label(int id,double t,Label p,Line l,int a,int b,double transferPenalty){this.id=id;seconds=t;previous=p;line=l;from=a;to=b;rides=(p==null?0:p.rides)+(l==null?0:1);score=t+Math.max(0,rides-1)*transferPenalty;}}
 public static final class Leg{public final String code,name;public final boolean rail;public double waitSeconds,rideSeconds,meters;public final ArrayList<JourneyData.Station> stops=new ArrayList<JourneyData.Station>();Leg(Line l){code=l.code;name=l.name;rail=l.rail;}}
 public static final class Plan{public final ArrayList<Leg> legs=new ArrayList<Leg>();public double seconds,walkMeters,rideMeters,waitSeconds,rideSeconds,walkSeconds,transferSeconds;public double walkMps=1.2,transferBufferSeconds=60; public double totalMeters(){return walkMeters+rideMeters;}public int transfers;public int nextLeg(int index){return index>=0&&index<legs.size()-1?index+1:-1;}public int remainingTransfers(int index){return index<0?Math.max(0,legs.size()-1):Math.max(0,legs.size()-1-index);}public boolean historicalTraffic,rainMode;public String weatherLabel="";public int liveBoardings,scheduledBoardings,estimatedBoardings;public String evidenceLabel(){return "Biniş kaynağı: "+liveBoardings+" canlı · "+scheduledBoardings+" tarife · "+estimatedBoardings+" model tahmini";}public JourneyData.Station origin,destination;}
 /** Estimated time at the boarding point; transfer allowance is separate from in-vehicle waiting. */
 public static long boardingReady(long now,double walkMeters,boolean transfer){if(Double.isNaN(walkMeters)||Double.isInfinite(walkMeters)||walkMeters<0)return now;return boardingReady(now,walkMeters,transfer,1.2,60);}
 public static long boardingReady(long now,double walkMeters,boolean transfer,double speed,double buffer){if(Double.isNaN(walkMeters)||Double.isInfinite(walkMeters)||walkMeters<0)return now;if(!(speed>=.6&&speed<=1.8))speed=1.2;if(!(buffer>=60&&buffer<=300))buffer=60;return now+(long)Math.ceil((walkMeters/speed+(transfer?buffer:0))*1000);}
 /** Exclude departures that occur before the traveller can reach the boarding point. */
 public static long waitAfterReady(long departure,long ready){return departure<ready?-1:(departure-ready+999)/1000;}
 /** Project the final destination from the current leg exit, including every remaining transfer and final walk.
     nextDeparture is an optional, reachable, direction-matched planned departure of the immediate next leg. */
 public static long destinationArrival(Plan p,int index,long exit,long nextDeparture){
  if(p==null||index<0||index>=p.legs.size()||exit<0||!valid(p.destination))return -1;
  Leg current=p.legs.get(index);if(current.stops.isEmpty())return -1;JourneyData.Station previous=current.stops.get(current.stops.size()-1);
  long at=exit;
  for(int i=index+1;i<p.legs.size();i++){Leg leg=p.legs.get(i);if(leg.stops.isEmpty()||!valid(previous)||!valid(leg.stops.get(0))||Double.isNaN(leg.rideSeconds)||Double.isInfinite(leg.rideSeconds)||leg.rideSeconds<0||Double.isNaN(leg.waitSeconds)||Double.isInfinite(leg.waitSeconds)||leg.waitSeconds<0)return -1;
   long ready=boardingReady(at,distance(previous,leg.stops.get(0)),true,p.walkMps,p.transferBufferSeconds);
   at=i==index+1&&nextDeparture>=ready?nextDeparture:ready+(long)Math.ceil(leg.waitSeconds*1000);
   at+=(long)Math.ceil(leg.rideSeconds*1000);previous=leg.stops.get(leg.stops.size()-1);
  }
  if(!valid(previous))return -1;return boardingReady(at,distance(previous,p.destination),false,p.walkMps,p.transferBufferSeconds);
 }
 /** Compare complete remaining trip estimates, only switch before boarding on fresh alternative data. */
 public static boolean worthwhileSwitch(double current,double alternative,boolean fresh,long sinceSwitch){return fresh&&sinceSwitch>=180000L&&!Double.isNaN(current)&&!Double.isInfinite(current)&&!Double.isNaN(alternative)&&!Double.isInfinite(alternative)&&alternative>=0&&current-alternative>=120&&alternative<=current*.85;}
 public static boolean valid(JourneyData.Station s){return s!=null&&s.lat>=35&&s.lat<=43&&s.lon>=25&&s.lon<=45;}
 public static double distance(JourneyData.Station a,JourneyData.Station b){double x=(a.lon-b.lon)*Math.cos((a.lat+b.lat)*Math.PI/360),y=a.lat-b.lat;return Math.sqrt(x*x+y*y)*111195;}
 static void put(HashMap<Integer,Label> map,Label v){Integer key=Integer.valueOf(v.id);Label old=map.get(key);if(old==null||v.score<old.score||v.score==old.score&&v.seconds<old.seconds)map.put(key,v);}
 static long cell(int x,int y){return (((long)x)<<32)^(y&0xffffffffL);}
 static int x(JourneyData.Station s){return (int)Math.floor(s.lon*250);}
 static int y(JourneyData.Station s){return (int)Math.floor(s.lat*250);}
 public interface Costs {double wait(Line line,JourneyData.Station stop,double arrivalSeconds);double ride(Line line,JourneyData.Station a,JourneyData.Station b);}
 public static Costs missedBoarding(final Costs base,final String code,final JourneyData.Station stop){return new Costs(){public double wait(Line line,JourneyData.Station s,double arrival){double original=base.wait(line,s,arrival);return line.code.equals(code)&&distance(s,stop)<=300&&arrival<300?original+600:original;}public double ride(Line line,JourneyData.Station a,JourneyData.Station b){return base.ride(line,a,b);}};}
 public static final Costs DEFAULT_COSTS=new Costs(){public double wait(Line line,JourneyData.Station stop,double arrivalSeconds){return line.rail?180:300;}public double ride(Line line,JourneyData.Station a,JourneyData.Station b){return distance(a,b)/(line.rail?8:4)+20;}};
 /** A transfer must save roughly twenty minutes to outrank a simpler route. This is ranking only. */
 public static final double TRANSFER_PREFERENCE_SECONDS=1200;
 public static double preferredSeconds(Plan p){return p.seconds+Math.max(0,p.transfers)*TRANSFER_PREFERENCE_SECONDS;}
 /** Search independent walking envelopes; preserve actual elapsed costs and deduplicate identical journeys. */
 public static ArrayList<Plan> findAlternatives(Network net,JourneyData.Station origin,JourneyData.Station destination,Costs costs,int access,int transfer,double speed,double buffer){
  ArrayList<Plan> out=find(net,origin,destination,costs,access,transfer,speed,buffer);
  HashSet<String> seen=new HashSet<String>();for(Plan p:out)seen.add(signature(p));
  int[][] limits={{500,150},{350,100},{150,50}};
  for(int[] limit:limits){if(Thread.currentThread().isInterrupted())break;int a=Math.min(access,limit[0]),t=Math.min(transfer,limit[1]);if(a==access&&t==transfer)continue;
   for(Plan p:find(net,origin,destination,costs,a,t,speed,buffer))if(seen.add(signature(p)))out.add(p);
  }
  Collections.sort(out,new Comparator<Plan>(){public int compare(Plan a,Plan b){int c=Double.compare(preferredSeconds(a),preferredSeconds(b));return c!=0?c:Double.compare(a.seconds,b.seconds);}});return out;
 }
 private static String signature(Plan p){StringBuilder b=new StringBuilder();for(Leg l:p.legs){b.append(l.code).append('|').append(l.rail);for(JourneyData.Station s:l.stops)b.append('|').append(s.code).append('@').append(s.lat).append(',').append(s.lon);b.append(';');}return b.toString();}
 public static ArrayList<Plan> find(Network net,JourneyData.Station origin,JourneyData.Station destination){return find(net,origin,destination,DEFAULT_COSTS);}
 public static ArrayList<Plan> find(Network net,JourneyData.Station origin,JourneyData.Station destination,Costs costs){return find(net,origin,destination,costs,1000,300);}
 public static ArrayList<Plan> find(Network net,JourneyData.Station origin,JourneyData.Station destination,Costs costs,int accessMeters,int transferMeters){return find(net,origin,destination,costs,accessMeters,transferMeters,1.2,60);}
 public static ArrayList<Plan> find(Network net,JourneyData.Station origin,JourneyData.Station destination,Costs costs,int accessMeters,int transferMeters,double walkMps,double transferBuffer){
  if(!(walkMps>=.6&&walkMps<=1.8)||!(transferBuffer>=60&&transferBuffer<=300))throw new IllegalArgumentException("personal walking limits");
  if(accessMeters<1||accessMeters>1000||transferMeters<1||transferMeters>300)throw new IllegalArgumentException("walking limits");
  ArrayList<Plan> result=new ArrayList<Plan>();if(!valid(origin)||!valid(destination))return result;
  HashMap<Long,ArrayList<Integer>> grid=new HashMap<Long,ArrayList<Integer>>();HashMap<Integer,Label> prev=new HashMap<Integer,Label>();
  for(Map.Entry<Integer,JourneyData.Station> entry:net.stops.entrySet()){JourneyData.Station s=entry.getValue();if(!valid(s))continue;Integer id=entry.getKey();Long k=Long.valueOf(cell(x(s),y(s)));ArrayList<Integer> bucket=grid.get(k);if(bucket==null){bucket=new ArrayList<Integer>();grid.put(k,bucket);}bucket.add(id);double d=distance(origin,s);if(d<=accessMeters)put(prev,new Label(id.intValue(),d/walkMps,null,null,0,0));}
  HashMap<Integer,Label> bestBoard=new HashMap<Integer,Label>(prev),bestRide=new HashMap<Integer,Label>();double bestDestination=Double.POSITIVE_INFINITY;
  while(!prev.isEmpty()&&!Thread.currentThread().isInterrupted()){
   HashMap<Integer,Label> arrivals=new HashMap<Integer,Label>();
   for(Line line:net.lines){if(!line.rail&&line.code!=null&&line.code.matches("7[0-9]{2}.*"))continue;Label boarding=null;int boardIndex=-1;double t=0;JourneyData.Station last=null;
    for(int i=0;i<line.ids.length;i++){int id=line.ids[i];JourneyData.Station s=net.stops.get(Integer.valueOf(id));if(!valid(s)){boarding=null;last=null;continue;}
     if(boarding!=null&&last!=null){double ride=costs.ride(line,last,s);if(Double.isNaN(ride)||Double.isInfinite(ride)||ride<0){boarding=null;last=s;continue;}t+=Math.max(1,ride);put(arrivals,new Label(id,t,boarding,line,boardIndex,i,TRANSFER_PREFERENCE_SECONDS));}
     Label candidate=prev.get(Integer.valueOf(id));double cost=candidate==null?Double.POSITIVE_INFINITY:candidate.seconds+Math.max(0,costs.wait(line,s,candidate.seconds));double score=candidate==null?Double.POSITIVE_INFINITY:cost+Math.max(0,candidate.rides)*TRANSFER_PREFERENCE_SECONDS;if(candidate!=null&&!Double.isInfinite(cost)&&!Double.isNaN(cost)&&(boarding==null||score<t+Math.max(0,boarding.rides)*TRANSFER_PREFERENCE_SECONDS)){boarding=candidate;boardIndex=i;t=cost;}last=s;
    }
   }
   // Keep only strict improvements, preventing positive-cost transfer cycles.
   Iterator<Map.Entry<Integer,Label>> updates=arrivals.entrySet().iterator();while(updates.hasNext()){Map.Entry<Integer,Label> e=updates.next();Label old=bestRide.get(e.getKey());if(old!=null&&old.score<=e.getValue().score)updates.remove();else bestRide.put(e.getKey(),e.getValue());}
   if(arrivals.isEmpty())break;
   Label best=null;double bestTime=Double.POSITIVE_INFINITY;for(Label l:arrivals.values()){ JourneyData.Station s=net.stops.get(Integer.valueOf(l.id));double walk=distance(s,destination);if(walk<=accessMeters&&l.score+walk/walkMps<bestTime){best=l;bestTime=l.score+walk/walkMps;}}
   if(best!=null&&bestTime<bestDestination){bestDestination=bestTime;Plan p=new Plan();p.origin=origin;p.destination=destination;p.seconds=best.seconds+distance(net.stops.get(Integer.valueOf(best.id)),destination)/walkMps;p.walkMps=walkMps;p.transferBufferSeconds=transferBuffer;Label l=best;JourneyData.Station tail=net.stops.get(Integer.valueOf(l.id));p.walkMeters=distance(tail,destination);while(l!=null){if(l.line!=null){Leg leg=new Leg(l.line);for(int i=l.from;i<=l.to;i++){JourneyData.Station s=net.stops.get(Integer.valueOf(l.line.ids[i]));if(s!=null)leg.stops.add(s);}leg.waitSeconds=Math.max(0,costs.wait(l.line,leg.stops.get(0),l.previous.seconds));for(int i=1;i<leg.stops.size();i++){JourneyData.Station a=leg.stops.get(i-1),b=leg.stops.get(i);leg.meters+=distance(a,b);leg.rideSeconds+=Math.max(1,costs.ride(l.line,a,b));}p.waitSeconds+=leg.waitSeconds;p.rideSeconds+=leg.rideSeconds;p.rideMeters+=leg.meters;p.legs.add(leg);}else if(l.previous!=null)p.walkMeters+=distance(net.stops.get(Integer.valueOf(l.id)),net.stops.get(Integer.valueOf(l.previous.id)));else p.walkMeters+=distance(origin,net.stops.get(Integer.valueOf(l.id)));l=l.previous;}Collections.reverse(p.legs);p.walkSeconds=p.walkMeters/walkMps;p.transferSeconds=Math.max(0,p.seconds-p.walkSeconds-p.waitSeconds-p.rideSeconds);p.transfers=Math.max(0,p.legs.size()-1);result.add(p);if(result.size()>3)result.remove(1);}
   HashMap<Integer,Label> next=new HashMap<Integer,Label>();for(Label l:arrivals.values()){JourneyData.Station s=net.stops.get(Integer.valueOf(l.id));put(next,new Label(l.id,l.seconds+transferBuffer,l,null,0,0,TRANSFER_PREFERENCE_SECONDS));for(int dx=-2;dx<=2;dx++)for(int dy=-1;dy<=1;dy++){ArrayList<Integer> bucket=grid.get(Long.valueOf(cell(x(s)+dx,y(s)+dy)));if(bucket==null)continue;for(Integer id:bucket){if(id.intValue()==l.id)continue;double d=distance(s,net.stops.get(id));if(d<=transferMeters)put(next,new Label(id.intValue(),l.seconds+d/walkMps+transferBuffer,l,null,0,0,TRANSFER_PREFERENCE_SECONDS));}}}
   Iterator<Map.Entry<Integer,Label>> frontier=next.entrySet().iterator();while(frontier.hasNext()){Map.Entry<Integer,Label> e=frontier.next();Label old=bestBoard.get(e.getKey());if(old!=null&&old.score<=e.getValue().score)frontier.remove();else bestBoard.put(e.getKey(),e.getValue());}prev=next;
  }
  Collections.sort(result,new Comparator<Plan>(){public int compare(Plan a,Plan b){int c=Double.compare(preferredSeconds(a),preferredSeconds(b));return c!=0?c:Double.compare(a.seconds,b.seconds);}});return result;
 }
}
