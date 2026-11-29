package org.transittr;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.location.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;

/** Single-line journey tracker. Uses existing routes; GPS only while this screen is visible. */
public final class RouteJourneyScreen implements LocationListener {
 private final Activity activity;private final boolean watch;
 private final int city;
 private final ArrayList<JourneyData.RailLine> rails;
 private final ThemeColors theme;
 private final Handler main=new Handler();
 private final ExecutorService worker=Executors.newSingleThreadExecutor();
 private final OsmMapView map;
 private final TextView heading,remaining,detail;
 private final Button boardButton,destButton,startButton,nextButton,originButton,targetButton;private final LinearLayout manualSelectors;
 private JourneyData.Station originPlace,targetPlace;private JourneyPlanner.Plan planned;private boolean locatingOrigin;
 private final LocationManager locations;
 private final ArrayList<JourneyData.Station> stops=new ArrayList<JourneyData.Station>();
 private JourneyData.Route route;
 private String lineName="";
 private int board=-1,destination=-1,current=-1,step=1,request;
 private boolean rail,active,closed,paused,registered,twoSent,approachSent,arrivalSent,clockProgress;
 private long[] legSeconds;private boolean timetable;private long segmentStart;private int progressSource;
 private final Runnable journeyTick=new Runnable(){public void run(){if(closed||paused||!active)return;long now=SystemClock.elapsedRealtime();if(rail&&clockProgress&&timetable&&(fix==null||System.currentTimeMillis()-lastFix>15000)&&now-segmentStart>=legSeconds[Math.min(current,current+step)]*1000L){advance(2);}else render();if(active)main.postDelayed(this,5000);}};
 private long lastFix;
 private Location fix;
 private int hits;
 public RouteJourneyScreen(Activity a,LinearLayout body,int city,ArrayList<JourneyData.RailLine> lines){
  activity=a;watch=a.getPackageName().equals("org.transittr.wear");this.city=city;rails=lines;theme=ThemeColors.of(a);locations=(LocationManager)a.getSystemService(Context.LOCATION_SERVICE);
  // Use ordinary native views on API 8 as well as new devices.
  LinearLayout setup=new LinearLayout(a);setup.setOrientation(1);setup.setPadding(dp(10),dp(2),dp(10),dp(4));body.addView(setup,new LinearLayout.LayoutParams(-1,-2));
  heading=text("Nereye gidiyorsun?",18,theme.ink);heading.setTypeface(Typeface.DEFAULT,Typeface.BOLD);heading.setSingleLine(true);heading.setEllipsize(android.text.TextUtils.TruncateAt.END);setup.addView(heading);
  LinearLayout endpoints=new LinearLayout(a);endpoints.setOrientation(1);endpoints.setPadding(dp(5),dp(4),dp(5),dp(4));endpoints.setBackgroundDrawable(shape(theme.surface,16));setup.addView(endpoints,new LinearLayout.LayoutParams(-1,-2));
  LinearLayout first=new LinearLayout(a);first.setGravity(Gravity.CENTER_VERTICAL);endpoints.addView(first);
  originButton=button("Nereden?",new Runnable(){public void run(){choosePlace(false);}});originButton.setGravity(Gravity.CENTER_VERTICAL|Gravity.LEFT);originButton.setPadding(dp(12),0,dp(5),0);first.addView(originButton,new LinearLayout.LayoutParams(0,dp(42),1));
  Button gps=button("GPS",new Runnable(){public void run(){useGps();}});gps.setContentDescription("Konumumu kullan");gps.setTextColor(theme.blue);addSpaced(first,gps,new LinearLayout.LayoutParams(dp(62),dp(42)));
  View rule=new View(a);rule.setBackgroundColor(theme.rule);LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,dp(1));rp.topMargin=dp(3);rp.bottomMargin=dp(3);endpoints.addView(rule,rp);
  LinearLayout second=new LinearLayout(a);second.setGravity(Gravity.CENTER_VERTICAL);endpoints.addView(second);
  targetButton=button("Nereye? Yer veya adres ara",new Runnable(){public void run(){choosePlace(true);}});targetButton.setGravity(Gravity.CENTER_VERTICAL|Gravity.LEFT);targetButton.setPadding(dp(12),0,dp(5),0);second.addView(targetButton,new LinearLayout.LayoutParams(0,dp(44),1));
  Button find=button("Rota bul",new Runnable(){public void run(){planRoute();}});primary(find);addSpaced(second,find,new LinearLayout.LayoutParams(dp(90),dp(44)));
  LinearLayout tools=new LinearLayout(a);if(watch)tools.setOrientation(1);setup.addView(tools);tools.addView(button("Manuel hat",new Runnable(){public void run(){chooseLine();}}),new LinearLayout.LayoutParams(watch?-1:0,dp(watch?44:36),watch?0:1));addSpaced(tools,button("Güzergâh",new Runnable(){public void run(){showStops();}}),new LinearLayout.LayoutParams(watch?-1:0,dp(watch?44:36),watch?0:1));addSpaced(tools,button("Arama ayarı",new Runnable(){public void run(){configurePlaces();}}),new LinearLayout.LayoutParams(watch?-1:0,dp(watch?44:36),watch?0:1));
  final LinearLayout selectors=new LinearLayout(a);selectors.setVisibility(View.GONE);setup.addView(selectors);manualSelectors=selectors;
  boardButton=button("Biniş durağı",new Runnable(){public void run(){chooseStop(false);}});destButton=button("İniş durağı",new Runnable(){public void run(){chooseStop(true);}});
  selectors.addView(boardButton,new LinearLayout.LayoutParams(0,dp(42),1));addSpaced(selectors,destButton,new LinearLayout.LayoutParams(0,dp(42),1));
  map=new OsmMapView(a);map.metro(false);map.center(CityRegistry.get(city).lat,CityRegistry.get(city).lon,12);body.addView(map,new LinearLayout.LayoutParams(-1,watch?dp(172):0,watch?0:1));
  LinearLayout panel=new LinearLayout(a);panel.setOrientation(1);panel.setPadding(dp(14),dp(6),dp(14),dp(6));panel.setBackgroundDrawable(shape(theme.surface,22));body.addView(panel,new LinearLayout.LayoutParams(-1,-2));
  View grip=new View(a);grip.setBackgroundDrawable(shape(theme.border,3));LinearLayout.LayoutParams gripParams=new LinearLayout.LayoutParams(dp(32),dp(3));gripParams.gravity=Gravity.CENTER_HORIZONTAL;gripParams.bottomMargin=dp(6);panel.addView(grip,gripParams);
  remaining=text("— durak · — dk",24,theme.ink);remaining.setTypeface(Typeface.DEFAULT,Typeface.BOLD);panel.addView(remaining);
  detail=text("Başlangıç ve hedef seç; uygun hatları bul.",13,theme.muted);detail.setMaxLines(watch?10:4);detail.setEllipsize(android.text.TextUtils.TruncateAt.END);detail.setPadding(0,dp(4),0,dp(4));panel.addView(detail);
  LinearLayout controls=new LinearLayout(a);if(watch)controls.setOrientation(1);panel.addView(controls);
  startButton=button("Yolculuğu başlat",new Runnable(){public void run(){if(active)stop();else start();}});primary(startButton);
  nextButton=button("Durağı geçtim",new Runnable(){public void run(){if(active)advance(0);}});
  controls.addView(startButton,new LinearLayout.LayoutParams(watch?-1:0,dp(44),watch?0:1));addSpaced(controls,nextButton,new LinearLayout.LayoutParams(watch?-1:0,dp(44),watch?0:1));
  render();
 }
 private void addSpaced(LinearLayout parent,View v,LinearLayout.LayoutParams p){p.leftMargin=dp(5);parent.addView(v,p);}
 private void primary(Button b){b.setBackgroundDrawable(shape(theme.blue,14));b.setTextColor(theme.dark?0xff102033:0xffffffff);b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);}
 private int dp(float v){return(int)(v*activity.getResources().getDisplayMetrics().density+.5f);}
 private GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
 private TextView text(String s,int size,int color){TextView t=new TextView(activity);t.setText(s);t.setTextColor(color);t.setTextSize(size);return t;}
 private Button button(String s,final Runnable action){Button b=new Button(activity);b.setText(s);b.setTextSize(13);b.setTextColor(theme.ink);b.setSingleLine(true);b.setEllipsize(android.text.TextUtils.TruncateAt.END);b.setBackgroundDrawable(shape(theme.input,16));b.setOnClickListener(new View.OnClickListener(){public void onClick(View v){action.run();}});return b;}
 private void message(String s){Toast.makeText(activity,s,Toast.LENGTH_LONG).show();}
  private void configurePlaces(){
  final EditText input=new EditText(activity);input.setSingleLine(true);input.setHint("https://photon.komoot.io/api/");input.setText(OsmPlaces.endpoint(activity));
  new AlertDialog.Builder(activity).setTitle("OSM arama sunucusu").setMessage("Varsayılan Photon. Photon /api veya Nominatim /search adresi girebilirsin. Arama yalnız isteğinle yapılır; arama metni ve seçili şehir sağlayıcıya gönderilir, cihaz GPS konumu gönderilmez. Kamu servisleri yoğun kullanımda kısıtlanabilir. © OpenStreetMap contributors, ODbL.").setView(input).setPositiveButton("Kaydet",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){try{OsmPlaces.configure(activity,input.getText().toString());message("Arama adresi kaydedildi.");}catch(Exception e){message(e.getMessage());}}}).setNeutralButton("Photon varsayılan",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){try{OsmPlaces.configure(activity,OsmPlaces.DEFAULT);message("Photon seçildi.");}catch(Exception ignored){}}}).setNegativeButton("Kapat",null).show();
 }
 private void choosePlace(final boolean target){
  if(active){message("Önce yolculuğu bitir.");return;}
  final EditText input=new EditText(activity);input.setSingleLine(true);input.setHint(target?"Kafe, restoran, AVM, adres...":"Adres veya yer adı");
  new AlertDialog.Builder(activity).setTitle(target?"Nereye?":"Nereden?").setView(input).setPositiveButton("Yer ara",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){findPlace(input.getText().toString(),target,true);}}).setNeutralButton("Yerel durak ara",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){findPlace(input.getText().toString(),target,false);}}).setNegativeButton("Kapat",null).show();
 }
 private void findPlace(final String query,final boolean target,final boolean osm){
  if(query.trim().length()<2){message("En az iki karakter yaz.");return;}if(osm&&OsmPlaces.endpoint(activity).length()==0){configurePlaces();return;}
  final int token=++request;heading.setText("Yer aranıyor…");worker.execute(new Runnable(){public void run(){
   final ArrayList<JourneyData.Station> found=new ArrayList<JourneyData.Station>();String error="";
   try{if(osm)found.addAll(OsmPlaces.search(activity,CityRegistry.get(city).name,query));else{CatalogStore store=new CatalogStore(activity);try{for(CatalogStore.Item r:store.page(city,1,query,0).items)if(r.hasPosition()){JourneyData.Station p=new JourneyData.Station(r.name,r.lat,r.lon);p.code=r.code;found.add(p);}}finally{store.close();}}}catch(Exception e){error=e.getMessage();}
   final String problem=error;main.post(new Runnable(){public void run(){if(closed||token!=request)return;render();if(found.isEmpty()){message(problem==null||problem.length()==0?"Yer bulunamadı.":problem);return;}
    String[] labels=new String[found.size()];for(int i=0;i<labels.length;i++)labels[i]=found.get(i).name;
    new AlertDialog.Builder(activity).setTitle(osm?"Yer seç · © OpenStreetMap":"Yerel durak seç").setItems(labels,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){setPlace(found.get(w),target);}}).show();
   }});
  }});
 }
 private void setPlace(JourneyData.Station p,boolean target){++request;route=null;stops.clear();board=destination=current=-1;legSeconds=null;timetable=false;lineName="";arrivalSent=false;map.route(null);if(target){targetPlace=p;targetButton.setText(p.name);}else{originPlace=p;originButton.setText(p.name);}map.center(p.lat,p.lon,15);map.selectedStop(p);planned=null;heading.setText("Nereye gidiyorsun?");render();if(originPlace!=null&&targetPlace!=null)detail.setText("Rota bulmaya hazır.");}
 private void useGps(){if(active){message("Önce yolculuğu bitir.");return;}if(locations==null){message("GPS bulunamadı.");return;}locatingOrigin=true;heading.setText("GPS konumu alınıyor…");requestLocation(true);main.removeCallbacks(gpsTimeout);main.postDelayed(gpsTimeout,30000);}
 private final Runnable gpsTimeout=new Runnable(){public void run(){if(locatingOrigin){locatingOrigin=false;releaseLocation();render();message("GPS konumu alınamadı; başlangıcı elle seçebilirsin.");}}};
 private void planRoute(){
  if(active){message("Önce yolculuğu bitir.");return;}if(originPlace==null||targetPlace==null){message("Başlangıç ve hedef seç.");return;}
  final JourneyData.Station from=originPlace,to=targetPlace;final int token=++request;heading.setText("Uygun hatlar aranıyor…");
  worker.execute(new Runnable(){public void run(){
   JourneyPlanner.Network net=new JourneyPlanner.Network();String issue="";try{new StreamCatalog(activity).journeyNetwork(city,net);}catch(Exception e){issue="Bu şehirde çevrimdışı otobüs ağı eksik. ";}
   net.rails(rails);final ArrayList<JourneyPlanner.Plan> plans=JourneyPlanner.find(net,from,to);final String warning=issue;
   main.post(new Runnable(){public void run(){if(closed||token!=request)return;render();if(plans.isEmpty()){message(warning+"Mevcut veride rota bulunamadı. Başlangıç ve hedef için yürüme sınırı 1 km; aktarma sayısı sınırsız.");return;}
    String[] options=new String[plans.size()];for(int i=0;i<plans.size();i++){JourneyPlanner.Plan p=plans.get(i);StringBuilder b=new StringBuilder();for(JourneyPlanner.Leg l:p.legs){if(b.length()>0)b.append(" → ");b.append(l.code);}options[i]="≈ "+Math.round(p.seconds/60)+" dk · "+p.transfers+" aktarma · "+Math.round(p.walkMeters)+" m kuş uçuşu yürüyüş\n"+b;}
    new AlertDialog.Builder(activity).setTitle("Rota seçenekleri · tahmini").setItems(options,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){showPlan(plans.get(w));}}).show();
   }});
  }});
 }
 private void showPlan(final JourneyPlanner.Plan p){route=null;stops.clear();board=destination=current=-1;legSeconds=null;manualSelectors.setVisibility(View.GONE);
  planned=p;JourneyData.Route full=new JourneyData.Route();full.schematic=true;StringBuilder summary=new StringBuilder("≈ "+Math.round(p.seconds/60)+" dk · "+p.transfers+" aktarma\n");
  JourneyData.Station prev=p.origin;for(JourneyPlanner.Leg l:p.legs){JourneyData.Station first=l.stops.get(0);ArrayList<JourneyData.Station> walk=new ArrayList<JourneyData.Station>();walk.add(prev);walk.add(first);full.parts.add(walk);full.parts.add(l.stops);full.stops.addAll(l.stops);prev=l.stops.get(l.stops.size()-1);summary.append(l.code).append(": ").append(first.name).append(" → ").append(prev.name).append("\n");}
  ArrayList<JourneyData.Station> end=new ArrayList<JourneyData.Station>();end.add(prev);end.add(p.destination);full.parts.add(end);map.route(full);map.selectedStop(p.destination);map.fitContent();heading.setText("Önerilen rota");detail.setText(summary.toString()+"Yürüyüş ve süre tahmini; doğrulanmış canlı ETA değil.");remaining.setText(p.transfers+" aktarma · ≈ "+Math.round(p.seconds/60)+" dk");startButton.setEnabled(false);
  String[] legs=new String[p.legs.size()];for(int i=0;i<legs.length;i++){JourneyPlanner.Leg l=p.legs.get(i);legs[i]=l.code+" · "+l.stops.get(0).name+" → "+l.stops.get(l.stops.size()-1).name;}
  new AlertDialog.Builder(activity).setTitle("Takip edilecek yolculuk bölümünü seç").setItems(legs,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){selectPlanLeg(p,w);}}).setNegativeButton("Haritayı göster",null).show();
 }
 private void selectPlanLeg(JourneyPlanner.Plan p,int index){JourneyPlanner.Leg l=p.legs.get(index);JourneyData.Route r=new JourneyData.Route();r.code=l.code;r.name=l.name;r.stops.addAll(l.stops);r.parts.add(l.stops);r.schematic=true;setRoute(r,l.rail);planned=p;board=0;destination=stops.size()-1;prepareTiming();map.selectedStop(stops.get(destination));render();}
 private void chooseLine(){if(!active)planned=null;if(active){message("Önce yolculuğu bitir.");return;}new AlertDialog.Builder(activity).setTitle("Ulaşım türü").setItems(new String[]{"Otobüs hattı","Metro / tramvay / banliyö"},new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int which){if(which==0)searchBus();else chooseRail();}}).show();}
 private void chooseRail(){
  if(rails.isEmpty()){message("Bu şehir için raylı sistem verisi yok.");return;}
  final String[] labels=new String[rails.size()];for(int i=0;i<labels.length;i++){JourneyData.RailLine l=rails.get(i);labels[i]=l.id+" · "+l.name;}
  new AlertDialog.Builder(activity).setTitle("Raylı sistem hattı").setItems(labels,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int which){JourneyData.RailLine l=rails.get(which);JourneyData.Route r=new JourneyData.Route();r.code=l.id;r.name=l.name;r.stops.addAll(l.stations);r.parts.add(new ArrayList<JourneyData.Station>(l.stations));r.schematic=true;setRoute(r,true);}}).show();
 }
 private void searchBus(){final EditText search=new EditText(activity);search.setSingleLine(true);search.setHint("Hat numarası veya adı");new AlertDialog.Builder(activity).setTitle("Otobüs hattı ara").setView(search).setPositiveButton("Ara",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){findBus(search.getText().toString().trim());}}).setNegativeButton("Vazgeç",null).show();}
 private void findBus(final String query){if(query.length()==0){message("Hat numarası veya adı gir.");return;}final int token=++request;heading.setText("Hatlar aranıyor…");worker.execute(new Runnable(){public void run(){final ArrayList<CatalogStore.Item> result=new ArrayList<CatalogStore.Item>();CatalogStore store=new CatalogStore(activity);try{for(CatalogStore.Item i:store.page(city,0,query,0).items)if(i.kind==0&&i.type!=null&&CatalogStore.normalize(i.type).contains("otobus"))result.add(i);}catch(Exception ignored){}finally{store.close();}main.post(new Runnable(){public void run(){if(closed||token!=request)return;render();if(result.isEmpty()){message("Otobüs hattı bulunamadı.");return;}String[] names=new String[result.size()];for(int i=0;i<names.length;i++)names[i]=result.get(i).code+" · "+result.get(i).name;new AlertDialog.Builder(activity).setTitle("Hat ve yön seç").setItems(names,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int which){loadBus(result.get(which));}}).show();}});}});}
 private void loadBus(final CatalogStore.Item item){final int token=++request;heading.setText("Güzergâh yükleniyor…");worker.execute(new Runnable(){public void run(){JourneyData.Route loaded=null;try{loaded=RouteRepository.load(activity,city,item,false);}catch(Exception ignored){}final JourneyData.Route data=loaded;main.post(new Runnable(){public void run(){if(closed||token!=request)return;if(data==null||data.stops.size()<2){render();message("Sıralı durak verisi bulunamadı.");return;}setRoute(data,false);}});}});}
 private void showStops(){if(!active&&planned!=null){showPlan(planned);return;}if(stops.isEmpty()){message("Önce hat seç.");return;}String[] labels=new String[stops.size()];for(int i=0;i<labels.length;i++)labels[i]=(i==current&&active?"● ":i==board?"Biniş · ":i==destination?"İniş · ":"")+ (i+1)+". "+stops.get(i).name;new AlertDialog.Builder(activity).setTitle(lineName+" · Güzergâh").setItems(labels,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int which){JourneyData.Station station=stops.get(which);if(valid(station)){map.center(station.lat,station.lon,15);map.selectedStop(station);}}}).setNeutralButton("Tüm rotayı göster",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int which){map.fitContent();}}).setNegativeButton("Kapat",null).show();}
 private void setRoute(JourneyData.Route data,boolean isRail){stop();route=data;rail=isRail;lineName=data.code+" · "+data.name;stops.clear();stops.addAll(data.stops);board=-1;destination=-1;current=-1;twoSent=false;approachSent=false;arrivalSent=false;legSeconds=null;timetable=false;map.selectedStop(null);map.route(data);map.fitContent();render();}
 private void chooseStop(final boolean end){if(active){message("Önce yolculuğu bitir.");return;}if(stops.size()<2){message("Önce hat seç.");return;}final ArrayList<Integer> choices=new ArrayList<Integer>();for(int i=0;i<stops.size();i++){if(end&&(board<0||i==board||!rail&&i<board))continue;choices.add(Integer.valueOf(i));}if(choices.isEmpty()){message("Önce biniş durağını seç veya diğer hat yönünü aç.");return;}String[] names=new String[choices.size()];for(int i=0;i<names.length;i++)names[i]=stops.get(choices.get(i).intValue()).name;new AlertDialog.Builder(activity).setTitle(end?"İniş durağı":"Biniş durağı").setItems(names,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int which){int p=choices.get(which).intValue();if(end)destination=p;else{board=p;destination=-1;}current=-1;twoSent=false;approachSent=false;arrivalSent=false;prepareTiming();if(end)map.selectedStop(stops.get(p));if(valid(stops.get(p)))map.center(stops.get(p).lat,stops.get(p).lon,15);render();}}).show();}
 private static boolean valid(JourneyData.Station s){return s.lat>=35&&s.lat<=43&&s.lon>=25&&s.lon<=45;}
 private static double meters(JourneyData.Station a,JourneyData.Station b){double dx=(a.lon-b.lon)*Math.cos((a.lat+b.lat)*Math.PI/360.0),dy=a.lat-b.lat;return Math.sqrt(dx*dx+dy*dy)*111195.0;}
 private void prepareTiming(){legSeconds=null;timetable=false;if(board<0||destination<0||route==null)return;if(rail){if(planned==null){legSeconds=RailEstimator.journeySeconds(activity,city,route.code,stops,destination>board?1:-1);}else{for(JourneyData.RailLine l:rails){if(!route.code.equals(l.id))continue;int first=l.stations.indexOf(stops.get(0)),last=l.stations.indexOf(stops.get(stops.size()-1));if(first<0||last<0||Math.abs(last-first)!=stops.size()-1)continue;long[] all=RailEstimator.journeySeconds(activity,city,l.id,l.stations,last>first?1:-1);if(all!=null){legSeconds=new long[stops.size()-1];for(int i=0;i<legSeconds.length;i++)legSeconds[i]=all[last>first?first+i:first-i-1];}break;}}timetable=legSeconds!=null;}if(legSeconds==null){legSeconds=new long[stops.size()-1];for(int i=0;i<legSeconds.length;i++){JourneyData.Station a=stops.get(i),b=stops.get(i+1);legSeconds[i]=valid(a)&&valid(b)?Math.max(1,Math.round(meters(a,b)/(rail?8.0:4.0)+20)):-1;}}}
 private long estimateMinutes(int from){if(destination<0||from==destination)return 0;if(legSeconds==null)return -1;int dir=destination>from?1:-1;long seconds=0;for(int i=from;i!=destination;i+=dir){long leg=legSeconds[Math.min(i,i+dir)];if(leg<0)return -1;if(i==from&&active)leg=Math.max(1,leg-(SystemClock.elapsedRealtime()-segmentStart)/1000);seconds+=leg;}return Math.max(1,(seconds+59)/60);}
 private void start(){if(board<0||destination<0||board==destination){message("Biniş ve iniş durağı seç.");return;}prepareTiming();if(rail&&timetable){new AlertDialog.Builder(activity).setTitle("Metro tünel takibi").setMessage("GPS kesildiğinde sefer modeliyle durak ve iniş uyarıları tahmini ilerleyebilir. Gecikmelerde yanlış zamanlı uyarı olabilir. İstasyon anonslarını kontrol et.").setPositiveButton("Tarife tahminiyle başlat",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){begin(true);}}).setNeutralButton("GPS / elle",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){begin(false);}}).setNegativeButton("Vazgeç",null).show();}else begin(false);}
 private void begin(boolean clock){clockProgress=clock;current=board;step=destination>board?1:-1;active=true;twoSent=false;approachSent=false;arrivalSent=false;hits=0;fix=null;lastFix=0;progressSource=0;segmentStart=SystemClock.elapsedRealtime();render();requestLocation(true);checkAlert(0);main.removeCallbacks(journeyTick);main.postDelayed(journeyTick,5000);}
 private void requestLocation(boolean prompt){if(closed||paused||(!active&&!locatingOrigin)||registered||locations==null)return;try{locations.requestLocationUpdates(LocationManager.GPS_PROVIDER,Build.VERSION.SDK_INT<11?5000L:3000L,0f,this);registered=true;}catch(SecurityException denied){if(prompt)try{Activity.class.getMethod("requestPermissions",String[].class,Integer.TYPE).invoke(activity,new Object[]{new String[]{"android.permission.ACCESS_FINE_LOCATION","android.permission.ACCESS_COARSE_LOCATION"},Integer.valueOf(7311)});}catch(Exception e){message("Konum izni yok; durakları elle ilerletebilirsin.");}}catch(Exception e){message("GPS yok; durakları elle ilerletebilirsin.");}}
 private void releaseLocation(){if(registered&&locations!=null)try{locations.removeUpdates(this);}catch(Exception ignored){}registered=false;}
 private void stop(){active=false;main.removeCallbacks(journeyTick);releaseLocation();if(!closed)render();}
 private void advance(int source){if(!active||current==destination)return;current+=step;hits=0;progressSource=source;segmentStart=SystemClock.elapsedRealtime();checkAlert(source);if(current==destination){active=false;main.removeCallbacks(journeyTick);releaseLocation();}render();}
 private void checkAlert(int source){int left=Math.abs(destination-current);String suffix=source==2?" · Tarife tahmini; istasyon anonsunu kontrol et.":source==1?" · GPS yakınlık tahmini":" · Seçilen / elle doğrulanan durak";String body=stops.get(destination).name+suffix;if(left==2&&!twoSent){twoSent=true;alert("İniş durağına 2 durak kaldı"+(source==2?" (tahmin)":""),body);}if(left==1&&!approachSent){approachSent=true;alert("İniş durağına 1 durak kaldı"+(source==2?" (tahmin)":""),body);}if(left==0&&!arrivalSent){arrivalSent=true;alert(source==2?"Tahmini iniş durağın yakında":"İniş durağın",body);}}
 @SuppressWarnings("deprecation") private void alert(String title,String body){
  if(watch){try{android.os.Vibrator vibrator=(android.os.Vibrator)activity.getSystemService(Context.VIBRATOR_SERVICE);if(vibrator!=null)vibrator.vibrate(new long[]{0,160,90,220},-1);}catch(Exception ignored){}}new AlertDialog.Builder(activity).setTitle(title).setMessage(body).setPositiveButton("Tamam",null).show();
  Intent intent=new Intent(activity,TransitActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP|Intent.FLAG_ACTIVITY_CLEAR_TOP);
  if(Build.VERSION.SDK_INT>=23)try{Class.forName("org.transittr.ModernApproach").getMethod("postJourney",Context.class,String.class,String.class,Intent.class).invoke(null,activity,title,body,intent);return;}catch(Exception ignored){}
  try{int flags=PendingIntent.FLAG_UPDATE_CURRENT|(Build.VERSION.SDK_INT>=23?0x04000000:0);PendingIntent open=PendingIntent.getActivity(activity,17303,intent,flags);Notification n;
   if(Build.VERSION.SDK_INT<23){n=new Notification(android.R.drawable.ic_dialog_info,title,System.currentTimeMillis());n.setLatestEventInfo(activity,title,body,open);}
   else {Class<?> cls=Class.forName("android.app.Notification$Builder");Object b=cls.getConstructor(Context.class).newInstance(activity);cls.getMethod("setSmallIcon",Integer.TYPE).invoke(b,android.R.drawable.ic_dialog_info);cls.getMethod("setContentTitle",CharSequence.class).invoke(b,title);cls.getMethod("setContentText",CharSequence.class).invoke(b,body);cls.getMethod("setContentIntent",PendingIntent.class).invoke(b,open);n=(Notification)cls.getMethod("build").invoke(b);}
   n.flags|=Notification.FLAG_AUTO_CANCEL;n.defaults|=Notification.DEFAULT_SOUND;((NotificationManager)activity.getSystemService(Context.NOTIFICATION_SERVICE)).notify(17303,n);
  }catch(Exception ignored){}
 }
 private void render(){manualSelectors.setVisibility(route!=null&&planned==null?View.VISIBLE:View.GONE);heading.setText(lineName.length()==0?"Nereye gidiyorsun?":lineName);boardButton.setText(board<0?"Biniş durağı":stops.get(board).name);destButton.setText(destination<0?"İniş durağı":stops.get(destination).name);boardButton.setEnabled(!active);destButton.setEnabled(!active);startButton.setText(active?"Yolculuğu bitir":"Yolculuğu başlat");startButton.setEnabled(board>=0&&destination>=0);nextButton.setEnabled(active);
  if(board<0||destination<0){remaining.setText("— durak · — dk");detail.setText("Başlangıç ve hedef seç veya manuel hat aç.");return;}
  int from=active||arrivalSent?current:board;int left=Math.abs(destination-from);long minutes=estimateMinutes(from);remaining.setText(left+" durak · "+(minutes<0?"—":minutes==0?"0 dk":"≈ "+minutes+" dk"));
  String status=active?(fix!=null&&System.currentTimeMillis()-lastFix<15000?"GPS yakınlık takibi":clockProgress&&timetable?"Tarife tahmini · GPS yok":"GPS bekleniyor · gerekirse elle ilerlet"):arrivalSent?(progressSource==2?"Tahmini varış · durağı kontrol et":"Yolculuk tamamlandı"):"Bindiğinde yolculuğu başlat.";
  detail.setText("İniş: "+stops.get(destination).name+(left>0?"\nSonraki: "+stops.get(from+(destination>from?1:-1)).name:"")+"\n"+status+"\n"+(timetable?"Süre: sefer modeli tahmini":"Süre: mesafe ve varsayılan hız tahmini")+" · canlı ETA değil.");
 }
 public void onLocationChanged(Location value){if(locatingOrigin&&!paused&&!closed&&value!=null&&value.hasAccuracy()&&value.getAccuracy()<=100&&Math.abs(System.currentTimeMillis()-value.getTime())<=30000){locatingOrigin=false;main.removeCallbacks(gpsTimeout);releaseLocation();setPlace(new JourneyData.Station("Konumum",value.getLatitude(),value.getLongitude()),false);return;}if(!active||paused||closed||value==null||!value.hasAccuracy()||value.getAccuracy()>45||Math.abs(System.currentTimeMillis()-value.getTime())>30000)return;fix=value;lastFix=System.currentTimeMillis();JourneyData.Station next=stops.get(current+step);if(valid(next)){float[] result=new float[1];Location.distanceBetween(value.getLatitude(),value.getLongitude(),next.lat,next.lon,result);JourneyData.Station previous=stops.get(current);double threshold=valid(previous)?Math.min(65,meters(previous,next)*0.30):45;if(result[0]+value.getAccuracy()*0.4<threshold){if(++hits>=2)advance(1);}else hits=0;}render();}
 public void onProviderEnabled(String provider){}public void onProviderDisabled(String provider){fix=null;render();}public void onStatusChanged(String provider,int status,Bundle extras){}
 public void pause(boolean value){paused=value;map.pause(value);main.removeCallbacks(journeyTick);if(value){main.removeCallbacks(gpsTimeout);releaseLocation();fix=null;hits=0;}else if(locatingOrigin){requestLocation(false);main.postDelayed(gpsTimeout,30000);}else if(active){segmentStart=SystemClock.elapsedRealtime();requestLocation(false);main.post(journeyTick);}}
 public void permissionChanged(){requestLocation(false);}
 public void close(){closed=true;releaseLocation();worker.shutdownNow();main.removeCallbacksAndMessages(null);map.close();}
}
