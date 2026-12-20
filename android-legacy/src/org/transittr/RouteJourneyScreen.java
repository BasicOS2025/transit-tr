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
 private final TextView heading,remaining,detail,phase,summaryWalk,summaryWait,summaryRide,exitEta,destinationEta,walkingInfo;private final Button walkingButton;private WalkGuide walking;private JourneyData.Station walkFrom,walkTarget,walkGps;private double walkAlong,walkDistance=-1,walkSeconds=-1,walkPlanAdjustment,walkMetersAdjustment;private boolean finalWalk,walkPending,walkConsent;private int walkGeneration,walkHits;private final LinearLayout metrics;private final ProgressBar progress;private boolean expanded;
 private final Button boardButton,destButton,startButton,nextButton,originButton,targetButton;private final LinearLayout manualSelectors;
 private final TextView radarPreview;private boolean radarPending;private long lastRadarAt;
 private int plannedIndex=-1,boardingHits;private long waitAt,liveWait=-1,waitRequestedAt,arrivedAt,trafficCheckedAt;private boolean waitPending,trafficPending,manualWaiting;private String candidateBus="",ridingBus="";private long candidateBoardAt=-1,exitAt=-1,exitSampleAt,exitRequestedAt;private boolean exitPending;private long localDeparture=-1,boardingReadyElapsed,previewRequestedAt,previewDeparture=-1,previewReady;private boolean previewPending;private String previewSource="";private String localWaitSource="";private int waitToken;private String suggestedRoute="";private long lastAutoSwitch,delayCheckedAt;private boolean delayPending,boardingDialog;private double distanceToBoard=-1;private JourneyData.Station originPlace,targetPlace;private JourneyPlanner.Plan planned;private boolean locatingOrigin;private long arrivalTarget;private int routePreference;private Button planOptions;
 private final LocationManager locations;
 private final ArrayList<JourneyData.Station> stops=new ArrayList<JourneyData.Station>();
 private JourneyData.Route route;
 private String lineName="";
 private int board=-1,destination=-1,current=-1,step=1,request;
 private boolean uiHidden,foregroundJourney;private boolean rail,active,closed,paused,registered,twoSent,approachSent,arrivalSent,clockProgress;
 private long[] legSeconds;private boolean timetable;private long segmentStart;private int progressSource;
 private final Runnable journeyTick=new Runnable(){public void run(){if(closed||paused||!active)return;long now=SystemClock.elapsedRealtime();if(rail&&clockProgress&&timetable&&(fix==null||System.currentTimeMillis()-lastFix>15000)&&now-segmentStart>=legSeconds[Math.min(current,current+step)]*1000L){advance(2);}else render();if(active){requestExitEta();requestMetroPreview();checkScheduleRisk();main.postDelayed(this,5000);}}};
 private long lastFix,predictedArrival,lastDeparture=-1,nextLastDeparture=-1;private boolean lastWarned,transferWarned;private boolean boardingAlert,missedAlert,distanceAlert;
 private Location fix;
 private int hits;private final RouteDeviation deviation=new RouteDeviation();
 public RouteJourneyScreen(Activity a,LinearLayout body,int city,ArrayList<JourneyData.RailLine> lines){
  activity=a;watch=a.getPackageName().equals("org.transittr.wear");this.city=city;rails=lines;theme=ThemeColors.of(a);locations=(LocationManager)a.getSystemService(Context.LOCATION_SERVICE);
  // Use ordinary native views on API 8 as well as new devices.
  LinearLayout setup=new LinearLayout(a);setup.setOrientation(1);setup.setPadding(dp(10),dp(2),dp(10),dp(4));body.addView(setup,new LinearLayout.LayoutParams(-1,-2));
  heading=text("Nereye gidiyorsun?",18,theme.ink);heading.setTypeface(Typeface.DEFAULT,Typeface.BOLD);heading.setSingleLine(true);heading.setEllipsize(android.text.TextUtils.TruncateAt.END);setup.addView(heading);
  LinearLayout endpoints=new LinearLayout(a);endpoints.setOrientation(1);endpoints.setPadding(dp(5),dp(4),dp(5),dp(4));endpoints.setBackgroundDrawable(shape(theme.surface,16));setup.addView(endpoints,new LinearLayout.LayoutParams(-1,-2));
  LinearLayout first=new LinearLayout(a);first.setGravity(Gravity.CENTER_VERTICAL);endpoints.addView(first);
  originButton=button("Nereden?",new Runnable(){public void run(){choosePlace(false);}});originButton.setGravity(Gravity.CENTER_VERTICAL|Gravity.LEFT);originButton.setPadding(dp(12),0,dp(5),0);first.addView(originButton,new LinearLayout.LayoutParams(0,accessibleHeight(42),1));
  Button gps=button("GPS",new Runnable(){public void run(){useGps();}});gps.setContentDescription("Konumumu kullan");gps.setTextColor(theme.blue);addSpaced(first,gps,new LinearLayout.LayoutParams(dp(62),accessibleHeight(42)));
  View rule=new View(a);rule.setBackgroundColor(theme.rule);LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,dp(1));rp.topMargin=dp(3);rp.bottomMargin=dp(3);endpoints.addView(rule,rp);
  LinearLayout second=new LinearLayout(a);second.setGravity(Gravity.CENTER_VERTICAL);endpoints.addView(second);
  targetButton=button("Nereye? Yer veya adres ara",new Runnable(){public void run(){choosePlace(true);}});targetButton.setGravity(Gravity.CENTER_VERTICAL|Gravity.LEFT);targetButton.setPadding(dp(12),0,dp(5),0);second.addView(targetButton,new LinearLayout.LayoutParams(0,accessibleHeight(44),1));
  Button find=button("Rota bul",new Runnable(){public void run(){planRoute();}});primary(find);addSpaced(second,find,new LinearLayout.LayoutParams(dp(90),accessibleHeight(44)));
  LinearLayout tools=new LinearLayout(a);if(watch)tools.setOrientation(1);setup.addView(tools);tools.addView(button("Manuel hat",new Runnable(){public void run(){chooseLine();}}),new LinearLayout.LayoutParams(watch?-1:0,accessibleHeight(watch?44:36),watch?0:1));addSpaced(tools,button("Güzergâh",new Runnable(){public void run(){showStops();}}),new LinearLayout.LayoutParams(watch?-1:0,dp(watch?44:36),watch?0:1));planOptions=button("Plan ayarı",new Runnable(){public void run(){choosePlanOptions();}});addSpaced(tools,planOptions,new LinearLayout.LayoutParams(watch?-1:0,dp(watch?44:36),watch?0:1));addSpaced(tools,button("Deneyim",new Runnable(){public void run(){experienceMenu();}}),new LinearLayout.LayoutParams(watch?-1:0,dp(watch?44:36),watch?0:1));
  final LinearLayout selectors=new LinearLayout(a);selectors.setVisibility(View.GONE);setup.addView(selectors);manualSelectors=selectors;
  boardButton=button("Biniş durağı",new Runnable(){public void run(){chooseStop(false);}});destButton=button("İniş durağı",new Runnable(){public void run(){chooseStop(true);}});
  selectors.addView(boardButton,new LinearLayout.LayoutParams(0,accessibleHeight(42),1));addSpaced(selectors,destButton,new LinearLayout.LayoutParams(0,accessibleHeight(42),1));
  map=new OsmMapView(a);map.metro(false);map.center(CityRegistry.get(city).lat,CityRegistry.get(city).lon,12);body.addView(map,new LinearLayout.LayoutParams(-1,watch?dp(172):0,watch?0:1));
  LinearLayout panel=new LinearLayout(a);panel.setOrientation(1);panel.setPadding(dp(14),dp(6),dp(14),dp(6));panel.setBackgroundDrawable(shape(theme.surface,22));body.addView(panel,new LinearLayout.LayoutParams(-1,-2));
  phase=text("ROTA PLANLA",11,theme.blue);phase.setTypeface(Typeface.DEFAULT,Typeface.BOLD);panel.addView(phase);
  if(!watch){
   LinearLayout radarCard=new LinearLayout(a);radarCard.setOrientation(1);radarCard.setPadding(dp(12),dp(9),dp(12),dp(9));radarCard.setBackgroundDrawable(shape(theme.input,16));
   TextView radarHeading=text("◉ Yolculuk Radarı",17,theme.ink);radarHeading.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
   radarCard.addView(radarHeading);radarPreview=text("Hedefini seç ve yeni fırsatları tara",12,theme.muted);
   radarCard.addView(radarPreview);
   LinearLayout.LayoutParams rpRadar=new LinearLayout.LayoutParams(-1,-2);rpRadar.topMargin=dp(6);rpRadar.bottomMargin=dp(7);
   panel.addView(radarCard,rpRadar);radarCard.setOnClickListener(new View.OnClickListener(){public void onClick(View v){intelligenceMenu();}});
   radarCard.setContentDescription("Yolculuk Radarı ve akıllı ulaşım asistanları");
  }else radarPreview=null;
  if(!watch){final TextView toggle=text("Ayrıntılar ⌄",12,theme.blue);toggle.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);panel.addView(toggle,new LinearLayout.LayoutParams(-1,dp(32)));toggle.setOnClickListener(new View.OnClickListener(){public void onClick(View v){expanded=!expanded;detail.setMaxLines(expanded?9:3);toggle.setText(expanded?"Ayrıntıları daralt ⌃":"Ayrıntılar ⌄");}});}
  
  remaining=text("— durak · — dk",24,theme.ink);remaining.setTypeface(Typeface.DEFAULT,Typeface.BOLD);panel.addView(remaining);exitEta=text("",14,theme.ink);exitEta.setVisibility(View.GONE);panel.addView(exitEta);destinationEta=text("",13,theme.muted);destinationEta.setVisibility(View.GONE);panel.addView(destinationEta);walkingInfo=text("",13,theme.ink);walkingInfo.setVisibility(View.GONE);panel.addView(walkingInfo);walkingButton=button("Yaya yolu",new Runnable(){public void run(){offerWalking();}});walkingButton.setVisibility(View.GONE);panel.addView(walkingButton,new LinearLayout.LayoutParams(-1,dp(38)));
  metrics=new LinearLayout(a);metrics.setOrientation(watch?1:0);panel.addView(metrics,new LinearLayout.LayoutParams(-1,-2));summaryWalk=metric(metrics,"Yürüme");summaryWait=metric(metrics,"Bekleme");summaryRide=metric(metrics,"Araç içi");metrics.setVisibility(View.GONE);
  progress=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(100);progress.setVisibility(View.GONE);panel.addView(progress,new LinearLayout.LayoutParams(-1,dp(8)));
  detail=text("Başlangıç ve hedef seç; uygun hatları bul.",13,theme.muted);detail.setMaxLines(watch?10:3);detail.setEllipsize(android.text.TextUtils.TruncateAt.END);detail.setPadding(0,dp(4),0,dp(4));panel.addView(detail);
  LinearLayout controls=new LinearLayout(a);if(watch)controls.setOrientation(1);panel.addView(controls);
  startButton=button("Yolculuğu başlat",new Runnable(){public void run(){if(finalWalk){stop();planned=null;plannedIndex=-1;arrivalSent=true;render();}else if(active)stop();else if(planned!=null&&plannedIndex<0){selectPlanLeg(planned,0);}else if(planned==null&&!manualWaiting&&board>=0&&destination>=0){manualWaiting=true;arrivalSent=false;resetWait();render();requestLocation(true);requestWait();}else start();}});primary(startButton);
  nextButton=button("Durağı geçtim",new Runnable(){public void run(){if(finalWalk)finishWalking();else if(active)advance(0);else if(waitingForBoard()){markAtBoard();}}});
  controls.addView(startButton,new LinearLayout.LayoutParams(watch?-1:0,dp(44),watch?0:1));addSpaced(controls,nextButton,new LinearLayout.LayoutParams(watch?-1:0,dp(44),watch?0:1));
  render();if(!watch)WearJourneyControl.attach(this);main.postDelayed(waitingTick,15000);
 }
 private TextView metric(LinearLayout row,String label){LinearLayout cell=new LinearLayout(activity);cell.setOrientation(1);cell.setPadding(dp(7),dp(6),dp(7),dp(6));cell.setBackgroundDrawable(shape(theme.input,10));cell.addView(text(label,11,theme.muted));TextView value=text("—",14,theme.ink);value.setTypeface(Typeface.DEFAULT,Typeface.BOLD);cell.addView(value);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(watch?-1:0,-2,watch?0:1);if(row.getChildCount()>0){if(watch)p.topMargin=dp(4);else p.leftMargin=dp(4);}p.bottomMargin=dp(4);row.addView(cell,p);return value;}
 private void updateMetrics(){metrics.setVisibility(planned==null&&!waitingForBoard()?View.GONE:View.VISIBLE);progress.setVisibility(board>=0&&destination>=0&&active?View.VISIBLE:View.GONE);if(active&&board>=0&&destination>=0){progress.setProgress(100*Math.abs(current-board)/Math.max(1,Math.abs(destination-board)));}phase.setText(active?"YOLCULUKTA":arrivalSent?"VARIŞ":waitingForBoard()?(arrivedAt>0?(rail?"İSTASYONDA BEKLİYORSUN":"DURAKTA BEKLİYORSUN"):(rail?(plannedIndex>0?"AKTARMA · İSTASYONA GİT":"BİNİŞ İSTASYONUNA GİT"):"BİNİŞ DURAĞINA GİT")):planned!=null?"ÖNERİLEN ROTA":"ROTA PLANLA");if(planned!=null){summaryWalk.setText(duration(planned.walkSeconds));summaryWait.setText(duration(planned.waitSeconds));summaryRide.setText(duration(planned.rideSeconds));if(waitingForBoard()){if(distanceToBoard>=0)summaryWalk.setText("≈ "+Math.round(walkDistance>=0?walkDistance:distanceToBoard)+" m");summaryWait.setText(waitLabel());}else if(active&&hasNextMetro()){summaryWait.setText(metroPreviewLabel());}}else if(waitingForBoard()){summaryWalk.setText(distanceToBoard>=0?"≈ "+Math.round(distanceToBoard)+" m":"—");summaryWait.setText(waitLabel());summaryRide.setText("—");}}
 private void addSpaced(LinearLayout parent,View v,LinearLayout.LayoutParams p){p.leftMargin=dp(5);parent.addView(v,p);}
 private void primary(Button b){b.setBackgroundDrawable(shape(theme.blue,14));b.setTextColor(theme.dark?0xff102033:0xffffffff);b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);}
 private int dp(float v){return(int)(v*activity.getResources().getDisplayMetrics().density+.5f);}
 private GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
 private int accessibleHeight(int base){float scale=activity.getResources().getConfiguration().fontScale;return dp(Math.round(base*Math.max(1f,Math.min(2f,scale))));}
 private TextView text(String s,int size,int color){TextView t=new TextView(activity);t.setText(AppLanguage.text(activity,s));t.setTextColor(color);t.setTextSize(size);return t;}
 private Button button(String s,final Runnable action){Button b=new Button(activity);b.setText(AppLanguage.text(activity,s));b.setTextSize(13);b.setTextColor(theme.ink);b.setSingleLine(activity.getResources().getConfiguration().fontScale<=1.15f);if(activity.getResources().getConfiguration().fontScale>1.15f)b.setMaxLines(2);b.setEllipsize(android.text.TextUtils.TruncateAt.END);b.setBackgroundDrawable(shape(theme.input,16));b.setOnClickListener(new View.OnClickListener(){public void onClick(View v){action.run();}});return b;}
 private void message(String s){if(!uiHidden)Toast.makeText(activity,s,Toast.LENGTH_LONG).show();}
  private void configurePlaces(){
  final EditText input=new EditText(activity);input.setSingleLine(true);input.setHint("https://photon.komoot.io/api/");input.setText(OsmPlaces.endpoint(activity));
  new TransitDialogs.Builder(activity).setTitle("OSM arama sunucusu").setMessage("Varsayılan Photon. Photon veya Nominatim arama adresi girebilirsin. Arama yalnız isteğinle yapılır; arama metni ve seçili şehir sağlayıcıya gönderilir, cihaz GPS konumu gönderilmez. Kamu servisleri yoğun kullanımda kısıtlanabilir. © OpenStreetMap contributors, ODbL.").setView(input).setPositiveButton("Kaydet",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){try{OsmPlaces.configure(activity,input.getText().toString());message("Arama adresi kaydedildi.");}catch(Exception e){message(e.getMessage());}}}).setNeutralButton("Photon varsayılan",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){try{OsmPlaces.configure(activity,OsmPlaces.DEFAULT);message("Photon seçildi.");}catch(Exception ignored){}}}).setNegativeButton("Kapat",null).show();
 }
 private void choosePlace(final boolean target){
  if(active){message("Önce yolculuğu bitir.");return;}
  final EditText input=new EditText(activity);input.setSingleLine(true);input.setHint(target?"Kafe, restoran, AVM, adres...":"Adres veya yer adı");
  new TransitDialogs.Builder(activity).setTitle(target?"Nereye?":"Nereden?").setView(input).setPositiveButton("Yer ara",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){findPlace(input.getText().toString(),target,true);}}).setNeutralButton("Yerel durak ara",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){findPlace(input.getText().toString(),target,false);}}).setNegativeButton("Kapat",null).show();
 }
 private void findPlace(final String query,final boolean target,final boolean osm){
  if(query.trim().length()<2){message("En az iki karakter yaz.");return;}if(osm&&OsmPlaces.endpoint(activity).length()==0){configurePlaces();return;}
  final int token=++request;heading.setText("Yer aranıyor…");worker.execute(new Runnable(){public void run(){
   final ArrayList<JourneyData.Station> found=new ArrayList<JourneyData.Station>();String error="";
   try{if(osm)found.addAll(OsmPlaces.search(activity,CityRegistry.get(city).name,query));else{CatalogStore store=new CatalogStore(activity);try{for(CatalogStore.Item r:store.page(city,1,query,0).items)if(r.hasPosition()){JourneyData.Station p=new JourneyData.Station(r.name,r.lat,r.lon);p.code=r.code;found.add(p);}}finally{store.close();}}}catch(Exception e){error=e.getMessage();}
   final String problem=error;main.post(new Runnable(){public void run(){if(closed||token!=request)return;render();if(found.isEmpty()){message(problem==null||problem.length()==0?"Yer bulunamadı.":problem);return;}
    String[] labels=new String[found.size()];for(int i=0;i<labels.length;i++)labels[i]=found.get(i).name;
    new TransitDialogs.Builder(activity).setTitle(osm?"Yer seç · © OpenStreetMap":"Yerel durak seç").setItems(labels,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){setPlace(found.get(w),target);}}).show();
   }});
  }});
 }
 private boolean autoPlanFromGps;
 public void setExploreTarget(JourneyData.Station p){if(valid(p)){setPlace(p,true);autoPlanFromGps=true;useGps();}}
 private void setPlace(JourneyData.Station p,boolean target){if(locatingOrigin){locatingOrigin=false;autoPlanFromGps=false;main.removeCallbacks(gpsTimeout);releaseLocation();}tripStarted=0;tripPlan=null;walkConsent=false;stop();++request;route=null;stops.clear();board=destination=current=-1;legSeconds=null;timetable=false;lineName="";arrivalSent=false;map.route(null);if(target){targetPlace=p;targetButton.setText(p.name);}else{originPlace=p;originButton.setText(p.name);}map.center(p.lat,p.lon,15);map.selectedStop(p);planned=null;plannedIndex=-1;manualWaiting=false;resetWait();heading.setText("Nereye gidiyorsun?");render();if(originPlace!=null&&targetPlace!=null)detail.setText("Rota bulmaya hazır.");}
 private void useGps(){if(active){message("Önce yolculuğu bitir.");return;}if(locations==null){autoPlanFromGps=false;message("GPS bulunamadı.");return;}locatingOrigin=true;heading.setText("GPS konumu alınıyor…");requestLocation(true);main.removeCallbacks(gpsTimeout);main.postDelayed(gpsTimeout,30000);}
 private final Runnable gpsTimeout=new Runnable(){public void run(){if(locatingOrigin){locatingOrigin=false;autoPlanFromGps=false;releaseLocation();render();message("GPS konumu alınamadı; başlangıcı elle seçebilirsin.");}}};
 private static String km(double m){return String.format(java.util.Locale.US,"%.2f km",m/1000);}
 private static String duration(double seconds){return Math.round(seconds/60)+" dk";}
 private String clock(long at){java.text.SimpleDateFormat f=new java.text.SimpleDateFormat("dd.MM HH:mm",Locale.US);f.setTimeZone(TimeZone.getTimeZone("GMT+03:00"));return f.format(new Date(at));}
 private void choosePlanOptions(){if(active){message("Önce yolculuğu bitir.");return;}new TransitDialogs.Builder(activity).setTitle("Yolculuk planı").setItems(new String[]{"Hedef varış saati"+(arrivalTarget>0?" · "+clock(arrivalTarget):""),"Şimdi yola çık","Rota tercihi: "+preferenceName(),"Hareket hatırlatıcısını iptal et","Yer arama ayarı","Saatlik trafik profili"},new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){if(w==0)chooseArrivalDay();else if(w==1){arrivalTarget=0;++request;planOptions.setText("Plan ayarı");}else if(w==2)choosePreference();else if(w==3){DepartureReminder.cancel(activity);message("Hareket hatırlatıcısı iptal edildi.");}else if(w==4)configurePlaces();else historicalSettings();}}).show();}
 private static final String HISTORY_PREF="historical-traffic-v1";
 private HistoricalTraffic history(){try{return HistoricalTraffic.parse(activity.getSharedPreferences(HISTORY_PREF,0).getString("city-"+city,""));}catch(Exception e){return null;}}
 private void historicalSettings(){final SharedPreferences prefs=activity.getSharedPreferences(HISTORY_PREF,0);final String key="city-"+city;HistoricalTraffic current=history();final EditText csv=new EditText(activity);csv.setText(prefs.getString(key,""));csv.setTextColor(theme.ink);csv.setTextSize(12);csv.setMinLines(4);csv.setMaxLines(8);csv.setHint("0,14,14,14,14,14,14,14\n…\n23,... (yalnız biçim örneği)");new TransitDialogs.Builder(activity).setTitle("Yerel saatlik trafik profili").setMessage((current==null?"Profil yok.":"Şu saat: 10 km için tarihsel "+Math.round(current.minutesAt(System.currentTimeMillis()))+" dk.")+"\nKullanım hakkın bulunan CSV: saat 0–23, Pzt, Sal, Çar, Per, Cum, Cmt, Paz; dakika/10 km. Seçili şehir için cihazda saklanır. Canlı trafik değildir.").setView(csv).setPositiveButton("Kaydet",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){try{String raw=csv.getText().toString().trim();HistoricalTraffic.parse(raw);prefs.edit().putString(key,raw).commit();++request;message("Yerel profil kaydedildi. Rota bul ile kullan.");}catch(Exception e){message("Profil geçersiz: 24 saat ve her satırda 7 dakika değeri gerekli. Önceki profil korundu.");}}}).setNeutralButton("Profili sil",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){prefs.edit().remove(key).commit();++request;message("Yerel trafik profili silindi.");}}).setNegativeButton("Kapat",null).show();}
  private String preferenceName(){return routePreference==1?"Az aktarma":routePreference==2?"Kısa yürüyüş":routePreference==3?"Konforlu":routePreference==4?"Hava koşullarına uygun":routePreference==5?"Az efor":routePreference==6?"En az bekleme":routePreference==7?"Asansör kaydı bulunan istasyonlar":routePreference==8?"En düşük ücret (bulunan rotalar)":"Hızlı";}
  private void choosePreference(){new TransitDialogs.Builder(activity).setTitle("Rota tercihi").setSingleChoiceItems(new String[]{"En hızlı bulunan rota","Bulunan rotalarda az aktarma","Kısa yürüyüş sınırı (500 m / aktarma 150 m)","Konfor puanı: az bekleme + az aktarma","Hava şartlarına uygun: az yürüyüş","Az efor: yürüyüş, aktarma ve bekleme","En az bekleme (bulunan rotalar)","Asansör kaydı bulunan raylı durakları öne çıkar · İstanbul verisi","En düşük ücret (bulunan rotalar)"},routePreference,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){routePreference=w;++request;d.dismiss();message("Tercih: "+preferenceName()+". Rota bul ile hesapla.");}}).setNegativeButton("Kapat",null).show();}
  private String comparisonBadge(JourneyPlanner.Plan plan,ArrayList<JourneyPlanner.Plan> plans){boolean fastest=true,leastWalk=true,leastTransfers=true;for(JourneyPlanner.Plan other:plans){if(other==plan)continue;if(other.seconds<plan.seconds)fastest=false;if(other.walkMeters<plan.walkMeters)leastWalk=false;if(other.transfers<plan.transfers)leastTransfers=false;}if(routePreference==7)return "Asansör kaydı öncelikli";if(routePreference==1&&leastTransfers)return "Az aktarma";if(routePreference==2&&leastWalk)return "En az yürüme";if(fastest)return "En hızlı";if(leastTransfers)return "Az aktarma";if(leastWalk)return "En az yürüme";return "Alternatif";}
 private void chooseArrivalDay(){new TransitDialogs.Builder(activity).setTitle("Hedef varış günü · Türkiye saati").setItems(new String[]{"Bugün","Yarın","2 gün sonra","3 gün sonra","4 gün sonra","5 gün sonra","6 gün sonra","7 gün sonra"},new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,final int day){Calendar now=Calendar.getInstance(TimeZone.getTimeZone("GMT+03:00"));TimePickerDialog picker=new TimePickerDialog(activity,new TimePickerDialog.OnTimeSetListener(){public void onTimeSet(TimePicker p,int h,int m){long target=ArrivalPlan.target(System.currentTimeMillis(),day,h,m);if(!ArrivalPlan.future(target,System.currentTimeMillis())){message("Gelecekteki bir saat seç.");return;}arrivalTarget=target;++request;planOptions.setText("Varış "+clock(target));if(originPlace!=null&&targetPlace!=null)planRoute();}},day>0?8:now.get(Calendar.HOUR_OF_DAY),day>0?0:now.get(Calendar.MINUTE),true);picker.show();}}).show();}
 private void arrivalDetails(final JourneyPlanner.Plan p,final long target){final long departure=ArrivalPlan.leaveAt(target,p.seconds);if(departure<0)return;final long reminder=departure-5*60000L;String info="Hedef varış: "+clock(target)+"\nÖnerilen hareket: "+clock(departure)+"\nTahmini yolculuk: "+duration(p.seconds)+" + 10 dk pay\nYürüme: "+duration(p.walkSeconds)+" · Bekleme: "+duration(p.waitSeconds)+" · Araç: "+duration(p.rideSeconds)+(p.historicalTraffic?"\nTarihsel trafik profili kullanıldı; canlı yol verisi değil.":"")+"\nBu geleceğe yönelik süre tahminidir; sefer veya varış garantisi değildir. Güncel tarifeyi kontrol et."+(departure<=System.currentTimeMillis()?"\nÖnerilen hareket saati geçmiş.":"");AlertDialog dialog=new TransitDialogs.Builder(activity).setTitle("Hareket saati asistanı").setMessage(info).setPositiveButton("Rotayı göster",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){showPlan(p);}}).setNeutralButton("5 dk önce hatırlat",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){if(!ArrivalPlan.future(reminder,System.currentTimeMillis())){message("Hatırlatma saati geçmiş.");return;}try{DepartureReminder.schedule(activity,reminder,departure);message("Hareket hatırlatıcısı ayarlandı; önceki hareket hatırlatıcısı değiştirildi. Android geciktirebilir, yeniden başlatınca tekrar ayarla.");if(Build.VERSION.SDK_INT>=24)try{Class.forName("org.transittr.ModernApproach").getMethod("offerNotificationSettings",Activity.class).invoke(null,activity);}catch(Exception ignored){}showPlan(p);}catch(Exception e){message("Hatırlatıcı ayarlanamadı.");}}}).setNegativeButton("Kapat",null).create();dialog.show();if(reminder<=System.currentTimeMillis())dialog.getButton(DialogInterface.BUTTON_NEUTRAL).setEnabled(false);}
 /** Verify each bus boarding against a current provider arrival; never substitute a fixed wait. */
 private JourneyPlanner.Costs liveCosts(final JourneyPlanner.Costs base,final long deadline){
  return liveCosts(base,deadline,false);
 }
 private JourneyPlanner.Costs liveCosts(final JourneyPlanner.Costs base,final long deadline,final boolean schedule){
  final long epoch=System.currentTimeMillis();final HashMap<String,long[]> cache=new HashMap<String,long[]>();final HashMap<String,Long> planned=new HashMap<String,Long>();
  return new JourneyPlanner.Costs(){
   public double ride(JourneyPlanner.Line l,JourneyData.Station a,JourneyData.Station b){return base.ride(l,a,b);}
   public double wait(JourneyPlanner.Line l,JourneyData.Station st,double arrival){
    if(l.rail)return base.wait(l,st,arrival);
    String[] parts=l.code.split("_");String line=parts[0],dir=city==1&&parts.length>1&&(parts[1].equals("G")||parts[1].equals("D"))?parts[1]:"";
    String key=st.code+"|"+l.code;long[] times=cache.get(key);
    if(times==null){
     // An API timeout, an unsupported stop, or an empty feed is NOT proof of no service.
     // Treat missing evidence as unavailable for live-only planning; not as proof of no service.
     if(cache.size()>=LiveBoardingPolicy.MAX_STOPS_PER_SEARCH||closed||SystemClock.elapsedRealtime()>deadline||!(WidgetFavorites.valid(city,st.code,line,dir)||GtfsRealtime.usableStop(activity,city,st.code,line))){if(!schedule)return Double.POSITIVE_INFINITY;times=new long[0];}else{
     times=new long[0];
     try{JourneyData.Snapshot snap=exitSnapshot(st.code,line,dir);long now=System.currentTimeMillis();ArrayList<Long> found=new ArrayList<Long>();if(snap.sourceAgeSeconds<=180)for(JourneyData.Vehicle v:snap.rows)if(JourneyWarnings.freshArrival(snap,v,st.code,line,l.code,dir,now))found.add(Long.valueOf(now+v.etaSeconds*1000L));times=new long[found.size()];for(int i=0;i<times.length;i++)times[i]=found.get(i).longValue();Arrays.sort(times);}catch(Exception ignored){}
     cache.put(key,times);}
    }
    long ready=epoch+(long)Math.ceil(arrival*1000);long earliest=-1;long threshold=Math.max(ready,System.currentTimeMillis());for(long t:times)if(t>=threshold){earliest=t;break;}
    if(schedule&&!closed&&SystemClock.elapsedRealtime()<deadline){String sk=key+"|"+threshold/60000;Long value=planned.get(sk);if(value==null&&planned.size()<LiveBoardingPolicy.MAX_STOPS_PER_SEARCH){long t=-1;try{t=new StreamCatalog(activity).nextDeparture(city,st.code,l.code,threshold);}catch(Exception ignored){}value=Long.valueOf(t);planned.put(sk,value);}if(value!=null&&value.longValue()>=threshold&&(earliest<0||value.longValue()<earliest))earliest=value.longValue();}
    return earliest>=threshold?(earliest-ready)/1000.0:Double.POSITIVE_INFINITY;
   }
  };
 }
 private boolean liveBoardings(JourneyPlanner.Plan p,long deadline){return liveBoardings(p,deadline,false);}
 private boolean liveBoardings(JourneyPlanner.Plan p,long deadline,boolean allowSchedule){
  long at=System.currentTimeMillis();JourneyData.Station prev=p.origin;
  double oldWait=p.waitSeconds,newWait=0;
  p.liveBoardings=p.scheduledBoardings=p.estimatedBoardings=0;
  for(int i=0;i<p.legs.size();i++){
   if(closed)return false;
   JourneyPlanner.Leg l=p.legs.get(i);if(l.stops.isEmpty())return false;
   JourneyData.Station st=l.stops.get(0);long ready=personalBoardingReady(at,meters(prev,st),i>0);
   if(!l.rail){
    String[] parts=l.code.split("_");String line=parts[0],dir=city==1&&parts.length>1&&(parts[1].equals("G")||parts[1].equals("D"))?parts[1]:"";
    long departure=-1;
    if(SystemClock.elapsedRealtime()<=deadline&&(WidgetFavorites.valid(city,st.code,line,dir)||GtfsRealtime.usableStop(activity,city,st.code,line))){
     try{JourneyData.Snapshot snap=exitSnapshot(st.code,line,dir);long received=System.currentTimeMillis();departure=LiveBoardingPolicy.earliest(snap,st.code,line,l.code,dir,received,Math.max(ready,received));}catch(Exception ignored){}
    }
    boolean scheduled=false;
    if(departure<0&&allowSchedule)try{departure=new StreamCatalog(activity).nextDeparture(city,st.code,l.code,Math.max(ready,System.currentTimeMillis()));scheduled=departure>=Math.max(ready,System.currentTimeMillis());}catch(Exception ignored){}
    if(departure<ready){if(!allowSchedule)return false;p.estimatedBoardings++;newWait+=l.waitSeconds;at=ready+(long)Math.ceil((l.waitSeconds+l.rideSeconds)*1000);prev=l.stops.get(l.stops.size()-1);continue;}
    l.waitSeconds=Math.max(0,(departure-ready)/1000.0);if(scheduled)p.scheduledBoardings++;else p.liveBoardings++;
   }
   newWait+=l.waitSeconds;at=ready+(long)Math.ceil((l.waitSeconds+l.rideSeconds)*1000);prev=l.stops.get(l.stops.size()-1);
  }
  p.waitSeconds=newWait;p.seconds+=newWait-oldWait;return allowSchedule||LiveBoardingPolicy.verified(p);
 }
 private void planRoute(){
  if(active){message("Önce yolculuğu bitir.");return;}if(originPlace==null||targetPlace==null){message("Başlangıç ve hedef seç.");return;}
  final JourneyData.Station from=originPlace,to=targetPlace;final long target=arrivalTarget;final int preference=routePreference;final HistoricalTraffic profile=history();if(target>0&&!ArrivalPlan.future(target,System.currentTimeMillis())){message("Varış saati geçmiş; yeni saat seç.");return;}final int token=++request;heading.setText("Uygun hatlar aranıyor…");
  worker.execute(new Runnable(){public void run(){
   JourneyPlanner.Network net=new JourneyPlanner.Network();String issue="";try{if(NetworkCatalog.city(city))CityCatalogOTA.network(activity,city,net);else new StreamCatalog(activity).journeyNetwork(city,net);}catch(Exception e){issue="Bu şehirde çevrimdışı otobüs ağı eksik. ";}
   net.rails(rails);
    if(city==0){
     Calendar serviceDay=Calendar.getInstance(TimeZone.getTimeZone("GMT+03:00"));
     serviceDay.setTimeInMillis(target>0?target:System.currentTimeMillis());
     int weekday=serviceDay.get(Calendar.DAY_OF_WEEK);
     int dayIndex=weekday==Calendar.SATURDAY?1:weekday==Calendar.SUNDAY?2:0;
     try{
      HashSet<String> sparse=EgoScheduleAsset.sparseLines(activity,dayIndex);
      for(Iterator<JourneyPlanner.Line> it=net.lines.iterator();it.hasNext();){
       JourneyPlanner.Line line=it.next();if(!line.rail&&sparse.contains(line.code))it.remove();
      }
     }catch(Exception ignored){} // Missing timetable means unknown frequency, never infer sparse service.
    }
    WeatherTravel conditions=null;if(target==0)try{conditions=RoadWeather.fetch(activity,city).travel;}catch(Exception ignored){}final WeatherTravel weather=conditions;final boolean rainMode=weather!=null&&weather.limitedWalking();TrafficFeed traffic=null;if(target==0&&TrafficFeed.endpoint(activity).length()>0)try{traffic=TrafficFeed.load(activity,city);}catch(Exception ignored){}final TrafficFeed feed=traffic;final BusMotion.Costs costs=new BusMotion.Costs(target==0?BusMotion.RECENT.samples(city,System.currentTimeMillis()):new ArrayList<BusMotion.Sample>(),feed==null?JourneyPlanner.DEFAULT_COSTS:feed);final JourneyPlanner.Costs learnedCosts=NavigationLearning.costs(activity,city,costs);final ArrayList<JourneyPlanner.Plan> plans=JourneyPlanner.findAlternatives(net,from,to,learnedCosts,Math.min(preference==5?350:preference==2||preference==4?500:1000,weather==null?1000:weather.accessMeters()),Math.min(preference==5?100:preference==2||preference==4?150:300,weather==null?300:weather.transferMeters()),selectedWalkSpeed(),NavigationLearning.transferBuffer(activity,city));for(JourneyPlanner.Plan p:plans){p.rainMode=rainMode;p.weatherLabel=rainMode?weather.label():"";}final boolean historyAllowed=target>0;final WeeklyTraffic weekly=city==0&&historyAllowed?WeeklyTraffic.load(activity):null;boolean adjusted=false;boolean weeklyMatched=false;if(historyAllowed)for(JourneyPlanner.Plan p:plans){long ref=target>0?ArrivalPlan.leaveAt(target,p.seconds):System.currentTimeMillis();boolean matched=weekly!=null&&weekly.adjust(p,ref);weeklyMatched|=matched;if(!matched&&profile!=null)profile.adjust(p,ref);adjusted|=p.historicalTraffic;}if(target==0){long deadline=SystemClock.elapsedRealtime()+45000;for(Iterator<JourneyPlanner.Plan> it=plans.iterator();it.hasNext();)if(!liveBoardings(it.next(),deadline,true))it.remove();}final boolean useHistory=adjusted;final boolean useWeekly=weeklyMatched;if(preference==0)Collections.sort(plans,new Comparator<JourneyPlanner.Plan>(){public int compare(JourneyPlanner.Plan a,JourneyPlanner.Plan b){int score=Double.compare(JourneyPlanner.preferredSeconds(a),JourneyPlanner.preferredSeconds(b));return score!=0?score:Double.compare(a.seconds,b.seconds);}});if(preference==1)Collections.sort(plans,new Comparator<JourneyPlanner.Plan>(){public int compare(JourneyPlanner.Plan a,JourneyPlanner.Plan b){return a.transfers!=b.transfers?a.transfers-b.transfers:Double.compare(a.seconds,b.seconds);}});if(preference==2||rainMode&&preference==0)Collections.sort(plans,new Comparator<JourneyPlanner.Plan>(){public int compare(JourneyPlanner.Plan a,JourneyPlanner.Plan b){int c=Double.compare(a.walkMeters,b.walkMeters);return c!=0?c:Double.compare(a.seconds,b.seconds);}});if(preference==3)Collections.sort(plans,new Comparator<JourneyPlanner.Plan>(){public int compare(JourneyPlanner.Plan a,JourneyPlanner.Plan b){int c=JourneyComfort.score(b)-JourneyComfort.score(a);return c!=0?c:Double.compare(a.seconds,b.seconds);}});
   if(preference==4)Collections.sort(plans,new Comparator<JourneyPlanner.Plan>(){public int compare(JourneyPlanner.Plan a,JourneyPlanner.Plan b){int c=Double.compare(a.walkMeters,b.walkMeters);return c!=0?c:a.transfers-b.transfers;}});
   if(preference==5)Collections.sort(plans,new Comparator<JourneyPlanner.Plan>(){public int compare(JourneyPlanner.Plan a,JourneyPlanner.Plan b){int c=Double.compare(JourneyComfort.effort(a),JourneyComfort.effort(b));return c!=0?c:Double.compare(a.seconds,b.seconds);}});
   if(preference==6)Collections.sort(plans,new Comparator<JourneyPlanner.Plan>(){public int compare(JourneyPlanner.Plan a,JourneyPlanner.Plan b){int c=Double.compare(a.waitSeconds,b.waitSeconds);return c!=0?c:Double.compare(a.seconds,b.seconds);}});if(preference==7)Collections.sort(plans,new Comparator<JourneyPlanner.Plan>(){public int compare(JourneyPlanner.Plan a,JourneyPlanner.Plan b){int c=StationAccessibility.preferenceScore(b)-StationAccessibility.preferenceScore(a);return c!=0?c:Double.compare(a.seconds,b.seconds);}});
   if(preference==8)Collections.sort(plans,new Comparator<JourneyPlanner.Plan>(){public int compare(JourneyPlanner.Plan a,JourneyPlanner.Plan b){long x=FareSettings.total(activity,city,a),y=FareSettings.total(activity,city,b);if(x<0)x=Long.MAX_VALUE;if(y<0)y=Long.MAX_VALUE;return x==y?Double.compare(a.seconds,b.seconds):x<y?-1:1;}});
    final String warning=issue;
   main.post(new Runnable(){public void run(){if(closed||token!=request)return;map.traffic(feed);map.weeklyTraffic(useWeekly?weekly:null,target>0&&!plans.isEmpty()?WeeklyTraffic.periodAt(ArrivalPlan.leaveAt(target,plans.get(0).seconds)):-1);render();if(weather!=null&&weather.severe())message(weather.label()+". Resmi uyarıları ve yol durumunu kontrol et; su basmış yollara girme. Rota güvenlik garantisi değildir.");if(plans.isEmpty()){message(warning+"Şu anda canlı veya tarifeli seferlerle uygulanabilir rota bulunamadı. Bu, hatların çalışmadığını göstermez. Güncel bilgiyi tekrar kontrol edin.");return;}
    String[] options=new String[plans.size()];for(int i=0;i<plans.size();i++){JourneyPlanner.Plan p=plans.get(i);StringBuilder b=new StringBuilder();for(JourneyPlanner.Leg l:p.legs){if(b.length()>0)b.append(" → ");b.append(l.code);}options[i]=comparisonBadge(p,plans)+" · "+(target==0?p.evidenceLabel()+" · ":"")+"Konfor "+JourneyComfort.score(p)+"/100 · ≈ "+Math.round(p.seconds/60)+" dk · "+p.transfers+" aktarma · "+km(p.totalMeters())+" · yürüyüş "+duration(p.walkSeconds)+" · bekleme "+duration(p.waitSeconds)+" · araç "+duration(p.rideSeconds)+(target>0?" · hareket "+clock(ArrivalPlan.leaveAt(target,p.seconds)):"")+"\n"+FareSettings.summary(activity,city,p)+"\n"+StationAccessibility.summary(p)+"\n"+b;}
    new TransitDialogs.Builder(activity).setTitle(target==0?(rainMode?weather.label()+" · hava koşullarına uygun":"Rota · canlı / tarife / model ayrımı"):useHistory?"Rota · tarihsel trafik tahmini":target>0?"Hedef varış · süre tahmini":feed==null?(costs.hasSamples()?"Otobüs hareketi destekli rota · tahmini":"Rota seçenekleri · tahmini"):"Trafiğe göre rota seçenekleri · tahmini").setItems(options,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){if(closed||paused||token!=request)return;if(target>0)arrivalDetails(plans.get(w),target);else showPlan(plans.get(w));}}).show();
   }});
  }});
 }
 private void showPlan(final JourneyPlanner.Plan p){tripStarted=0;tripPlan=null;walkConsent=false;stop();route=null;stops.clear();board=destination=current=-1;legSeconds=null;manualSelectors.setVisibility(View.GONE);
  manualWaiting=false;resetWait();planned=p;plannedIndex=-1;JourneyData.Route full=new JourneyData.Route();full.schematic=true;StringBuilder summary=new StringBuilder(p.evidenceLabel()+"\nKonfor "+JourneyComfort.score(p)+"/100 · ≈ "+Math.round(p.seconds/60)+" dk · "+p.transfers+" aktarma · "+km(p.totalMeters())+"\n"+StationAccessibility.summary(p)+"\nYürüyüş "+duration(p.walkSeconds)+" · bekleme "+duration(p.waitSeconds)+" · araç "+duration(p.rideSeconds)+"\n");
  double directWalk=meters(p.origin,p.destination)/1.1; if(directWalk>0&&directWalk<p.seconds&&directWalk<=1800)summary.append("Doğrudan yürüyüş daha hızlı olabilir: ≈ ").append(duration(directWalk)).append(" (kuş uçuşu alt sınır; yaya yolu doğrulanmadı).\n");summary.append(FareSettings.summary(activity,city,p)).append("\n");JourneyData.Station prev=p.origin;for(JourneyPlanner.Leg l:p.legs){JourneyData.Station first=l.stops.get(0);ArrayList<JourneyData.Station> walk=new ArrayList<JourneyData.Station>();walk.add(prev);walk.add(first);full.parts.add(walk);full.parts.add(l.stops);full.stops.addAll(l.stops);prev=l.stops.get(l.stops.size()-1);summary.append(l.code).append(": ").append(first.name).append(" → ").append(prev.name).append(" · bekleme ≈ ").append(duration(l.waitSeconds)).append(" · araç ≈ ").append(duration(l.rideSeconds)).append("\n");}
  ArrayList<JourneyData.Station> end=new ArrayList<JourneyData.Station>();end.add(prev);end.add(p.destination);full.parts.add(end);map.route(full);map.selectedStop(p.destination);map.fitContent();heading.setText("Önerilen rota");detail.setText(summary.toString()+(p.rainMode?p.weatherLabel+" · Open-Meteo şehir modeli; yol güvenliği teyidi değil. ":"")+(p.historicalTraffic?"Tarihsel şehir profili kullanıldı. ":"")+"Canlı olarak işaretlenmeyen binişlerde sefer garantisi yoktur. Tarife ara durak saati yaklaşık, model biniş saati doğrulanmamıştır. "+JourneyComfort.description());remaining.setText(km(p.totalMeters())+" · ≈ "+Math.round(p.seconds/60)+" dk");startButton.setEnabled(true);startButton.setText("Rotayı başlat");updateMetrics();
  String[] legs=new String[p.legs.size()];for(int i=0;i<legs.length;i++){JourneyPlanner.Leg l=p.legs.get(i);legs[i]=l.code+" · "+l.stops.get(0).name+" → "+l.stops.get(l.stops.size()-1).name+" · bekleme ≈ "+duration(l.waitSeconds)+" · yol ≈ "+duration(l.rideSeconds);}
  new TransitDialogs.Builder(activity).setTitle("Yolculuk bölümleri").setItems(legs,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){selectPlanLeg(p,w);}}).setNegativeButton("Haritayı göster",null).show();
 }
 private void selectPlanLeg(JourneyPlanner.Plan p,int index){JourneyPlanner.Leg l=p.legs.get(index);JourneyData.Route r=new JourneyData.Route();r.code=l.code;r.name=l.name;r.stops.addAll(l.stops);r.parts.add(l.stops);r.schematic=true;setRoute(r,l.rail);planned=p;plannedIndex=index;board=0;destination=stops.size()-1;arrivalSent=false;waitAt=SystemClock.elapsedRealtime();liveWait=-1;waitRequestedAt=0;arrivedAt=0;predictedArrival=0;boardingAlert=false;missedAlert=false;distanceAlert=false;lastWarned=false;transferWarned=false;lastDeparture=nextLastDeparture=-1;distanceToBoard=-1;boardingHits=0;trafficCheckedAt=0;suggestedRoute="";JourneyData.Station previous=index>0?p.legs.get(index-1).stops.get(p.legs.get(index-1).stops.size()-1):p.origin;if(valid(previous)&&valid(stops.get(0))){distanceToBoard=meters(previous,stops.get(0));boardingReadyElapsed=personalBoardingReady(SystemClock.elapsedRealtime(),distanceToBoard,index>0);}beginStats(p,index);prepareTiming();map.selectedStop(stops.get(0));startWalking(previous,stops.get(0),false);render();requestLocation(true);requestWait();loadLastDepartures(p,index);}
 private void chooseLine(){if(!active)planned=null;if(active){message("Önce yolculuğu bitir.");return;}new TransitDialogs.Builder(activity).setTitle("Ulaşım türü").setItems(new String[]{"Otobüs hattı","Metro / tramvay / banliyö"},new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int which){if(which==0)searchBus();else chooseRail();}}).show();}
 private void chooseRail(){
  if(rails.isEmpty()){message("Bu şehir için raylı sistem verisi yok.");return;}
  final String[] labels=new String[rails.size()];for(int i=0;i<labels.length;i++){JourneyData.RailLine l=rails.get(i);labels[i]=l.id+" · "+l.name;}
  new TransitDialogs.Builder(activity).setTitle("Raylı sistem hattı").setItems(labels,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int which){JourneyData.RailLine l=rails.get(which);JourneyData.Route r=new JourneyData.Route();r.code=l.id;r.name=l.name;r.stops.addAll(l.stations);r.parts.add(new ArrayList<JourneyData.Station>(l.stations));r.schematic=true;setRoute(r,true);}}).show();
 }
 private void searchBus(){final EditText search=new EditText(activity);search.setSingleLine(true);search.setHint("Hat numarası veya adı");new TransitDialogs.Builder(activity).setTitle("Otobüs hattı ara").setView(search).setPositiveButton("Ara",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){findBus(search.getText().toString().trim());}}).setNegativeButton("Vazgeç",null).show();}
 private void findBus(final String query){if(query.length()==0){message("Hat numarası veya adı gir.");return;}final int token=++request;heading.setText("Hatlar aranıyor…");worker.execute(new Runnable(){public void run(){final ArrayList<CatalogStore.Item> result=new ArrayList<CatalogStore.Item>();CatalogStore store=new CatalogStore(activity);try{for(CatalogStore.Item i:store.page(city,0,query,0).items)if(i.kind==0&&i.type!=null&&CatalogStore.normalize(i.type).contains("otobus"))result.add(i);}catch(Exception ignored){}finally{store.close();}main.post(new Runnable(){public void run(){if(closed||token!=request)return;render();if(result.isEmpty()){message("Otobüs hattı bulunamadı.");return;}String[] names=new String[result.size()];for(int i=0;i<names.length;i++)names[i]=result.get(i).code+" · "+result.get(i).name;new TransitDialogs.Builder(activity).setTitle("Hat ve yön seç").setItems(names,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int which){loadBus(result.get(which));}}).show();}});}});}
 private void loadBus(final CatalogStore.Item item){final int token=++request;heading.setText("Güzergâh yükleniyor…");worker.execute(new Runnable(){public void run(){JourneyData.Route loaded=null;try{loaded=RouteRepository.load(activity,city,item,false);}catch(Exception ignored){}final JourneyData.Route data=loaded;main.post(new Runnable(){public void run(){if(closed||token!=request)return;if(data==null||data.stops.size()<2){render();message("Sıralı durak verisi bulunamadı.");return;}setRoute(data,false);}});}});}
 private void showStops(){if(!active&&planned!=null){showPlan(planned);return;}if(stops.isEmpty()){message("Önce hat seç.");return;}String[] labels=new String[stops.size()];for(int i=0;i<labels.length;i++)labels[i]=(i==current&&active?"● ":i==board?"Biniş · ":i==destination?"İniş · ":"")+ (i+1)+". "+stops.get(i).name;new TransitDialogs.Builder(activity).setTitle(lineName+" · Güzergâh").setItems(labels,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int which){JourneyData.Station station=stops.get(which);if(valid(station)){map.center(station.lat,station.lon,15);map.selectedStop(station);}}}).setNeutralButton("Tüm rotayı göster",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int which){map.fitContent();}}).setNegativeButton("Kapat",null).show();}
 private void setRoute(JourneyData.Route data,boolean isRail){stop();planned=null;plannedIndex=-1;manualWaiting=false;resetWait();route=data;rail=isRail;lineName=data.code+" · "+data.name;stops.clear();stops.addAll(data.stops);board=-1;destination=-1;current=-1;twoSent=false;approachSent=false;arrivalSent=false;legSeconds=null;timetable=false;map.selectedStop(null);map.route(data);map.fitContent();render();}
 private void chooseStop(final boolean end){if(active){message("Önce yolculuğu bitir.");return;}if(stops.size()<2){message("Önce hat seç.");return;}final ArrayList<Integer> choices=new ArrayList<Integer>();for(int i=0;i<stops.size();i++){if(end&&(board<0||i==board||!rail&&i<board))continue;choices.add(Integer.valueOf(i));}if(choices.isEmpty()){message("Önce biniş durağını seç veya diğer hat yönünü aç.");return;}String[] names=new String[choices.size()];for(int i=0;i<names.length;i++)names[i]=stops.get(choices.get(i).intValue()).name;new TransitDialogs.Builder(activity).setTitle(end?"İniş durağı":"Biniş durağı").setItems(names,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int which){int p=choices.get(which).intValue();manualWaiting=false;resetWait();if(end)destination=p;else{board=p;destination=-1;}current=-1;twoSent=false;approachSent=false;arrivalSent=false;prepareTiming();if(end)map.selectedStop(stops.get(p));if(valid(stops.get(p)))map.center(stops.get(p).lat,stops.get(p).lon,15);render();}}).show();}
 private static boolean valid(JourneyData.Station s){return s!=null&&s.lat>=35&&s.lat<=43&&s.lon>=25&&s.lon<=45;}
 private static double meters(JourneyData.Station a,JourneyData.Station b){double dx=(a.lon-b.lon)*Math.cos((a.lat+b.lat)*Math.PI/360.0),dy=a.lat-b.lat;return Math.sqrt(dx*dx+dy*dy)*111195.0;}
 private static int stationIndex(ArrayList<JourneyData.Station> list,JourneyData.Station s){for(int i=0;i<list.size();i++){JourneyData.Station x=list.get(i);if(x.name.equals(s.name)&&valid(x)&&valid(s)&&meters(x,s)<30)return i;}return -1;}
 private void prepareTiming(){legSeconds=null;timetable=false;if(board<0||destination<0||route==null)return;map.routeDirection(destination>board?1:-1);if(rail){if(planned==null){legSeconds=RailEstimator.journeySeconds(activity,city,route.code,stops,destination>board?1:-1);}else{for(JourneyData.RailLine l:rails){if(!route.code.equals(l.id))continue;int first=stationIndex(l.stations,stops.get(0)),last=stationIndex(l.stations,stops.get(stops.size()-1));if(first<0||last<0||Math.abs(last-first)!=stops.size()-1)continue;long[] all=RailEstimator.journeySeconds(activity,city,l.id,l.stations,last>first?1:-1);if(all!=null){legSeconds=new long[stops.size()-1];for(int i=0;i<legSeconds.length;i++)legSeconds[i]=all[last>first?first+i:first-i-1];}break;}}timetable=legSeconds!=null;}if(legSeconds==null){legSeconds=new long[stops.size()-1];for(int i=0;i<legSeconds.length;i++){JourneyData.Station a=stops.get(i),b=stops.get(i+1);legSeconds[i]=valid(a)&&valid(b)?Math.max(1,Math.round(meters(a,b)/(rail?8.0:4.0)+20)):-1;}}}
 private long estimateMinutes(int from){long live=liveExitSeconds();if(!rail&&active&&live>=0&&from!=destination)return Math.max(1,(live+59)/60);return modelMinutes(from);}
 private long modelMinutes(int from){if(destination<0||from==destination)return 0;if(legSeconds==null)return -1;int dir=destination>from?1:-1;long seconds=0;for(int i=from;i!=destination;i+=dir){long leg=legSeconds[Math.min(i,i+dir)];if(leg<0)return -1;if(i==from&&active)leg=Math.max(1,leg-(SystemClock.elapsedRealtime()-segmentStart)/1000);seconds+=leg;}return Math.max(1,(seconds+59)/60);}
 private void start(){if(delayPending)delayCheckedAt=SystemClock.elapsedRealtime();if(board<0||destination<0||board==destination){message("Biniş ve iniş durağı seç.");return;}prepareTiming();if(rail&&timetable){new TransitDialogs.Builder(activity).setTitle("Metro tünel takibi").setMessage("GPS kesildiğinde sefer modeliyle durak ve iniş uyarıları tahmini ilerleyebilir. Gecikmelerde yanlış zamanlı uyarı olabilir. İstasyon anonslarını kontrol et.").setPositiveButton("Tarife tahminiyle başlat",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){begin(true);}}).setNeutralButton("GPS / elle",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){begin(false);}}).setNegativeButton("Vazgeç",null).show();}else if(!rail&&candidateBus.length()>0&&candidateBoardAt>=0&&SystemClock.elapsedRealtime()-waitAt<=180000&&Math.abs(candidateBoardAt-SystemClock.elapsedRealtime())<=120000){final String id=candidateBus;boardingDialog=true;AlertDialog boardingChoice=new TransitDialogs.Builder(activity).setTitle("Bindiğin otobüs").setMessage("Gelen araç numarasını doğrula: "+id.substring(id.indexOf(':')+1)+". Aynı araçla iniş tahmini takip edilecek.").setPositiveButton("Bu otobüse bindim",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){beginBus(id);}}).setNeutralButton("Başka araç",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){beginBus("");}}).setNegativeButton("Vazgeç",null).create();boardingChoice.setOnDismissListener(new DialogInterface.OnDismissListener(){public void onDismiss(DialogInterface d){boardingDialog=false;}});boardingChoice.show();}else begin(false);}
 private void beginBus(String id){long oldExit=exitAt,oldSample=exitSampleAt;boolean same=id.equals(candidateBus);begin(false);ridingBus=id;if(id.length()>0&&same){exitAt=oldExit;exitSampleAt=oldSample;}render();requestExitEta();}
 private void begin(boolean clock){clearWalking();manualWaiting=false;resetWait();clockProgress=clock;current=board;step=destination>board?1:-1;active=true;startRideLearning();deviation.reset();distanceAlert=false;twoSent=false;approachSent=false;arrivalSent=false;hits=0;fix=null;lastFix=0;progressSource=0;segmentStart=SystemClock.elapsedRealtime();render();requestLocation(true);requestMetroPreview();checkAlert(0);main.removeCallbacks(journeyTick);main.postDelayed(journeyTick,5000);}
 private boolean waitingForBoard(){return !finalWalk&&!active&&!arrivalSent&&(manualWaiting||planned!=null&&plannedIndex>=0)&&board>=0&&destination>=0;}
 private void markAtBoard(){if(!waitingForBoard()||arrivedAt>0)return;finishTransferLearning();clearWalking();arrivedAt=SystemClock.elapsedRealtime();boardingReadyElapsed=arrivedAt;distanceToBoard=0;render();requestWait();checkTrafficAlternative();}
 private void resetWait(){candidateBus="";ridingBus="";candidateBoardAt=-1;exitAt=-1;exitSampleAt=0;exitRequestedAt=0;exitPending=false;waitToken++;waitPending=false;waitRequestedAt=0;boardingReadyElapsed=0;previewRequestedAt=0;previewDeparture=-1;previewReady=0;previewPending=false;previewSource="";liveWait=-1;waitAt=0;localDeparture=-1;localWaitSource="";arrivedAt=0;distanceToBoard=-1;boardingHits=0;boardingAlert=false;missedAlert=false;predictedArrival=0;}
 private long readyElapsed(){return Math.max(SystemClock.elapsedRealtime(),boardingReadyElapsed);}
 private long readyWall(){return System.currentTimeMillis()+Math.max(0,boardingReadyElapsed-SystemClock.elapsedRealtime());}
 private boolean freshWait(){return liveWait>=0&&waitAt>0&&SystemClock.elapsedRealtime()-waitAt<=180000&&JourneyPlanner.waitAfterReady(waitAt+liveWait*1000,readyElapsed())>=0;}
 private String waitLabel(){long wait;if(freshWait()){wait=JourneyPlanner.waitAfterReady(waitAt+liveWait*1000,readyElapsed());return "≈ "+((wait+59)/60)+" dk · canlı bilgi";}if(!rail&&localDeparture>=readyWall())return clock(localDeparture)+" · "+duration(JourneyPlanner.waitAfterReady(localDeparture,readyWall()))+" bekleme · tarife";if(!rail)return waitPending?"Canlı bilgi alınıyor…":"Canlı veya tarifeli varış verisi yok";wait=JourneyPlanner.waitAfterReady(localDeparture,readyWall());if(wait>=0)return "≈ "+((wait+59)/60)+" dk · "+localWaitSource;if(waitPending)return "Hesaplanıyor…";if(planned!=null&&plannedIndex>=0)return duration(planned.legs.get(plannedIndex).waitSeconds)+" · varsayım";return "Tarife yok";}
 private boolean hasNextMetro(){return planned!=null&&planned.nextLeg(plannedIndex)>=0&&planned.legs.get(planned.nextLeg(plannedIndex)).rail;}
 private long metroReady(){if(!active||!hasNextMetro())return -1;long minutes=estimateMinutes(current);if(minutes<0)return -1;JourneyPlanner.Leg next=planned.legs.get(planned.nextLeg(plannedIndex));return personalBoardingReady(System.currentTimeMillis()+minutes*60000L,meters(stops.get(destination),next.stops.get(0)),true);}
 private String metroPreviewLabel(){long ready=metroReady(),seconds=ready<0?-1:JourneyPlanner.waitAfterReady(previewDeparture,ready);if(seconds>=0&&Math.abs(ready-previewReady)<=120000)return "Metro ≈ "+((seconds+59)/60)+" dk · "+previewSource;if(previewPending)return "Metro hesaplanıyor…";return hasNextMetro()?"Metro "+duration(planned.legs.get(planned.nextLeg(plannedIndex)).waitSeconds)+" · varsayım":"—";}
 private void requestMetroPreview(){
  if(!active||!hasNextMetro()||closed||paused||previewPending)return;
  final long ready=metroReady(),elapsed=SystemClock.elapsedRealtime();if(ready<0||previewRequestedAt>0&&elapsed-previewRequestedAt<60000)return;
  previewRequestedAt=elapsed;previewPending=true;final int token=waitToken;final JourneyPlanner.Leg next=planned.legs.get(planned.nextLeg(plannedIndex));final ArrayList<JourneyData.RailLine> localRails=new ArrayList<JourneyData.RailLine>(rails);
  worker.execute(new Runnable(){public void run(){long departure=RailEstimator.nextDeparture(activity,city,next.code,next.stops.get(0),next.stops.get(1),localRails,ready);String source="yerel model";if(city==0)try{JourneyData.RailLine chosen=null;for(JourneyData.RailLine r:localRails)if(next.code.equals(r.id)){chosen=r;break;}if(chosen==null&&next.code.equals("M123"))chosen=RailEstimator.combinedAnkara(localRails);EgoRailClient.Departure official=EgoRailClient.nextDeparture(chosen,next.stops.get(0).name,next.stops.get(1).name,ready);if(official.at>=ready){departure=official.at;source=official.cached?"önbellek":"EGO tarifesi";}}catch(Exception ignored){}final long at=departure;final String label=source;main.post(new Runnable(){public void run(){if(token!=waitToken)return;previewPending=false;if(closed||paused||!active||!hasNextMetro())return;previewDeparture=at;previewReady=ready;previewSource=label;render();}});}});
 }
 private long liveExitSeconds(){long now=SystemClock.elapsedRealtime();return exitAt>=now&&exitSampleAt>0&&now-exitSampleAt<=180000?(exitAt-now+999)/1000:-1;}
 private void renderExitEta(){
  if(rail||destination<0||board<0||(!waitingForBoard()&&!active)){exitEta.setVisibility(View.GONE);return;}
  exitEta.setVisibility(View.VISIBLE);long now=SystemClock.elapsedRealtime(),live=liveExitSeconds();
  if(live>=0&&(active?ridingBus.length()>0:candidateBus.length()>0&&candidateBoardAt>=readyElapsed()&&exitAt>=candidateBoardAt)){
   exitEta.setText("İniş: "+clock(System.currentTimeMillis()+live*1000L)+" · "+duration(live)+" kaldı · Canlı tahmin · "+Math.max(0,(now-exitSampleAt)/1000)+" sn önce");return;}
  long ride=modelMinutes(active?current:board);if(ride<0){exitEta.setText("İniş tahmini alınamadı");return;}
  long depart=now;String label="yerel yolculuk tahmini";
  if(!active){if(freshWait()){depart=waitAt+liveWait*1000L;label="Canlı biniş + yerel süre";}else if(localDeparture>=readyWall()){depart=now+localDeparture-System.currentTimeMillis();label="yerel tarife + süre";}else if(planned!=null&&plannedIndex>=0){depart=readyElapsed()+Math.round(planned.legs.get(plannedIndex).waitSeconds*1000);label="varsayım";}else{exitEta.setText("İniş saati için biniş verisi bekleniyor");return;}}
  long total=Math.max(0,(depart-now+999)/1000)+ride*60;exitEta.setText("İniş: "+clock(System.currentTimeMillis()+total*1000L)+" · "+duration(total)+" kaldı · "+label);
 }
 private long currentExitWall(){
  long now=System.currentTimeMillis(),elapsed=SystemClock.elapsedRealtime(),live=liveExitSeconds();
  if(!rail&&live>=0&&(active?ridingBus.length()>0:candidateBus.length()>0&&candidateBoardAt>=readyElapsed()&&exitAt>=candidateBoardAt))return now+live*1000L;
  long ride=modelMinutes(active?current:board);if(ride<0)return -1;
  long depart=now;if(!active){if(freshWait())depart=now+Math.max(0,waitAt+liveWait*1000L-elapsed);else if(localDeparture>=readyWall())depart=localDeparture;else if(planned!=null&&plannedIndex>=0)depart=readyWall()+(long)Math.ceil(planned.legs.get(plannedIndex).waitSeconds*1000);else return -1;}
  return depart+ride*60000L;
 }
 private void renderDestinationEta(){
  if(planned==null||plannedIndex<0||(!active&&!waitingForBoard())){destinationEta.setVisibility(View.GONE);return;}
  destinationEta.setVisibility(View.VISIBLE);long exit=currentExitWall(),now=System.currentTimeMillis(),next=-1;int index=planned.nextLeg(plannedIndex);
  if(index>=0&&active&&hasNextMetro()){long ready=metroReady();if(ready>=0&&previewDeparture>=ready&&Math.abs(ready-previewReady)<=120000)next=previewDeparture;}
  long arrival=JourneyPlanner.destinationArrival(planned,plannedIndex,exit,next);
  if(arrival<now){destinationEta.setText("Hedef varış tahmini hesaplanıyor…");return;}
  boolean liveBasisNow=!rail&&(liveExitSeconds()>=0||(!active&&freshWait()));long remaining=arrival-now;long margin=Math.max(60000L,Math.min(1800000L,(long)(remaining*(liveBasisNow?.15:.30))));long low=Math.max(now,arrival-margin),high=arrival+margin;
  String label="Hedef: "+planned.destination.name+" · "+clock(arrival)+" · ≈ "+((arrival-now+59999)/60000)+" dk";
  label+="\nTahmini varış aralığı: "+clock(low)+"–"+clock(high)+" · model payı";
  if(index>=0){JourneyPlanner.Leg leg=planned.legs.get(index);label+="\nSıradaki aktarma: "+leg.code+" · "+leg.stops.get(0).name;}
  if(arrivalTarget>0){long diff=arrival-arrivalTarget;label+="\nHedef saate göre "+(diff>0?"≈ "+((diff+59999)/60000)+" dk gecikme":"≈ "+((-diff)/60000)+" dk pay");boolean liveBasis=!rail&&(liveExitSeconds()>=0||(!active&&freshWait()));if(liveBasis&&diff>0)label+="\nOtopilot: hedef saate yetişememe riski";else if(liveBasis&&diff>=-300000L)label+="\nOtopilot: aktarma ve gecikme payı az";else if(!liveBasis)label+="\nCanlı doğrulama sınırlı";}
  destinationEta.setText(label+" · tahmini");
 }
 private JourneyData.Snapshot exitSnapshot(String stop,String line,String direction)throws Exception{
  if(GtfsRealtime.endpoint(activity,city).length()>0)try{JourneyData.Snapshot rt=GtfsRealtime.fetch(activity,city,stop,line);return rt;}catch(Exception ignored){}
  if(city==0)return EgoRealtime.query(stop,line,null);
  WidgetFavorites.Entry e=new WidgetFavorites.Entry();e.city=city;e.stop=stop;e.line=line;e.direction=direction;return WidgetArrivals.fetch(e);
 }
 private String exitAdviceKey="";
 private void requestExitEta(){
  if(closed||paused||rail||!active||exitPending||ridingBus.length()==0||route==null)return;
  long now=SystemClock.elapsedRealtime();if(exitRequestedAt>0&&now-exitRequestedAt<(Build.VERSION.SDK_INT>=23&&!watch?20000:60000))return;
  final String code=route.code,stop=stops.get(destination).code,id=ridingBus;final String[] parts=code.split("_");final String line=parts[0],direction=city==1&&parts.length>1&&(parts[1].equals("G")||parts[1].equals("D"))?parts[1]:"";
  if(!WidgetFavorites.valid(city,stop,line,direction)&&!GtfsRealtime.usableStop(activity,city,stop,line))return;
  exitPending=true;exitRequestedAt=now;final int token=waitToken;
  final int earlier=destination+(destination>board?-1:1);final JourneyData.Station alt=planned!=null&&planned.nextLeg(plannedIndex)<0&&earlier!=current&&earlier!=board&&earlier>=0&&earlier<stops.size()&&(destination>board?earlier>current:earlier<current)?stops.get(earlier):null;
  final JourneyData.Station goal=planned==null?null:planned.destination;final boolean checkAlt=alt!=null&&valid(goal)&&valid(alt)&&valid(stops.get(destination))&&meters(alt,goal)+150<meters(stops.get(destination),goal)&&WidgetFavorites.valid(city,alt.code,line,direction)&&!((id+"|"+stop).equals(exitAdviceKey));
  worker.execute(new Runnable(){public void run(){long found=-1;try{JourneyData.Snapshot snap=exitSnapshot(stop,line,direction);long wall=System.currentTimeMillis();long at=JourneyWarnings.sameBusArrival(snap,id,stop,line,code,direction,wall,wall);if(at>=wall)found=SystemClock.elapsedRealtime()+at-wall;}catch(Exception ignored){}long alternative=-1;if(checkAlt&&found>=0)try{JourneyData.Snapshot snap=exitSnapshot(alt.code,line,direction);long wall=System.currentTimeMillis();long at=JourneyWarnings.sameBusArrival(snap,id,alt.code,line,code,direction,wall,wall);if(at>=wall)alternative=SystemClock.elapsedRealtime()+at-wall;}catch(Exception ignored){}final long altEta=alternative;final long eta=found;final long sampled=SystemClock.elapsedRealtime();main.post(new Runnable(){public void run(){if(token!=waitToken)return;exitPending=false;if(closed||paused||!active||!id.equals(ridingBus))return;if(eta>=0){exitAt=eta;exitSampleAt=sampled;}else if(liveExitSeconds()<0){exitAt=-1;}render();if(checkAlt&&altEta>SystemClock.elapsedRealtime()+90000&&eta>altEta&&current!=earlier&&(destination>board?earlier>current:earlier<current)){exitAdviceKey=id+"|"+stop;message("Yolculuk Otopilotu: "+alt.name+" durağına canlı varış yaklaşık "+((altEta-SystemClock.elapsedRealtime()+59999)/60000)+" dk. Hedefe kuş uçuşu daha yakın; yürüyüş yolunu kontrol et. Mevcut iniş değişmedi.");}}});}});
 }
 private void requestWait(){
  if(closed||paused||!waitingForBoard()||waitPending||route==null)return;
  final long elapsed=SystemClock.elapsedRealtime();final long ready=readyWall();if(waitRequestedAt>0&&elapsed-waitRequestedAt<(rail?60000:Build.VERSION.SDK_INT>=23&&!watch?20000:60000))return;
  waitRequestedAt=elapsed;waitPending=true;final int token=waitToken;final boolean isRail=rail;final JourneyData.Station station=stops.get(board),next=stops.get(board+(destination>board?1:-1)),exitStop=stops.get(destination);final String code=route.code;final String[] parts=code.split("_");final String line=parts[0];final String direction=city==1&&parts.length>1&&(parts[1].equals("G")||parts[1].equals("D"))?parts[1]:"";final ArrayList<JourneyData.RailLine> localRails=new ArrayList<JourneyData.RailLine>(rails);
  worker.execute(new Runnable(){public void run(){
   long departure=-1;String source="yerel tarife";long now=Math.max(ready,System.currentTimeMillis());
   try{if(isRail){departure=RailEstimator.nextDeparture(activity,city,code,station,next,localRails,now);source="metro modeli";}else{departure=new StreamCatalog(activity).nextDeparture(city,station.code,code,now);source="yerel tarife";}}catch(Exception ignored){}
   final long local=departure;final String label=source;
   main.post(new Runnable(){public void run(){if(closed||paused||token!=waitToken||!waitingForBoard())return;localDeparture=local;localWaitSource=label;render();}});
   if(isRail&&city==0){try{JourneyData.RailLine chosen=null;for(JourneyData.RailLine r:localRails)if(code.equals(r.id)){chosen=r;break;}if(chosen==null&&code.equals("M123"))chosen=RailEstimator.combinedAnkara(localRails);final EgoRailClient.Departure official=EgoRailClient.nextDeparture(chosen,station.name,next.name,Math.max(ready,System.currentTimeMillis()));if(official.at>=0)main.post(new Runnable(){public void run(){if(closed||paused||token!=waitToken||!waitingForBoard())return;localDeparture=official.at;localWaitSource=official.cached?"EGO kayıtlı tarife":"EGO tarifesi";render();}});}catch(Exception ignored){}}
   long best=Long.MAX_VALUE;long received=SystemClock.elapsedRealtime(),target=-1,targetSample=0;String chosenId="";
   if(!isRail&&(WidgetFavorites.valid(city,station.code,line,direction)||GtfsRealtime.usableStop(activity,city,station.code,line)))try{WidgetFavorites.Entry e=new WidgetFavorites.Entry();e.city=city;e.stop=station.code;e.line=line;e.direction=direction;JourneyData.Snapshot snap=exitSnapshot(station.code,line,direction);long wall=System.currentTimeMillis();received=SystemClock.elapsedRealtime();BusMotion.RECENT.observe(city,snap,wall);
    for(JourneyData.Vehicle v:snap.rows){if(!JourneyWarnings.freshArrival(snap,v,station.code,line,code,direction,wall)||wall+v.etaSeconds*1000L<ready)continue;if(v.etaSeconds<best){best=v.etaSeconds;chosenId=JourneyWarnings.stableVehicleId(v);}}
    if(chosenId.length()>0&&WidgetFavorites.valid(city,exitStop.code,line,direction))try{JourneyData.Snapshot exits=exitSnapshot(exitStop.code,line,direction);long exitWall=System.currentTimeMillis();long boardingAt=wall+best*1000L;long found=JourneyWarnings.sameBusArrival(exits,chosenId,exitStop.code,line,code,direction,exitWall,boardingAt);if(found>=0){target=SystemClock.elapsedRealtime()+found-exitWall;targetSample=SystemClock.elapsedRealtime();}}catch(Exception ignored){}
   }catch(Exception ignored){}
   final String chosen=chosenId;final long exit=target,exitSample=targetSample;
   final long eta=best,at=received;main.post(new Runnable(){public void run(){if(token!=waitToken)return;waitPending=false;if(closed||paused||!waitingForBoard())return;liveWait=eta==Long.MAX_VALUE?-1:eta;waitAt=at;candidateBus=chosen;candidateBoardAt=liveWait<0?-1:at+liveWait*1000L;exitAt=exit;exitSampleAt=exitSample;if(liveWait>=0&&!isRail){if(planned!=null&&!missedAlert&&JourneyWarnings.possiblyMissed(predictedArrival,waitAt,liveWait)&&arrivedAt>0){missedAlert=true;checkDelayAlternative();}else if(arrivedAt>0&&liveWait<=120&&!boardingAlert){boardingAlert=true;predictedArrival=waitAt+liveWait*1000;alert("Otobüs yaklaşıyor · tahmini",line+" · "+station.name+" · yaklaşık "+Math.max(1,(liveWait+59)/60)+" dk");}else if(liveWait<=120&&predictedArrival>0)predictedArrival=Math.min(predictedArrival,waitAt+liveWait*1000);}render();checkDelayAlternative();}});
  }});
 }
 private String signature(JourneyPlanner.Plan p,int from){StringBuilder b=new StringBuilder();for(int i=from;i<p.legs.size();i++){JourneyPlanner.Leg l=p.legs.get(i);b.append(l.code).append(":").append(l.stops.get(0).name).append(":").append(l.stops.get(l.stops.size()-1).name).append("|");}return b.toString();}
 private double remainingCost(JourneyPlanner.Plan p,int index,JourneyPlanner.Costs feed){double t=0;JourneyData.Station previous=p.legs.get(index).stops.get(0);for(int i=index;i<p.legs.size();i++){JourneyPlanner.Leg l=p.legs.get(i);JourneyPlanner.Line line=new JourneyPlanner.Line(l.code,l.name,l.rail,new int[0]);t+=meters(previous,l.stops.get(0))/1.2+(i>index?60:0)+feed.wait(line,l.stops.get(0),t);for(int k=1;k<l.stops.size();k++)t+=feed.ride(line,l.stops.get(k-1),l.stops.get(k));previous=l.stops.get(l.stops.size()-1);}return t+meters(previous,p.destination)/1.2;}
 private void loadLastDepartures(final JourneyPlanner.Plan p,final int index){worker.execute(new Runnable(){public void run(){long last=-1,next=-1;StreamCatalog catalog=new StreamCatalog(activity);try{JourneyPlanner.Leg l=p.legs.get(index);last=catalog.lastDeparture(city,l.stops.get(0).code,l.code,System.currentTimeMillis());}catch(Exception ignored){}if(index+1<p.legs.size())try{JourneyPlanner.Leg l=p.legs.get(index+1);next=catalog.lastDeparture(city,l.stops.get(0).code,l.code,System.currentTimeMillis());}catch(Exception ignored){}final long a=last,b=next;main.post(new Runnable(){public void run(){if(closed||planned!=p||plannedIndex!=index)return;lastDeparture=a;nextLastDeparture=b;checkScheduleRisk();}});}});}
 private String departureTime(long at){java.text.SimpleDateFormat format=new java.text.SimpleDateFormat("HH:mm",Locale.US);format.setTimeZone(TimeZone.getTimeZone("GMT+03:00"));return format.format(new Date(at));}
 private void checkScheduleRisk(){if(closed||paused||planned==null||plannedIndex<0||arrivalSent)return;long now=System.currentTimeMillis();if(waitingForBoard()&&!lastWarned){long ready=readyWall();if(JourneyWarnings.lastRisk(lastDeparture,ready)){lastWarned=true;alert("Son sefer · planlı tarife","Yerel tarifedeki son kalkış "+departureTime(lastDeparture)+(now>=lastDeparture?" · saati geçmiş olabilir.":" · kaçırma riski var.")+" Canlı kalkış teyidi değildir.");}}
 if(!transferWarned&&nextLastDeparture>0&&plannedIndex+1<planned.legs.size()){JourneyPlanner.Leg leg=planned.legs.get(plannedIndex),next=planned.legs.get(plannedIndex+1);long minutes=active?estimateMinutes(current):0;if(active&&minutes<0)return;double ride=active?minutes*60:leg.rideSeconds;double wait=active?0:freshWait()?Math.max(0,liveWait-(SystemClock.elapsedRealtime()-waitAt)/1000):localDeparture>=now?(localDeparture-now)/1000.0:leg.waitSeconds;double walk=JourneyPlanner.distance(leg.stops.get(leg.stops.size()-1),next.stops.get(0))/selectedWalkSpeed()+NavigationLearning.transferBuffer(activity,city);long ready=now+(long)((ride+wait+walk)*1000);if(JourneyWarnings.lastRisk(nextLastDeparture,ready)){transferWarned=true;alert("Son aktarma riski · tahmini",next.code+" · tarifedeki son kalkış "+departureTime(nextLastDeparture)+". Tahmini varış ve yürüme süresiyle kaçırma riski var; güncel seferi kontrol et.");}}}
 private android.speech.tts.TextToSpeech voice;private boolean voiceReady;private String queuedVoice="",lastInstruction="";private long lastVoiceAt,liveNoticeAt;private String lastNotice="";
 private android.content.SharedPreferences experience(){return activity.getSharedPreferences("journey-experience",0);}
 private void speak(String text){if(closed||paused||uiHidden||!experience().getBoolean("voice",false))return;if(voice==null){queuedVoice=text;try{voice=new android.speech.tts.TextToSpeech(activity,new android.speech.tts.TextToSpeech.OnInitListener(){public void onInit(int status){if(closed||voice==null)return;voiceReady=status==android.speech.tts.TextToSpeech.SUCCESS&&voice.setLanguage(new Locale("tr","TR"))>=0;if(voiceReady){String q=queuedVoice;queuedVoice="";if(q.length()>0)speak(q);}else message("Türkçe sistem seslendirmesi kullanılamıyor.");}});}catch(Exception ignored){}return;}if(!voiceReady){queuedVoice=text;return;}try{voice.speak(text,android.speech.tts.TextToSpeech.QUEUE_FLUSH,null);}catch(Exception ignored){}}
 private void stopVoice(){if(voice!=null){try{voice.shutdown();}catch(Exception ignored){}voice=null;}voiceReady=false;queuedVoice="";}

 private long personalBoardingReady(long now,double meters,boolean transfer){return JourneyPlanner.boardingReady(now,meters,transfer,selectedWalkSpeed(),NavigationLearning.transferBuffer(activity,city));}
 private double manualWalkSpeed(){int mode=experience().getInt("walk-pace-mode",1);return mode==0?.8:mode==2?1.6:1.2;}
 private double selectedWalkSpeed(){return NavigationLearning.walkSpeed(activity,manualWalkSpeed());}
 private long transferBufferMillis(){return Math.round(NavigationLearning.transferBuffer(activity,city)*1000);}
 private boolean learning(){return NavigationLearningModel.allowed(NavigationLearning.enabled(activity),!uiHidden&&!paused&&!closed,active||waitingForBoard()||finalWalk);}
 private long learnWalkAt,learnRideAt,learnTransferAt;private double learnAlong,learnTransferMeters,learnRideBaseline;
 private void resetLearningMeasurements(){learnWalkAt=learnRideAt=learnTransferAt=0;learnAlong=learnTransferMeters=learnRideBaseline=0;}
 private void learnWalking(Location v,WalkGuide.Progress p){if(!learning()||walking==null||!walking.routed||p.off>25||!v.hasSpeed()||v.getAccuracy()>20){learnWalkAt=0;return;}long at=v.getTime();if(learnWalkAt>0&&at-learnWalkAt<10000)return;if(learnWalkAt>0&&at-learnWalkAt<=30000){double observed=NavigationLearningModel.walkSample(v.getSpeed(),v.getAccuracy(),(p.along-learnAlong)*1000/(at-learnWalkAt),true);if(observed>=0)NavigationLearning.walking(activity,observed);}learnWalkAt=at;learnAlong=p.along;}
 private void startRideLearning(){learnRideAt=0;if(!learning()||route==null||board<0||destination<0)return;int direction=destination>board?1:-1;double base=0;JourneyPlanner.Line l=new JourneyPlanner.Line(route.code,route.name,rail,new int[0]);for(int i=board;i!=destination;i+=direction){JourneyData.Station x=stops.get(i),y=stops.get(i+direction);if(!valid(x)||!valid(y))return;base+=JourneyPlanner.DEFAULT_COSTS.ride(l,x,y);}if(base>=90){learnRideAt=SystemClock.elapsedRealtime();learnRideBaseline=base;}}
 private void finishRideLearning(){if(learnRideAt>0&&learning()&&route!=null){double ratio=NavigationLearningModel.rideRatio((SystemClock.elapsedRealtime()-learnRideAt)/1000.0,learnRideBaseline);if(ratio>=0)NavigationLearning.ride(activity,city,route.code,rail,ratio);}learnRideAt=0;}
 private void finishTransferLearning(){if(learnTransferAt>0&&learning()){double extra=NavigationLearningModel.transferExtra((SystemClock.elapsedRealtime()-learnTransferAt)/1000.0,learnTransferMeters,selectedWalkSpeed());if(extra>=0)NavigationLearning.transfer(activity,city,extra);}learnTransferAt=0;}
 private void updateRadarPreview(){
  if(radarPreview==null)return;
  if(radarPending){radarPreview.setText("Canlı seçenekler kontrol ediliyor…");return;}
  if(waitingForBoard()&&freshWait()){
   String t="Canlı biniş · "+waitLabel();
   if(distanceToBoard>=0){
    double d=walking!=null&&walking.routed&&walkDistance>=0?walkDistance:distanceToBoard*1.4;
    long sec=Math.max(0,(waitAt+liveWait*1000-SystemClock.elapsedRealtime()+999)/1000);
    t+=" · "+TransitIntelligence.catchLabel(TransitIntelligence.catchState(d,sec,selectedWalkSpeed(),60));
   }
   radarPreview.setText(t);return;
  }
  if(active){radarPreview.setText("Yolculuk takibi · fırsatlar için dokun");return;}
  if(planned!=null){radarPreview.setText("Rota bulundu · alternatifleri ve hava koşullarını karşılaştır");return;}
  radarPreview.setText(originPlace!=null&&targetPlace!=null?"Hedef hazır · canlı fırsatları tara":"Başlangıç ve hedef seç · akıllı asistanları aç");
 }
 private void intelligenceMenu(){
  if(closed||paused)return;
  final String[] options={"Yolculuk Radarı · fırsat tara","Yetişebilir miyim?","Yağmurdan Kaçış","Konfor Tahmini","Akıllı Çıkış Saati","Aktarma Koruması","Yolculuk Karnesi","Zaman Makinesi","Eski Sinyal Uyarısı","Akıllı Pusula","Tünel Modu","Son Sefer Koruması","Yürüyüş Hızı","Sessiz Navigasyon","Yolculuk Otopilotu"};
  new TransitDialogs.Builder(activity).setTitle("Yolculuk Radarı").setItems(options,new DialogInterface.OnClickListener(){public void onClick(DialogInterface dialog,int which){
   if(which==0)scanRadar();
   else if(which==1)showCatchAssessment();
   else if(which==2)rainEscape();
   else if(which==3)comfortRadar();
   else if(which==4)smartDeparture();
   else if(which==5)transferProtection();
   else if(which==6)journeyReport();
   else if(which==7)timeMachine();
   else if(which==8)ghostSignalReport();
   else if(which==9)smartCompass();
   else if(which==10)tunnelMode();
   else if(which==11)lastTripProtection();
   else if(which==12)walkingMemory();
   else if(which==13)silentNavigation();
   else if(which==14)showAutopilot();
  }}).setNegativeButton("Kapat",null).show();
 }
 private void showAutopilot(){
  if(closed||paused)return;
  if(waitingForBoard()&&freshWait()){
   String body=waitLabel();
   if(distanceToBoard>=0){
    double d=walking!=null&&walking.routed&&walkDistance>=0?walkDistance:distanceToBoard*1.4;
    long eta=Math.max(0,(waitAt+liveWait*1000-SystemClock.elapsedRealtime()+999)/1000);
    body+="\n"+TransitIntelligence.catchLabel(TransitIntelligence.catchState(d,eta,selectedWalkSpeed(),60));
   }
   new TransitDialogs.Builder(activity).setTitle("Yolculuk Otopilotu").setMessage(body).setPositiveButton("Alternatifleri tara",new DialogInterface.OnClickListener(){public void onClick(DialogInterface dialog,int which){scanRadar();}}).setNegativeButton("Kapat",null).show();
  }else scanRadar();
 }
 private void showCatchAssessment(){
  if(!waitingForBoard()||!freshWait()||distanceToBoard<0){
   new TransitDialogs.Builder(activity).setTitle("Yetişebilir miyim?").setMessage("Yetişme hesabı için güncel durağa varış, yürüyüş mesafesi ve konum gerekli. Biniş durağına yürürken, kaynak güncel bilgi sunuyorsa kullanılabilir.").setPositiveButton("Tamam",null).show();return;
  }
  double d=walking!=null&&walking.routed&&walkDistance>=0?walkDistance:distanceToBoard*1.4;
  long eta=Math.max(0,(waitAt+liveWait*1000-SystemClock.elapsedRealtime()+999)/1000);
  double speed=selectedWalkSpeed();int state=TransitIntelligence.catchState(d,eta,speed,60);
  String body="Otobüs tahmini: "+duration(eta)+"\nYürüyüş: yaklaşık "+Math.round(d)+" m / "+duration(d/speed)+"\n"+TransitIntelligence.catchLabel(state)+"\n"+(walking!=null&&walking.routed?"Yaya yolu harita güzergâhına göre.":"Yaya geçidi/kaldırım doğrulanmadı, mesafeye %40 pay eklendi.")+"\nEk 1 dk gecikme payı ayrıldı. Koşma ve güvensiz geçiş önerilmez.";
  new TransitDialogs.Builder(activity).setTitle("Yetişebilir miyim?").setMessage(body).setPositiveButton("Tamam",null).show();
 }
 private double radarCost(JourneyPlanner.Plan p,int preference){
  switch(preference){case 1:return p.transfers;case 2:case 4:return p.walkMeters;case 3:return -JourneyComfort.score(p);case 5:return JourneyComfort.effort(p);case 6:return p.waitSeconds;default:return p.seconds;}
 }
 private void scanRadar(){
  if(closed||paused||radarPending||active||finalWalk){message(active?"Hareket halindeyken rota değişimi önerilmiyor.":"Radar şu anda kullanılamıyor.");return;}
  final JourneyData.Station from=waitingForBoard()?(walkGps!=null?walkGps:arrivedAt>0?stops.get(board):walkFrom):originPlace;
  final JourneyData.Station to=planned!=null?planned.destination:targetPlace;
  if(!valid(from)||!valid(to)){message("Radar için başlangıç ve hedef seç.");return;}
  final JourneyPlanner.Plan existing=planned;final int index=plannedIndex;
  final boolean oldFresh=waitingForBoard()&&freshWait()&&existing!=null&&index>=0&&LiveBoardingPolicy.verified(existing);
  double oldSeconds=-1;
  if(oldFresh){long at=JourneyPlanner.destinationArrival(existing,index,currentExitWall(),-1);if(at>System.currentTimeMillis())oldSeconds=(at-System.currentTimeMillis())/1000.0;}
  final double baseline=oldSeconds;final int radarPreference=routePreference;
  final int token=request;radarPending=true;lastRadarAt=SystemClock.elapsedRealtime();updateRadarPreview();
  worker.execute(new Runnable(){public void run(){
   JourneyPlanner.Plan candidate=null;double saving=0;String note="";WeatherTravel weather=null;
   try{
    JourneyPlanner.Network net=new JourneyPlanner.Network();
    if(NetworkCatalog.city(city))CityCatalogOTA.network(activity,city,net);else new StreamCatalog(activity).journeyNetwork(city,net);net.rails(rails);
    try{weather=RoadWeather.fetch(activity,city).travel;}catch(Exception ignored){}
    final BusMotion.Costs costs=new BusMotion.Costs(BusMotion.RECENT.samples(city,System.currentTimeMillis()),JourneyPlanner.DEFAULT_COSTS);
    long deadline=SystemClock.elapsedRealtime()+45000;
    ArrayList<JourneyPlanner.Plan> choices=JourneyPlanner.find(net,from,to,liveCosts(costs,deadline),weather==null?900:weather.accessMeters(),weather==null?250:weather.transferMeters());
    for(int i=0;i<choices.size()&&i<5;i++){
     JourneyPlanner.Plan p=choices.get(i);
     if(existing!=null&&index>=0&&signature(p,0).equals(signature(existing,index)))continue;
     if(!liveBoardings(p,deadline))continue;
     p.rainMode=weather!=null&&weather.limitedWalking();
     if(candidate==null||radarCost(p,radarPreference)<radarCost(candidate,radarPreference)||(radarCost(p,radarPreference)==radarCost(candidate,radarPreference)&&p.seconds<candidate.seconds))candidate=p;
    }
    if(candidate!=null&&baseline>0)saving=TransitIntelligence.minutesSaved(baseline,candidate.seconds,oldFresh);
   }catch(Exception e){note="Bazı şehir veya hat verileri alınamadı.";}
   final JourneyPlanner.Plan alternative=candidate;final double minutes=saving;
   final String warning=note;final boolean rain=weather!=null&&weather.limitedWalking();
   main.post(new Runnable(){public void run(){
    radarPending=false;updateRadarPreview();
    if(closed||paused||token!=request)return;
    if(alternative==null){new TransitDialogs.Builder(activity).setTitle("Yolculuk Radarı").setMessage(
      "Bu hedef için şu anda doğrulanmış canlı binişlerle farklı bir rota saptanamadı. Bu, araçların çalışmadığı anlamına gelmez. "+warning)
      .setPositiveButton("Tamam",null).show();return;}
    StringBuilder itinerary=new StringBuilder();
    for(JourneyPlanner.Leg leg:alternative.legs){if(itinerary.length()>0)itinerary.append(" → ");itinerary.append(leg.code);}
    String body=(minutes>=2?"Yaklaşık "+Math.round(minutes)+" dk kazanabilirsin!\n\n":baseline>0?"Mevcut rotadan anlamlı derecede hızlı bir seçenek doğrulanamadı.\n\n":"Canlı binişi doğrulanmış bir rota bulundu.\n\n")+
      "Hatlar: "+itinerary+"\nAlternatif: ≈ "+duration(alternative.seconds)+"\nYürüyüş: "+Math.round(alternative.walkMeters)+" m · "+duration(alternative.walkSeconds)+
      (baseline>0?"\nMevcut rota kalan: ≈ "+duration(baseline):"")+"\nKonfor puanı: "+JourneyComfort.score(alternative)+"/100"+
      (rain?"\nYağış modeline göre kısa yürüyüş tercih edildi.":"")+
      "\nDurak varışları canlı kaynaktan; yolculuk ve aktarma süreleri model tahminidir. Kaldırım, iptal, doluluk ve hedefe tam varış garantisi yoktur.";
    new TransitDialogs.Builder(activity).setTitle("Yolculuk Radarı").setMessage(body)
      .setPositiveButton(existing==null||minutes>=2?"Rotayı göster":"Tamam",new DialogInterface.OnClickListener(){public void onClick(DialogInterface dialog,int which){
       if(existing==null||minutes>=2){if(!closed&&!active&&!finalWalk&&token==request)showPlan(alternative);}
      }}).setNegativeButton("Kapat",null).show();
   }});
  }});
 }
 private void rainEscape(){
  if(active||finalWalk){new TransitDialogs.Builder(activity).setTitle("Yağmurdan Kaçış").setMessage(
    "Yolculuk sırasında güvenli olmayan otomatik değişim yapılmaz. Şehir hava modelini kontrol edip güncel uyarılara göre hareket et.")
    .setPositiveButton("Tamam",null).show();return;}
  if(!valid(originPlace)||!valid(targetPlace)){message("Önce başlangıç ve hedef seç.");return;}
  new TransitDialogs.Builder(activity).setTitle("Yağmurdan Kaçış").setMessage(
   "Open-Meteo şehir merkezi modeli kontrol edilir. Yağış/buzlanma varsa daha kısa yürüyüşlü rotalar aranır. Kapalı durak ve yaya geçişi güvenliği doğrulanmış sayılmaz.")
   .setPositiveButton("Kısa yürüyüşlü rota ara",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){routePreference=4;planRoute();}})
   .setNegativeButton("Kapat",null).show();
 }
 private void comfortRadar(){
  if(active||finalWalk){message("Yeni rota seçimi için yolculuğu bitir.");return;}
  if(!valid(originPlace)||!valid(targetPlace)){message("Başlangıç ve hedef seç.");return;}
  new TransitDialogs.Builder(activity).setTitle("Konfor Tahmini").setMessage(
    "Yürüme, aktarma, bekleme ve tahmini sürelerden konfor puanı hesaplanır. Gerçek koltuk, kalabalık, klima, asansör veya engelsiz rota bilgisi gibi gösterilmez.")
    .setPositiveButton("Konforlu rotaları karşılaştır",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){routePreference=3;planRoute();}})
    .setNegativeButton("Kapat",null).show();
 }
 private void smartDeparture(){
  if(active||finalWalk){message("Hareket halindeyken yeni çıkış saati ayarlanmaz.");return;}
  if(!valid(originPlace)||!valid(targetPlace)){message("Önce başlangıç ve hedef seç.");return;}
  chooseArrivalDay(); // Existing departure planning and local reminder use an explicit target time.
 }
 private void transferProtection(){
  if(planned==null||plannedIndex<0){message("Önce bir yolculuk başlat veya binişe hazırlan.");return;}
  int nextIndex=planned.nextLeg(plannedIndex);
  if(nextIndex<0){message("Bu yolculukta başka aktarma yok.");return;}
  long ready=-1;
  if(active&&estimateMinutes(current)>=0&&destination>=0&&destination<stops.size()){
   JourneyPlanner.Leg next=planned.legs.get(nextIndex);
   if(!next.stops.isEmpty())ready=personalBoardingReady(System.currentTimeMillis()+estimateMinutes(current)*60000L,meters(stops.get(destination),next.stops.get(0)),true);
  }
  String result=TransitIntelligence.transferRisk(nextLastDeparture,ready);
  String text="Sıradaki bağlantı: "+(planned.nextLeg(plannedIndex)>=0?planned.legs.get(planned.nextLeg(plannedIndex)).code:"Aktarma yok")+
    "\n"+result+"\nBağlantı saati yerel tarifeden gelir; kesin canlı sefer/iptal bildirimi değildir. Riskler mevcut yolculukta ayrıca kontrol edilir.";
  new TransitDialogs.Builder(activity).setTitle("Aktarma Koruması").setMessage(text).setPositiveButton("Tamam",null).show();
 }
 private String weekKey(){Calendar c=Calendar.getInstance(TimeZone.getTimeZone("GMT+03:00"));return c.get(Calendar.YEAR)+"-"+c.get(Calendar.WEEK_OF_YEAR);}
 private void journeyReport(){
  android.content.SharedPreferences p=experience();if(!p.getBoolean("stats",false)){
   new TransitDialogs.Builder(activity).setTitle("Yolculuk Karnesi").setMessage(
    "Yolculuk istatistikleri kapalı. İzin verirsen tamamlanan yolculukların süre, araç mesafesi ve planlanan yürüyüş bilgileri yalnız bu cihazda saklanır.")
    .setPositiveButton("Yerel kaydı aç",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){experience().edit().putBoolean("stats",true).commit();message("Yerel yolculuk kaydı açıldı.");}})
    .setNegativeButton("Şimdi değil",null).show();return;
  }
  boolean same=weekKey().equals(p.getString("week",""));long trips=same?p.getLong("week-trips",0):0;
  long ride=same?p.getLong("week-meters",0):0,walk=same?p.getLong("week-walk",0):0;
  long sec=same?p.getLong("week-seconds",0):0;
  String summary="Bu hafta: "+trips+" tamamlanan yolculuk\nToplam süre: "+duration(sec)+
    "\nPlanlanan yürüyüş: "+km(walk)+"\nAraç mesafesi: "+km(ride)+
    "\nÖrnek CO₂ farkı: "+String.format(Locale.US,"%.2f",TransitIntelligence.scenarioCarbonKg(ride))+
    " kg (otomobil ile toplu taşıma varsayımı; ölçülmedi).\nVeriler yalnız bu cihazda. Gerçek zaman tasarrufu ölçülmez.";
  long measured=same?p.getLong("week-reliability-n",0):0,onTime=same?p.getLong("week-reliability-ok",0):0;
  summary+="\nSüre tutarlılığı: "+(measured>=3?Math.round(100.0*onTime/measured)+"/100 ("+measured+" kayıt)": "Yetersiz kayıt ("+measured+"/3)")+" · plan + en az 5 dk veya %15 tolerans. Gelecek sefer garantisi değildir.";
  new TransitDialogs.Builder(activity).setTitle("Yolculuk Karnesi").setMessage(summary)
   .setNeutralButton("Aylık karne",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){monthly();}})
   .setPositiveButton("Tamam",null).show();
 }
 private void timeMachine(){
  if(active||finalWalk){message("Zaman Makinesi için önce yolculuğu bitir.");return;}
  if(!valid(originPlace)||!valid(targetPlace)){message("Başlangıç ve hedef seç.");return;}
  new TransitDialogs.Builder(activity).setTitle("Zaman Makinesi").setMessage(
   "Gelecekteki hedef varış saatini seç. Varsa cihazdaki saatlik trafik ve haftalık tarihsel profiller kullanılır. Gelecek otobüs seferi canlı olarak doğrulanamaz.")
   .setPositiveButton("Yarın veya bugün için planla",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){chooseArrivalDay();}})
   .setNeutralButton("Trafik profili",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){historicalSettings();}})
   .setNegativeButton("Kapat",null).show();
 }
 private void ghostSignalReport(){
  if(!waitingForBoard()||stops.isEmpty()||rail){message("Araç sinyali kontrolü için otobüs biniş durağında bekle.");return;}
  final JourneyData.Station station=stops.get(board);
  final String code=route==null?"":route.code;final String[] parts=code.split("_");
  final String line=parts.length==0?"":parts[0],dir=city==1&&parts.length>1&&(parts[1].equals("G")||parts[1].equals("D"))?parts[1]:"";
  if(!WidgetFavorites.valid(city,station.code,line,dir)&&!GtfsRealtime.usableStop(activity,city,station.code,line)){message("Bu durağın canlı sefer kaynağı doğrulanmamış.");return;}
  final int token=waitToken;
  worker.execute(new Runnable(){public void run(){
   String result;
   try{JourneyData.Snapshot snap=exitSnapshot(station.code,line,dir);long now=System.currentTimeMillis();int old=0,fresh=0,unknown=0;
    for(JourneyData.Vehicle v:snap.mapVehicles()){
     if(TransitIntelligence.staleSignal(v,now))old++;
     else if(v.observedAt>0&&now>=v.observedAt&&now-v.observedAt<=180000&&!v.estimated)fresh++;
     else unknown++;
    }
    result="Güncel araç konumu: "+fresh+"\nEski konum sinyali: "+old+"\nZamanı doğrulanamayan: "+unknown+
      "\nBu sayılar sadece alınan kaynak kaydıdır. Araç iptal edildi veya sefer yok anlamına gelmez.";
   }catch(Exception ignored){result="Araçların konum sinyali şu anda kontrol edilemiyor. Sefer iptali çıkarılamaz.";}
   final String text=result;
   main.post(new Runnable(){public void run(){if(closed||paused||token!=waitToken)return;
    new TransitDialogs.Builder(activity).setTitle("Eski Sinyal Uyarısı").setMessage(text).setPositiveButton("Tamam",null).show();
   }});
  }});
 }
 private void smartCompass(){
  JourneyData.Station from=walkGps!=null?walkGps:fix!=null?new JourneyData.Station("Konumum",fix.getLatitude(),fix.getLongitude()):originPlace;
  JourneyData.Station target=waitingForBoard()?stops.get(board):walkTarget!=null?walkTarget:targetPlace;
  if(!valid(from)||!valid(target)){message("Akıllı Pusula için geçerli GPS veya başlangıç ve hedef konumu gerekli.");return;}
  double bearing=TransitIntelligence.bearing(from,target),meters=JourneyPlanner.distance(from,target);
  String body="Hedef: "+target.name+"\nKuzeye göre yön: "+TransitIntelligence.cardinal(bearing)+
    " (≈ "+Math.round(bearing)+"°)\nKuş uçuşu mesafe: "+Math.round(meters)+" m\nTelefonun baktığı yön ölçülmez; yaya yolu ve güvenli geçit için haritayı kontrol et.";
  new TransitDialogs.Builder(activity).setTitle("Akıllı Pusula").setMessage(body).setPositiveButton("Tamam",null).show();
 }
 private void tunnelMode(){
  if(!rail){new TransitDialogs.Builder(activity).setTitle("Tünel Modu").setMessage(
    "Raylı sistem yolculuklarında GPS kesilirse tarife modeliyle yaklaşık durak ilerleme kullanılabilir. Metro hattını seçerek başlat; gerçek geçiş teyidi değildir.")
    .setPositiveButton("Raylı sistemleri aç",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){if(!active)chooseRail();}})
    .setNegativeButton("Kapat",null).show();return;}
  if(active&&timetable){clockProgress=!clockProgress;segmentStart=SystemClock.elapsedRealtime();message(clockProgress?"Tünel modu açık: GPS yokken tarifeye göre tahmini ilerleme; istasyon anonslarını kontrol et.":"Tünel modu kapalı: GPS veya elle durak ilerletme kullanılır.");}
  else message("Tünel modu, raylı hat ve kullanılabilir tarife modeliyle yolculuğu başlatırken seçilebilir.");
 }
 private void lastTripProtection(){
  if(!waitingForBoard()&&!active){message("Son sefer koruması için önce bir yolculuk başlat.");return;}
  String first=lastDeparture>0?"Bu hattın yerel tarifedeki son kalkışı: "+departureTime(lastDeparture):"Bu hattın son kalkış saati bilinmiyor.";
  String transfer=nextLastDeparture>0?"\nSıradaki bağlantının son kalkışı: "+departureTime(nextLastDeparture):"\nSon bağlantı saati doğrulanamadı.";
  new TransitDialogs.Builder(activity).setTitle("Son Sefer Koruması").setMessage(first+transfer+
   "\nTarife bilgileri gerçek iptali veya ek seferi doğrulamaz. Son sefer riski yolculuk sırasında otomatik de denetlenir.")
   .setPositiveButton("Tamam",null).show();
 }
 private void walkingMemory(){
  int selected=experience().getInt("walk-pace-mode",1);
  if(selected<0||selected>2)selected=1;
  new TransitDialogs.Builder(activity).setTitle("Yürüyüş hızı")
   .setSingleChoiceItems(new String[]{"Yavaş · 0,8 m/sn","Normal · 1,2 m/sn","Hızlı · 1,6 m/sn"},selected,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){
    experience().edit().putInt("walk-pace-mode",w).remove("walk-learning").remove("walk-mps").remove("walk-samples").commit();
    if(walking!=null&&walkTarget!=null){WalkGuide.Progress p=walking.progress(walkGps!=null?walkGps:walkFrom,walkAlong);walkSeconds=p.seconds*TransitIntelligence.DEFAULT_WALK_MPS/selectedWalkSpeed();if(waitingForBoard()){boardingReadyElapsed=SystemClock.elapsedRealtime()+(long)Math.ceil(walkSeconds*1000)+(plannedIndex>0?transferBufferMillis():0);requestWait();}}
    d.dismiss();render();message(NavigationLearning.enabled(activity)?"Manuel hız kaydedildi; yeterli örnek varsa öğrenilen hız kullanılır.":"Yürüyüş hızı kaydedildi.");
   }}).setNegativeButton("Kapat",null).show();
 }
 private void silentNavigation(){
  final boolean enabled=experience().getBoolean("silent-navigation",false);
  experience().edit().putBoolean("silent-navigation",!enabled).putBoolean("voice",enabled?experience().getBoolean("voice-before-silent",false):false).putBoolean("voice-before-silent",enabled?false:experience().getBoolean("voice",false)).commit();
  if(!enabled)stopVoice();
  message(!enabled?"Sessiz navigasyon: titreşim ve bildirimler açık, sesli yönlendirme kapalı.":"Normal yönlendirmeye dönüldü; ses ayarını Deneyim bölümünden seçebilirsin.");
 }
 private void experienceMenu(){final boolean auto=autoReroute(),sound=experience().getBoolean("voice",false),notice=experience().getBoolean("notice",false);new TransitDialogs.Builder(activity).setTitle("Yolculuk deneyimi").setItems(new String[]{"Otomatik hızlı rota: "+(auto?"Açık":"Kapalı"),"Sesli yönlendirme: "+(sound?"Açık":"Kapalı"),"Kilit ekranı özeti: "+(notice?"Açık":"Kapalı"),"Yolculuk ve varış saatini paylaş","Ev / İş / Okul","Aylık yolculuk özeti","Erişilebilirlik ve konfor","Araç doluluk, model ve ücret kaynakları","Aylık toplam kaydı: "+(experience().getBoolean("stats",false)?"Açık":"Kapalı"),"Ulaşım ücreti ayarları","Yakındaki alternatif duraklar","Metro / tren çıkışları (OSM)","Yerel durak bildirimi","Wear OS yolculuk özeti: "+(experience().getBoolean("wear-mirror",false)?"Açık":"Kapalı")},new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){if(w==0){experience().edit().putBoolean("auto",!auto).commit();message(!auto?"Otomatik rota açık":"Otomatik rota kapalı");}else if(w==1){experience().edit().putBoolean("voice",!sound).commit();if(sound)stopVoice();else speak("Sesli yönlendirme açık");}else if(w==2){experience().edit().putBoolean("notice",!notice).commit();if(notice)clearLiveNotice();else updateLiveNotice();}else if(w==3)shareJourney();else if(w==4)routines();else if(w==5)monthly();else if(w==8){boolean enabled=!experience().getBoolean("stats",false);experience().edit().putBoolean("stats",enabled).commit();message(enabled?"Aylık özet kaydı açık":"Aylık özet kaydı kapalı");}else if(w==9)fareSettings();else if(w==10)nearbyAlternatives();else if(w==11)chooseStationExits();else if(w==12)localStopReport();else if(w==13){boolean enabled=!experience().getBoolean("wear-mirror",false);experience().edit().putBoolean("wear-mirror",enabled).commit();clearLiveNotice();liveNoticeAt=0;updateLiveNotice();message(enabled?"Wear OS özeti açık. Eşleştirilmiş saatte Transit TR bildirimlerine izin ver.":"Wear OS özeti kapalı.");}else if(w==7)new TransitDialogs.Builder(activity).setTitle("Araç ve ücret bilgileri").setMessage("Araç detayında yalnız doğrulanabilir belediye bilgisi veya kaynaklı plaka/filo kataloğu eşleşmesi varsa marka, model ve yıl görünür. Doluluk, oturma ihtimali, klima, gerçek bilet fiyatı ve asansör durumu verisi yoksa bilinmiyor gösterilir; üretilmez.").setPositiveButton("Kapat",null).show();else new TransitDialogs.Builder(activity).setTitle("Erişilebilirlik ve konfor").setMessage("Asansör ve engelsiz geçişlerin güncel durumu bu rota ağında doğrulanmıyor. Kısa yürüyüş veya az aktarma tercih edebilirsin; bu seçenekler engelsiz güzergâh garantisi değildir.").setPositiveButton("Rota tercihi",new DialogInterface.OnClickListener(){public void onClick(DialogInterface x,int y){choosePreference();}}).setNegativeButton("Kapat",null).show();}}).show();}
 private void nearbyAlternatives(){
  if(active||waitingForBoard()){message("Alternatif durağı planlamak için önce yolculuğu bitir.");return;}
  final JourneyData.Station origin=originPlace;
  if(!valid(origin)){message("Önce rota başlangıcını veya GPS konumunu seç.");return;}
  final int token=++request;heading.setText("Yakındaki duraklar taranıyor…");
  worker.execute(new Runnable(){public void run(){
   JourneyPlanner.Network net=new JourneyPlanner.Network();try{if(NetworkCatalog.city(city))CityCatalogOTA.network(activity,city,net);else new StreamCatalog(activity).journeyNetwork(city,net);}catch(Exception ignored){}
   final ArrayList<JourneyData.Station> nearby=NearbyStopAdvisor.find(net.stops.values(),origin,800,8);
   main.post(new Runnable(){public void run(){if(closed||token!=request)return;render();if(nearby.isEmpty()){message("800 metre içinde koordinatı doğrulanabilir alternatif durak bulunamadı.");return;}
    String[] options=new String[nearby.size()];
    for(int i=0;i<nearby.size();i++){JourneyData.Station st=nearby.get(i);options[i]=st.name+" · "+Math.round(JourneyPlanner.distance(origin,st))+" m"+(st.code.length()>0?" · "+st.code:"");}
    new TransitDialogs.Builder(activity).setTitle("Yakındaki duraklar · kuş uçuşu uzaklık").setItems(options,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){setPlace(nearby.get(w),false);if(targetPlace!=null)planRoute();else message("Durak seçildi. Hedef belirle.");}}).setNegativeButton("Kapat",null).show();
   }});
  }});
 }
 private void chooseStationExits(){
  if(rails.isEmpty()){message("Bu şehirde istasyon kataloğu yok.");return;}
  final String[] labels=new String[rails.size()];for(int i=0;i<rails.size();i++)labels[i]=rails.get(i).id+" · "+rails.get(i).name;
  new TransitDialogs.Builder(activity).setTitle("İstasyon çıkışı aranacak hat").setItems(labels,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int which){
   final JourneyData.RailLine line=rails.get(which);String[] stopsList=new String[line.stations.size()];for(int i=0;i<stopsList.length;i++)stopsList[i]=line.stations.get(i).name;
   new TransitDialogs.Builder(activity).setTitle(line.id+" · istasyon seç").setItems(stopsList,new DialogInterface.OnClickListener(){public void onClick(DialogInterface dialog,int position){loadStationExits(line.stations.get(position));}}).setNegativeButton("Kapat",null).show();
  }}).setNegativeButton("Kapat",null).show();
 }
 private void loadStationExits(final JourneyData.Station station){
  if(!valid(station)){message("İstasyon koordinatı doğrulanamadı.");return;}
  message("OpenStreetMap istasyon çıkışları sorgulanıyor…");final int token=request;
  worker.execute(new Runnable(){public void run(){ArrayList<StationExitClient.Exit> entries=new ArrayList<StationExitClient.Exit>();try{entries=StationExitClient.fetch(station);}catch(Exception ignored){}
   final ArrayList<StationExitClient.Exit> exits=entries;
   main.post(new Runnable(){public void run(){if(closed||token!=request)return;if(exits.isEmpty()){message("Bu istasyon çevresinde OSM çıkış kaydı alınamadı. Çıkış bulunmadı anlamına gelmez.");return;}
    String[] names=new String[exits.size()];for(int i=0;i<names.length;i++){StationExitClient.Exit e=exits.get(i);names[i]=e.name+" · merkezden ≈ "+Math.round(e.meters)+" m";}
    new TransitDialogs.Builder(activity).setTitle(station.name+" · OSM çıkış kayıtları").setMessage("Topluluk haritasından alınan konumlardır; çıkış numarası, açıklık, asansör ve erişilebilirlik teyit edilmemiştir.").setItems(names,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){StationExitClient.Exit e=exits.get(w);map.center(e.lat,e.lon,17);map.selectedStop(new JourneyData.Station(e.name,e.lat,e.lon));message("OSM çıkışı haritada işaretlendi; güzergâhı ve erişimi yerinde doğrula.");}}).setNegativeButton("Kapat",null).show();
   }});
  }});
 }
 private void localStopReport(){
  JourneyData.Station station=null;
  if(waitingForBoard()&&board>=0&&board<stops.size())station=stops.get(board);
  else if(planned!=null&&!planned.legs.isEmpty()&&!planned.legs.get(0).stops.isEmpty())station=planned.legs.get(0).stops.get(0);
  if(station==null){message("Bildirim için önce güzergâh ve biniş durağını seç.");return;}
  final String key=station.code.length()>0?station.code:station.name;final String name=station.name;
  new TransitDialogs.Builder(activity).setTitle(name+" · cihazdaki bildirim").setMessage("Yalnız bu cihazda 2 saat saklanır. Belediye API'sine veya diğer kullanıcılara otomatik gönderilmez.").setItems(new String[]{"Durak kalabalık","Araç gecikiyor","Durak geçici erişime kapalı","Asansör / erişim sorunu","Kayıtlı bildirimi göster","Bildirimi paylaş (onayla)"},new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){
   if(w<4){LocalStopReports.save(activity,city,key,w,System.currentTimeMillis());message("Yerel bildirim kaydedildi. Başka kullanıcılara gönderilmedi.");}
   else if(w==4)message(LocalStopReports.summary(activity,city,key,System.currentTimeMillis()));
   else {String entry=LocalStopReports.summary(activity,city,key,System.currentTimeMillis());if(entry.indexOf("kayıt yok")>=0){message(entry);return;}Intent send=new Intent(Intent.ACTION_SEND);send.setType("text/plain");send.putExtra(Intent.EXTRA_TEXT,"Transit TR · "+CityRegistry.get(city).name+" · "+name+"\n"+entry+"\nKullanıcı bildirimi, doğrulanmamıştır.");activity.startActivity(Intent.createChooser(send,"Bildirimi paylaş")); }
  }}).setNegativeButton("Kapat",null).show();
 }
 private void shareJourney(){if(planned==null){message("Önce rota seç.");return;}long eta=plannedIndex<0?System.currentTimeMillis()+(long)(planned.seconds*1000):finalWalk?System.currentTimeMillis()+(long)(Math.max(0,walkSeconds)*1000):JourneyPlanner.destinationArrival(planned,plannedIndex,currentExitWall(),-1);String msg="Transit TR · "+CityRegistry.get(city).name+"\nTahmini varış: "+(eta>0?clock(eta):"bilinmiyor")+"\n"+planned.remainingTransfers(plannedIndex)+" aktarma kaldı. Konum paylaşılmadı.";Intent send=new Intent(Intent.ACTION_SEND);send.setType("text/plain");send.putExtra(Intent.EXTRA_TEXT,msg);activity.startActivity(Intent.createChooser(send,"Yolculuğu paylaş"));}
 private void routines(){final String[] names={"Ev","İş","Okul"};new TransitDialogs.Builder(activity).setTitle("Günlük rutin").setItems(names,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){final String key="routine:"+names[w];new TransitDialogs.Builder(activity).setTitle(names[w]).setItems(new String[]{"Seçili hedefi kaydet","Hedef olarak kullan","Kaydı sil"},new DialogInterface.OnClickListener(){public void onClick(DialogInterface x,int y){if(y==0){if(!valid(targetPlace)){message("Önce hedef seç.");return;}experience().edit().putString(key+":name",targetPlace.name.substring(0,Math.min(120,targetPlace.name.length()))).putLong(key+":lat",Double.doubleToLongBits(targetPlace.lat)).putLong(key+":lon",Double.doubleToLongBits(targetPlace.lon)).commit();message("Cihaza kaydedildi.");}else if(y==1){if(active||finalWalk||waitingForBoard()){message("Önce mevcut yolculuğu bitir.");return;}JourneyData.Station p=new JourneyData.Station(experience().getString(key+":name",""),Double.longBitsToDouble(experience().getLong(key+":lat",0)),Double.longBitsToDouble(experience().getLong(key+":lon",0)));if(valid(p))setPlace(p,true);else message("Kayıt bulunamadı.");}else experience().edit().remove(key+":name").remove(key+":lat").remove(key+":lon").commit();}}).show();}}).show();}
 private String monthKey(){Calendar c=Calendar.getInstance(TimeZone.getTimeZone("GMT+03:00"));return c.get(Calendar.YEAR)+"-"+c.get(Calendar.MONTH);}
 private long tripStarted;private double tripMeters;private int tripTransfers;private JourneyPlanner.Plan tripPlan;
 private void beginStats(JourneyPlanner.Plan p,int index){if(index==0&&tripStarted==0){tripStarted=SystemClock.elapsedRealtime();tripMeters=0;tripTransfers=0;tripPlan=p;}}
 private String todayKey(){Calendar c=Calendar.getInstance(TimeZone.getTimeZone("GMT+03:00"));return c.get(Calendar.YEAR)+"-"+c.get(Calendar.MONTH)+"-"+c.get(Calendar.DATE);}
 private void fareSettings(){FareSettings.show(activity,city);
 }
 private void recordStats(){
  if(tripStarted==0||tripPlan==null)return;
  if(!experience().getBoolean("stats",false)){tripStarted=0;tripPlan=null;return;}
  long elapsed=Math.max(0,SystemClock.elapsedRealtime()-tripStarted)/1000;
  String month=monthKey();android.content.SharedPreferences prefs=experience();boolean same=month.equals(prefs.getString("month",""));
  long trips=same?prefs.getLong("trips",0):0,meters=same?prefs.getLong("meters",0):0,seconds=same?prefs.getLong("seconds",0):0,transfers=same?prefs.getLong("transfers",0):0;
  android.content.SharedPreferences.Editor edit=prefs.edit().putString("month",month).putLong("trips",trips+1).putLong("meters",meters+Math.round(tripMeters)).putLong("seconds",seconds+elapsed).putLong("transfers",transfers+tripTransfers);
  long estimatedFare=FareSettings.total(activity,city,tripPlan);
  if(estimatedFare>=0){
   edit.putLong("month-fare-cents",(same?prefs.getLong("month-fare-cents",0):0)+estimatedFare).putLong("month-fare-boards",(same?prefs.getLong("month-fare-boards",0):0)+tripPlan.legs.size());
   String day=todayKey();boolean sameDay=day.equals(prefs.getString("fare-day",""));edit.putString("fare-day",day).putLong("day-fare-cents",(sameDay?prefs.getLong("day-fare-cents",0):0)+estimatedFare);
  }else if(!same){edit.remove("month-fare-cents").remove("month-fare-boards");}
  String week=weekKey();boolean sameWeek=week.equals(prefs.getString("week",""));
  edit.putString("week",week)
    .putLong("week-trips",(sameWeek?prefs.getLong("week-trips",0):0)+1)
    .putLong("week-meters",(sameWeek?prefs.getLong("week-meters",0):0)+Math.round(tripMeters))
    .putLong("week-walk",(sameWeek?prefs.getLong("week-walk",0):0)+Math.round(Math.max(0,tripPlan.walkMeters)))
    .putLong("week-seconds",(sameWeek?prefs.getLong("week-seconds",0):0)+elapsed);
  if(tripPlan.seconds>0&&!Double.isNaN(tripPlan.seconds)&&!Double.isInfinite(tripPlan.seconds)){
   long n=sameWeek?prefs.getLong("week-reliability-n",0):0,ok=sameWeek?prefs.getLong("week-reliability-ok",0):0;
   edit.putLong("week-reliability-n",n+1).putLong("week-reliability-ok",ok+(elapsed<=tripPlan.seconds+Math.max(300,tripPlan.seconds*.15)?1:0));
  }else if(!sameWeek){edit.remove("week-reliability-n").remove("week-reliability-ok");}
  edit.commit();tripStarted=0;tripPlan=null;
 }
 private void monthly(){
  android.content.SharedPreferences p=experience();boolean same=monthKey().equals(p.getString("month",""));
  long trips=same?p.getLong("trips",0):0,meters=same?p.getLong("meters",0):0,seconds=same?p.getLong("seconds",0):0,transfers=same?p.getLong("transfers",0):0;
  long cents=same?p.getLong("month-fare-cents",0):0,boards=same?p.getLong("month-fare-boards",0):0;
  String day=todayKey();long today=day.equals(p.getString("fare-day",""))?p.getLong("day-fare-cents",0):0;
  String summary=trips+" tamamlanan yolculuk\n"+km(meters)+" · yaklaşık araç mesafesi\n"+duration(seconds)+" toplam süre\n"+transfers+" aktarma\n"+(boards>0?"Kişisel ücret varsayımı: bugün "+FareEstimate.format(today)+", bu ay "+FareEstimate.format(cents)+" ("+boards+" kayıtlı biniş). Normal tarife ve tahmini aktarma koşulları kullanıldı.\n":"Ücret toplamı yok; Deneyim menüsünden tutar girip aylık kaydı açabilirsin.\n")+"Örnek karbon senaryosu: "+String.format(Locale.US,"%.1f",meters/1000.0*0.09)+" kg fark (otomobil 0,17, toplu taşıma 0,08 kg CO₂/km varsayımı). Gerçek emisyon ölçümü değildir.";
  new TransitDialogs.Builder(activity).setTitle("Bu ay · cihazda özet").setMessage(summary).setNeutralButton("Sıfırla",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){experience().edit().remove("month").remove("trips").remove("meters").remove("seconds").remove("transfers").remove("month-fare-cents").remove("month-fare-boards").remove("fare-day").remove("day-fare-cents").remove("week").remove("week-trips").remove("week-meters").remove("week-walk").remove("week-seconds").commit();}}).setPositiveButton("Kapat",null).show();
 }
 private void clearLiveNotice(){try{((NotificationManager)activity.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(17305);}catch(Exception ignored){}lastNotice="";}
 private void updateLiveNotice(){if(closed||(!experience().getBoolean("notice",false)&&!experience().getBoolean("wear-mirror",false))||(!active&&!waitingForBoard()&&!finalWalk)){clearLiveNotice();return;}if(paused)return;long now=SystemClock.elapsedRealtime();if(liveNoticeAt>0&&now-liveNoticeAt<30000)return;String title=finalWalk?"Hedefe yürü":active?lineName+" · "+Math.abs(destination-current)+" durak kaldı":"Biniş · "+lineName;String body=finalWalk?duration(Math.max(0,walkSeconds)):active?"İniş tahmini: "+(currentExitWall()>0?clock(currentExitWall()):"bilinmiyor"):waitLabel();if(experience().getBoolean("wear-mirror",false)){
   String status=finalWalk?"YÜRÜYÜŞ":active?"ARAÇTA":"BİNİŞ";
   String next=active&&current>=0&&current!=destination&&current+step>=0&&current+step<stops.size()?stops.get(current+step).name:"—";
   String exit=finalWalk&&walkTarget!=null?walkTarget.name:destination>=0&&destination<stops.size()?stops.get(destination).name:"—";
   String eta=finalWalk?duration(Math.max(0,walkSeconds)):active?(currentExitWall()>0?clock(currentExitWall()):"Tahmini"):waitLabel();
   title="Transit TR · "+(finalWalk?"Hedefe yürü":lineName);
   body="Durum: "+status+"\nHat: "+(finalWalk?"Yürüme":lineName)+"\nKalan durak: "+(active?Math.abs(destination-current):0)+"\nSonraki: "+next+"\nİniş: "+exit+"\nAktarma: "+(planned!=null&&plannedIndex>=0?planned.remainingTransfers(plannedIndex):0)+"\nETA: "+eta;
  }
  String key=title+"|"+body;liveNoticeAt=now;lastNotice=key;body+=" · Son bilgi "+clock(System.currentTimeMillis());try{Intent open=new Intent(activity,TransitActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);if(Build.VERSION.SDK_INT>=23){Class.forName("org.transittr.ModernApproach").getMethod("postJourneyCountdown",Context.class,String.class,String.class,Intent.class,Long.TYPE).invoke(null,activity,title,body,open,Long.valueOf(finalWalk&&walkSeconds>=0?System.currentTimeMillis()+(long)(walkSeconds*1000):active?currentExitWall():freshWait()?System.currentTimeMillis()+Math.max(0,waitAt+liveWait*1000-SystemClock.elapsedRealtime()):localDeparture));}else{Notification n=new Notification(android.R.drawable.ic_dialog_info,"Transit TR",System.currentTimeMillis());n.setLatestEventInfo(activity,title,body,PendingIntent.getActivity(activity,17305,open,PendingIntent.FLAG_UPDATE_CURRENT));n.flags|=Notification.FLAG_ONGOING_EVENT;((NotificationManager)activity.getSystemService(Context.NOTIFICATION_SERVICE)).notify(17305,n);}}catch(Exception ignored){}}

 private boolean autoReroute(){return activity.getSharedPreferences("journey-experience",0).getBoolean("auto",true);}
 private void checkDelayAlternative(){
  if(uiHidden||!autoReroute()||planned==null||rail||!waitingForBoard()||!freshWait()||delayPending||trafficPending||closed||paused||boardingDialog)return;
  final long now=SystemClock.elapsedRealtime(),wall=System.currentTimeMillis();final long wait=JourneyPlanner.waitAfterReady(waitAt+liveWait*1000,readyElapsed());
  if(wait<Math.max(180,planned.legs.get(plannedIndex).waitSeconds+90)||lastAutoSwitch>0&&now-lastAutoSwitch<180000||delayCheckedAt>0&&now-delayCheckedAt<120000)return;
  final JourneyPlanner.Plan old=planned;final int index=plannedIndex,token=waitToken;final String oldCode=route.code;final JourneyData.Station boarding=stops.get(board),from=walkGps!=null?walkGps:arrivedAt>0?boarding:walkFrom;
  if(!valid(from))return;
  final double firstWait=wait;final long oldExit=currentExitWall();final double baseline=(JourneyPlanner.destinationArrival(old,index,oldExit,-1)-wall)/1000.0;if(baseline<=0)return;
  final int preference=routePreference;delayCheckedAt=now;delayPending=true;
  worker.execute(new Runnable(){public void run(){
   JourneyPlanner.Plan best=null;double bestTime=baseline;long verifiedAt=0,bestDeparture=-1;JourneyData.Station bestBoard=null;
   try{
    JourneyPlanner.Network net=new JourneyPlanner.Network();if(NetworkCatalog.city(city))CityCatalogOTA.network(activity,city,net);else new StreamCatalog(activity).journeyNetwork(city,net);net.rails(rails);
    final JourneyPlanner.Costs base=new BusMotion.Costs(BusMotion.RECENT.samples(city,System.currentTimeMillis()),JourneyPlanner.DEFAULT_COSTS);
    JourneyPlanner.Costs costs=new JourneyPlanner.Costs(){public double wait(JourneyPlanner.Line l,JourneyData.Station stop,double arrival){double value=base.wait(l,stop,arrival);return l.code.equals(oldCode)&&arrival<600?Math.max(value,firstWait+180):value;}public double ride(JourneyPlanner.Line l,JourneyData.Station a,JourneyData.Station b){return base.ride(l,a,b);}};
    int checked=0;for(JourneyPlanner.Plan p:JourneyPlanner.find(net,from,old.destination,costs,preference==2?500:1000,preference==2?150:300)){
     if(p.legs.isEmpty()||signature(p,0).equals(signature(old,index))||preference==1&&p.transfers>old.remainingTransfers(index))continue;
     if(++checked>3)break;
     JourneyPlanner.Leg leg=p.legs.get(0);JourneyData.Station station=leg.stops.get(0);String[] parts=leg.code.split("_");String line=parts[0],direction=city==1&&parts.length>1&&(parts[1].equals("G")||parts[1].equals("D"))?parts[1]:"";
     long observed=System.currentTimeMillis(),ready=personalBoardingReady(observed,meters(from,station)*1.3,true),departure=-1;String busId="";
     if(leg.rail)continue; // planned rail data alone cannot justify an automatic switch
     if(!WidgetFavorites.valid(city,station.code,line,direction))continue;JourneyData.Snapshot snap=exitSnapshot(station.code,line,direction);observed=System.currentTimeMillis();ready=personalBoardingReady(observed,meters(from,station)*1.3,true);
     for(JourneyData.Vehicle v:snap.rows){if(!JourneyWarnings.freshArrival(snap,v,station.code,line,leg.code,direction,observed))continue;long at=observed+v.etaSeconds*1000L;if(at>=ready&&(departure<0||at<departure)){departure=at;busId=JourneyWarnings.stableVehicleId(v);}}
     if(departure<0||!liveBoardings(p,SystemClock.elapsedRealtime()+30000))continue;
     double actualWait=(departure-ready)/1000.0;long exit=departure+(long)Math.ceil(leg.rideSeconds*1000);JourneyData.Station end=leg.stops.get(leg.stops.size()-1);if(busId.length()>0&&WidgetFavorites.valid(city,end.code,line,direction))try{JourneyData.Snapshot exits=exitSnapshot(end.code,line,direction);long t=JourneyWarnings.sameBusArrival(exits,busId,end.code,line,leg.code,direction,System.currentTimeMillis(),departure);if(t>=departure)exit=t;}catch(Exception ignored){}long target=JourneyPlanner.destinationArrival(p,0,exit,-1);if(target<0)continue;double estimate=(target-wall)/1000.0;
     if(preference==0&&JourneyPlanner.worthwhileSwitch(baseline,estimate,true,180000)&&estimate<bestTime){best=p;bestTime=estimate;verifiedAt=SystemClock.elapsedRealtime();bestDeparture=departure;bestBoard=station;best.seconds+=actualWait-leg.waitSeconds;best.waitSeconds+=actualWait-leg.waitSeconds;leg.waitSeconds=actualWait;}
    }
   }catch(Exception ignored){}
   final JourneyPlanner.Plan replacement=best;final double saving=baseline-bestTime;final long verified=verifiedAt,departureAt=bestDeparture;final JourneyData.Station boardAt=bestBoard;
   main.post(new Runnable(){public void run(){delayPending=false;long at=SystemClock.elapsedRealtime();if(uiHidden||closed||paused||boardingDialog||!autoReroute()||!waitingForBoard()||planned!=old||plannedIndex!=index||waitToken!=token||replacement==null||at-verified>60000||!freshWait())return;
    JourneyData.Station latest=walkGps!=null?walkGps:arrivedAt>0?stops.get(board):walkFrom;if(!valid(latest)||!valid(boardAt)||personalBoardingReady(System.currentTimeMillis(),meters(latest,boardAt)*1.3,true)>departureAt)return;double current=(JourneyPlanner.destinationArrival(old,index,currentExitWall(),-1)-System.currentTimeMillis())/1000.0;
    if(!JourneyPlanner.worthwhileSwitch(current,baseline-saving,true,lastAutoSwitch==0?Long.MAX_VALUE:at-lastAutoSwitch))return;
    lastAutoSwitch=at;releaseLocation();selectPlanLeg(replacement,0);message("Yolculuk Otopilotu\nDaha hızlı hatta geçildi · "+replacement.legs.get(0).code+" · yaklaşık "+Math.round(saving/60)+" dk kazanç");speak("Daha hızlı hatta geçildi. "+replacement.legs.get(0).code);
   }});
  }});
 }
 private void missedAlternative(){if(uiHidden||!waitingForBoard()||closed||paused||planned==null)return;final JourneyPlanner.Plan old=planned;final int index=plannedIndex;final JourneyData.Station from=stops.get(board);final String code=route.code;worker.execute(new Runnable(){public void run(){JourneyPlanner.Plan candidate=null;try{JourneyPlanner.Network net=new JourneyPlanner.Network();try{if(NetworkCatalog.city(city))CityCatalogOTA.network(activity,city,net);else new StreamCatalog(activity).journeyNetwork(city,net);}catch(Exception ignored){}net.rails(rails);JourneyPlanner.Costs costs=JourneyPlanner.missedBoarding(new BusMotion.Costs(BusMotion.RECENT.samples(city,System.currentTimeMillis()),JourneyPlanner.DEFAULT_COSTS),code,from);for(JourneyPlanner.Plan p:JourneyPlanner.find(net,from,old.destination,costs))if(!signature(p,0).equals(signature(old,index))&&liveBoardings(p,SystemClock.elapsedRealtime()+45000)){candidate=p;break;}}catch(Exception ignored){}final JourneyPlanner.Plan alternative=candidate;main.post(new Runnable(){public void run(){if(uiHidden||closed||paused||!waitingForBoard()||planned!=old||plannedIndex!=index)return;new TransitDialogs.Builder(activity).setTitle("Yolculuk Otopilotu").setMessage(alternative==null?"Canlı tahmin ileri kaydı. Farklı rota bulunamadı; sonraki aracı kontrol et.":"Canlı tahmin ileri kaydı. Yeni tahmini rota: "+duration(alternative.seconds)+" · "+km(alternative.totalMeters())+". Otobüsü gerçekten kaçırdığını kontrol et.").setPositiveButton(alternative==null?"Tamam":"Alternatife geç",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){if(alternative!=null&&waitingForBoard()&&planned==old&&plannedIndex==index){releaseLocation();showPlan(alternative);}}}).setNegativeButton("Mevcut rota",null).show();}});}});}
 private void checkTrafficAlternative(){if(uiHidden||planned==null||!waitingForBoard()||arrivedAt==0||closed||paused||trafficPending||delayPending||boardingDialog)return;long now=SystemClock.elapsedRealtime();if(trafficCheckedAt>0&&now-trafficCheckedAt<120000)return;trafficCheckedAt=now;trafficPending=true;final JourneyPlanner.Plan currentPlan=planned;final int index=plannedIndex;final JourneyData.Station from=stops.get(board);worker.execute(new Runnable(){public void run(){TrafficFeed loaded=null;JourneyPlanner.Plan option=null;double saved=0;try{if(TrafficFeed.endpoint(activity).length()>0)try{loaded=TrafficFeed.load(activity,city);}catch(Exception ignored){}BusMotion.Costs costs=new BusMotion.Costs(BusMotion.RECENT.samples(city,System.currentTimeMillis()),loaded==null?JourneyPlanner.DEFAULT_COSTS:loaded);if(loaded!=null&&loaded.hasRoutingFactors()||costs.hasSamples()){JourneyPlanner.Network net=new JourneyPlanner.Network();try{if(NetworkCatalog.city(city))CityCatalogOTA.network(activity,city,net);else new StreamCatalog(activity).journeyNetwork(city,net);}catch(Exception ignored){}net.rails(rails);ArrayList<JourneyPlanner.Plan> choices=JourneyPlanner.find(net,from,currentPlan.destination,costs);if(!choices.isEmpty()){JourneyPlanner.Plan first=choices.get(0);double before=remainingCost(currentPlan,index,costs);double improvement=before-first.seconds;if(improvement>=120&&improvement>=before*.15&&!signature(first,0).equals(signature(currentPlan,index))&&liveBoardings(first,SystemClock.elapsedRealtime()+45000)){option=first;saved=improvement;}}}}catch(Exception ignored){}final TrafficFeed feed=loaded;final JourneyPlanner.Plan alternative=option;final double saving=saved;main.post(new Runnable(){public void run(){trafficPending=false;if(closed||paused||!waitingForBoard()||planned!=currentPlan||plannedIndex!=index)return;map.traffic(feed);if(alternative==null||(feed!=null&&!feed.fresh()))return;String sig=signature(alternative,0);if(sig.equals(suggestedRoute))return;suggestedRoute=sig;new TransitDialogs.Builder(activity).setTitle("Trafiğe göre alternatif").setMessage("Yeni tahmini rota "+duration(alternative.seconds)+" · "+km(alternative.totalMeters())+" · yaklaşık "+duration(saving)+" daha kısa. Mevcut araç hareketi ve varsa harici trafik verisiyle tahmin edildi.").setPositiveButton("Rotayı değiştir",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){if(waitingForBoard()&&planned==currentPlan&&plannedIndex==index){releaseLocation();showPlan(alternative);}}}).setNegativeButton("Mevcut rota",null).show();}});}});}
 private final Runnable waitingTick=new Runnable(){public void run(){if(closed||paused)return;if(waitingForBoard()){if(walkConsent&&walking!=null&&!walking.routed&&!walkPending&&SystemClock.elapsedRealtime()-lastFootAttempt>=60000)requestWalking();render();requestWait();checkDelayAlternative();checkTrafficAlternative();checkScheduleRisk();}else if(finalWalk){if(walkConsent&&walking!=null&&!walking.routed&&!walkPending&&SystemClock.elapsedRealtime()-lastFootAttempt>=60000)requestWalking();render();}main.postDelayed(this,15000);}};
 private void clearWalking(){learnWalkAt=0;learnTransferAt=0;walkGeneration++;walking=null;walkFrom=null;walkTarget=null;walkGps=null;walkAlong=0;walkDistance=walkSeconds=-1;walkPending=false;finalWalk=false;walkHits=0;map.walking(null,null,false);}
 private void startWalking(JourneyData.Station from,JourneyData.Station to,boolean end){clearWalking();walkPlanAdjustment=walkMetersAdjustment=0;if(!valid(from)||!valid(to))return;walkFrom=from;walkTarget=to;finalWalk=end;walking=WalkGuide.direct(from,to);WalkGuide.Progress p=walking.progress(from,0);walkDistance=p.remaining;walkSeconds=p.seconds*TransitIntelligence.DEFAULT_WALK_MPS/selectedWalkSpeed();map.walking(walking.points,null,false);map.selectedStop(to);map.fitContent();map.center(from.lat,from.lon,16);if(walkConsent||experience().getBoolean("automatic-foot-routing",false)){walkConsent=true;requestWalking();}}
 private void offerWalking(){if(walkTarget==null)return;new TransitDialogs.Builder(activity).setTitle("Yaya navigasyonu").setMessage("Onay verirsen yaya güzergâhı için başlangıç ve hedef konumları OpenStreetMap yürüyüş servisine gönderilir. Yakındaki harita kayıtları ayrıca kontrol edilerek varsa kaldırım, yaya yolu ve geçiş bilgileriyle alternatif karşılaştırılır. Eğim için az sayıda rota noktası hava ve yükseklik servisine gönderilebilir. Harita eksik olabilir; güvenli veya engelsiz geçiş garantisi değildir. Arka planda takip yapılmaz.").setPositiveButton("Yaya yolunu getir",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){walkConsent=true;requestWalking();}}).setNeutralButton("Haritayı düzelt",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){try{activity.startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://www.openstreetmap.org/fixthemap")));}catch(Exception ignored){}}}).setNegativeButton("Vazgeç",null).show();}
 private long lastFootAttempt;
 private void requestWalking(){if(walkTarget==null||walkPending||!walkConsent||paused||closed)return;final JourneyData.Station from=walkGps!=null?walkGps:walkFrom,to=walkTarget;if(!valid(from)||!valid(to)||meters(from,to)<20)return;final int token=walkGeneration;lastFootAttempt=SystemClock.elapsedRealtime();walkPending=true;render();worker.execute(new Runnable(){public void run(){WalkGuide result=null;try{result=PedestrianClient.fetch(from,to);}catch(Exception ignored){}final WalkGuide guide=result;main.post(new Runnable(){public void run(){if(token!=walkGeneration)return;walkPending=false;if(closed||paused)return;if(guide!=null){
   if(waitingForBoard()&&planned!=null&&walkGps==null&&walkFrom!=null){
    double base=meters(walkFrom,walkTarget),length=0;
    for(int i=1;i<guide.points.size();i++)length+=meters(guide.points.get(i-1),guide.points.get(i));
    double secondsDelta=guide.seconds-base/1.2,metersDelta=length-base;
    double secondsChange=secondsDelta-walkPlanAdjustment,metersChange=metersDelta-walkMetersAdjustment;
    if(!Double.isNaN(secondsChange)&&!Double.isInfinite(secondsChange)&&Math.abs(secondsChange)<3600){
     planned.seconds=Math.max(0,planned.seconds+secondsChange);planned.walkSeconds=Math.max(0,planned.walkSeconds+secondsChange);
     planned.walkMeters=Math.max(0,planned.walkMeters+metersChange);walkPlanAdjustment=secondsDelta;walkMetersAdjustment=metersDelta;
    }
   }
   walking=guide;learnWalkAt=0;walkAlong=0;WalkGuide.Progress p=walking.progress(walkGps!=null?walkGps:from,0);walkAlong=p.along;walkDistance=p.remaining;walkSeconds=p.seconds*TransitIntelligence.DEFAULT_WALK_MPS/selectedWalkSpeed();map.walking(walking.points,walkGps,true);if(waitingForBoard()){boardingReadyElapsed=SystemClock.elapsedRealtime()+(long)Math.ceil(walkSeconds*1000)+(plannedIndex>0?transferBufferMillis():0);requestWait();}if(guide.comfortMode)message("Konforlu Yürüyüş: haritada daha iyi işaretlenmiş alternatif seçildi.");else if(guide.mappedWalkwayShare<.25)message("Kaldırım ve geçit bilgileri eksik; farklı durak veya rota gerekebilir.");}else message("Yaya güzergâhı alınamadı; kuş uçuşu yönü güvenli geçişi göstermez. Alternatif rota veya durak seç.");render();}});}});}
 private void updateWalking(Location value){if(walkTarget==null)return;walkGps=new JourneyData.Station("Konumum",value.getLatitude(),value.getLongitude());if(walking==null)walking=WalkGuide.direct(walkGps,walkTarget);WalkGuide.Progress p=walking.progress(walkGps,walkAlong);learnWalking(value,p);walkAlong=p.along;walkDistance=p.remaining;walkSeconds=p.seconds*TransitIntelligence.DEFAULT_WALK_MPS/selectedWalkSpeed();map.walking(walking.points,walkGps,walking.routed);if(walkConsent&&walking.routed&&p.off>70&&value.getAccuracy()<=35&&!walkPending&&SystemClock.elapsedRealtime()-lastFootAttempt>=60000)requestWalking();if(finalWalk&&meters(walkGps,walkTarget)+value.getAccuracy()*.4<=25){if(++walkHits>=2)finishWalking();}else walkHits=0;}
 private void renderWalking(){boolean visible=walkTarget!=null&&walking!=null;walkingInfo.setVisibility(visible?View.VISIBLE:View.GONE);walkingButton.setVisibility(visible?View.VISIBLE:View.GONE);if(!visible)return;WalkGuide.Progress p=walking.progress(walkGps!=null?walkGps:walkFrom,walkAlong);String instruction=p.instruction;if(walking.routed&&p.off>70)instruction="Rotadan uzaklaştın · yaya yolunu yeniden getir";else if(walking.routed&&p.turnDistance>0)instruction="Yaklaşık "+Math.round(p.turnDistance)+" m sonra "+instruction;if(walking.routed&&experience().getBoolean("voice",false)&&!instruction.equals(lastInstruction)&&SystemClock.elapsedRealtime()-lastVoiceAt>=15000){lastInstruction=instruction;lastVoiceAt=SystemClock.elapsedRealtime();speak(instruction);}walkingInfo.setText((walking.comfortMode?"Konforlu Yürüyüş · ":"")+instruction+"\n"+Math.round(walkDistance)+" m · "+duration(walkSeconds)+(walking.routed?" · © OpenStreetMap":" · kuş uçuşu tahmini")+(walking.walkingNotice.length()>0?"\n"+walking.walkingNotice:"")+(walking.terrainSummary.length()>0?"\n"+walking.terrainSummary:""));walkingButton.setText(walkPending?"Yaya yolu alınıyor…":walking.routed?"Yaya yolunu yenile":"Yaya yolunu getir");walkingButton.setEnabled(!walkPending);}
 private void finishWalking(){if(!finalWalk)return;recordStats();clearWalking();arrivalSent=true;releaseLocation();alert("Hedefe ulaştın","Yolculuk tamamlandı.");render();}
 private void requestLocation(boolean prompt){if(closed||paused||(!active&&!locatingOrigin&&!waitingForBoard()&&!finalWalk)||registered||locations==null)return;try{locations.requestLocationUpdates(LocationManager.GPS_PROVIDER,active?3000L:locatingOrigin||finalWalk?5000L:10000L,active?0f:3f,this);registered=true;}catch(SecurityException denied){if(prompt&&!uiHidden)try{Activity.class.getMethod("requestPermissions",String[].class,Integer.TYPE).invoke(activity,new Object[]{new String[]{"android.permission.ACCESS_FINE_LOCATION","android.permission.ACCESS_COARSE_LOCATION"},Integer.valueOf(7311)});}catch(Exception e){message("Konum izni yok; durakları elle ilerletebilirsin.");}}catch(Exception e){message("GPS yok; durakları elle ilerletebilirsin.");}}
 private void releaseLocation(){if(registered&&locations!=null)try{locations.removeUpdates(this);}catch(Exception ignored){}registered=false;}
 private void stop(){resetLearningMeasurements();clearWalking();active=false;manualWaiting=false;resetWait();main.removeCallbacks(journeyTick);releaseLocation();if(!closed)render();}
 public void stopFromWear(){if(closed||watch)return;if(active||waitingForBoard()||finalWalk){stop();planned=null;plannedIndex=-1;arrivalSent=true;clearLiveNotice();render();}}
 private void advance(int source){if(!active||current==destination)return;if(source==2)learnRideAt=0;current+=step;hits=0;progressSource=source;segmentStart=SystemClock.elapsedRealtime();checkAlert(source);if(current==destination){finishRideLearning();if(tripStarted>0&&planned!=null){tripMeters+=planned.legs.get(plannedIndex).meters;if(planned.nextLeg(plannedIndex)>=0)tripTransfers++;}active=false;main.removeCallbacks(journeyTick);releaseLocation();if(planned!=null&&planned.nextLeg(plannedIndex)>=0){JourneyPlanner.Plan p=planned;int next=p.nextLeg(plannedIndex);boolean observeTransfer=source!=2&&NavigationLearning.enabled(activity)&&!uiHidden&&!paused;selectPlanLeg(p,next);if(observeTransfer&&learning()&&walkFrom!=null&&walkTarget!=null){learnTransferAt=SystemClock.elapsedRealtime();learnTransferMeters=meters(walkFrom,walkTarget);}message("Aktarma "+next+"/"+p.transfers+": "+stops.get(0).name+" · "+lineName+". Bindiğinde onayla.");return;}if(planned!=null&&valid(planned.destination)){JourneyData.Station from=stops.get(destination);if(meters(from,planned.destination)>20){arrivalSent=false;startWalking(from,planned.destination,true);requestLocation(true);render();return;}}recordStats();}render();}
 private void checkAlert(int source){int left=Math.abs(destination-current);String suffix=source==2?" · Tarife tahmini; istasyon anonsunu kontrol et.":source==1?" · GPS yakınlık tahmini":" · Seçilen / elle doğrulanan durak";String body=stops.get(destination).name+suffix;if(left==2&&!twoSent){twoSent=true;alert("İniş durağına 2 durak kaldı"+(source==2?" (tahmin)":""),body);}if(left==1&&!approachSent){approachSent=true;alert("İniş durağına 1 durak kaldı"+(source==2?" (tahmin)":""),body);}if(left==0&&!arrivalSent){arrivalSent=true;alert(source==2?"Tahmini iniş durağın yakında":"İniş durağın",body);}}
 @SuppressWarnings("deprecation") private void alert(String title,String body){speak(title+". "+body);
  if(!closed&&!paused){try{android.os.Vibrator vibrator=(android.os.Vibrator)activity.getSystemService(Context.VIBRATOR_SERVICE);if(vibrator!=null)vibrator.vibrate(new long[]{0,160,90,220},-1);}catch(Exception ignored){}}if(!uiHidden&&!experience().getBoolean("silent-navigation",false))new TransitDialogs.Builder(activity).setTitle(title).setMessage(body).setPositiveButton("Tamam",null).show();
  Intent intent=new Intent(activity,TransitActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP|Intent.FLAG_ACTIVITY_CLEAR_TOP);
  if(Build.VERSION.SDK_INT>=23)try{Class.forName("org.transittr.ModernApproach").getMethod("postJourney",Context.class,String.class,String.class,Intent.class).invoke(null,activity,title,body,intent);return;}catch(Exception ignored){}
  try{int flags=PendingIntent.FLAG_UPDATE_CURRENT|(Build.VERSION.SDK_INT>=23?0x04000000:0);PendingIntent open=PendingIntent.getActivity(activity,17303,intent,flags);Notification n;
   if(Build.VERSION.SDK_INT<23){n=new Notification(android.R.drawable.ic_dialog_info,title,System.currentTimeMillis());n.setLatestEventInfo(activity,title,body,open);}
   else {Class<?> cls=Class.forName("android.app.Notification$Builder");Object b=cls.getConstructor(Context.class).newInstance(activity);cls.getMethod("setSmallIcon",Integer.TYPE).invoke(b,android.R.drawable.ic_dialog_info);cls.getMethod("setContentTitle",CharSequence.class).invoke(b,title);cls.getMethod("setContentText",CharSequence.class).invoke(b,body);cls.getMethod("setContentIntent",PendingIntent.class).invoke(b,open);n=(Notification)cls.getMethod("build").invoke(b);}
   n.flags|=Notification.FLAG_AUTO_CANCEL;if(!experience().getBoolean("silent-navigation",false))n.defaults|=Notification.DEFAULT_SOUND;((NotificationManager)activity.getSystemService(Context.NOTIFICATION_SERVICE)).notify(17303,n);
  }catch(Exception ignored){}
 }
 private void syncForeground(){boolean need=Build.VERSION.SDK_INT>=23&&experience().getBoolean("background-journey",false)&&(active||waitingForBoard()||finalWalk)&&!closed;if(need&&!foregroundJourney&&!uiHidden)try{foregroundJourney=((Boolean)Class.forName("org.transittr.JourneyForeground").getMethod("enable",Context.class).invoke(null,activity)).booleanValue();}catch(Exception ignored){}else if(!need&&foregroundJourney){foregroundJourney=false;try{Class.forName("org.transittr.JourneyForeground").getMethod("disable",Context.class).invoke(null,activity);}catch(Exception ignored){}}}
 private void render(){syncForeground();updateLiveNotice();updateMetrics();updateRadarPreview();renderExitEta();renderDestinationEta();renderWalking();if(finalWalk){exitEta.setVisibility(View.GONE);destinationEta.setVisibility(View.GONE);phase.setText("HEDEFE YÜRÜ");heading.setText(walkTarget.name);remaining.setText(walkDistance>=0?"≈ "+Math.round(walkDistance)+" m · "+duration(walkSeconds):"Yürüyüş");detail.setText("Son duraktan hedefe yürü. Yaya yolu ve geçiş kurallarını kontrol et.");summaryWalk.setText(walkSeconds>=0?duration(walkSeconds):"—");summaryWait.setText("—");summaryRide.setText("—");manualSelectors.setVisibility(View.GONE);startButton.setText("Yolculuğu bitir");startButton.setEnabled(true);nextButton.setText("Hedefteyim");nextButton.setEnabled(true);return;}manualSelectors.setVisibility(route!=null&&planned==null?View.VISIBLE:View.GONE);heading.setText(lineName.length()==0?"Nereye gidiyorsun?":lineName);boardButton.setText(board<0?"Biniş durağı":stops.get(board).name);destButton.setText(destination<0?"İniş durağı":stops.get(destination).name);boardButton.setEnabled(!active);destButton.setEnabled(!active);startButton.setText(active?"Yolculuğu bitir":waitingForBoard()?"Bindim · başlat":"Yolculuğu başlat");startButton.setEnabled(board>=0&&destination>=0);nextButton.setEnabled(active||waitingForBoard()&&arrivedAt==0);nextButton.setText(AppLanguage.text(activity,active?"Durağı geçtim":rail?"İstasyondayım":"Duraktayım"));
  if(board<0||destination<0){if(planned!=null&&plannedIndex<0){remaining.setText(km(planned.totalMeters())+" · ≈ "+duration(planned.seconds));detail.setText("Yürüyüş "+duration(planned.walkSeconds)+" · Bekleme "+duration(planned.waitSeconds)+" · Araç "+duration(planned.rideSeconds));startButton.setText("Rotayı başlat");startButton.setEnabled(true);return;}remaining.setText("— durak · — dk");detail.setText("Başlangıç ve hedef seç veya manuel hat aç.");return;}
  int from=active||arrivalSent?current:board;int left=Math.abs(destination-from);long minutes=estimateMinutes(from);remaining.setText(left+" durak · "+(minutes<0?"—":minutes==0?"0 dk":"≈ "+minutes+" dk"));
  String status=active?(fix!=null&&System.currentTimeMillis()-lastFix<15000?"GPS yakınlık takibi":clockProgress&&timetable?"Tarife tahmini · GPS yok":"GPS bekleniyor · gerekirse elle ilerlet"):arrivalSent?(progressSource==2?"Tahmini varış · durağı kontrol et":"Yolculuk tamamlandı"):"Bindiğinde yolculuğu başlat.";
  double length=0;int direction=destination>board?1:-1;for(int i=board;i!=destination;i+=direction){JourneyData.Station a=stops.get(i),b=stops.get(i+direction);if(valid(a)&&valid(b))length+=meters(a,b);}String overview="≈ "+km(length)+(planned!=null?" · Toplam "+km(planned.totalMeters())+" · Hat "+(plannedIndex+1)+"/"+planned.legs.size()+" · Kalan aktarma "+planned.remainingTransfers(plannedIndex):"");String waiting=waitingForBoard()?"\nBiniş: "+stops.get(board).name+(arrivedAt>0?" · Geçen bekleme "+duration((SystemClock.elapsedRealtime()-arrivedAt)/1000.0):distanceToBoard>=0?" · Yürüme ≈ "+Math.round(distanceToBoard)+" m / "+duration(distanceToBoard/1.2):(rail?" · İstasyonda olduğunu onayla":" · Durakta olduğunu onayla"))+"\n"+(arrivedAt>0?"Tahmini bekleme ":"Biniş noktasına vardıktan sonra bekleme ")+waitLabel():active&&hasNextMetro()?"\nAktarma sonrası "+metroPreviewLabel():"";detail.setText(overview+waiting+"\nİniş: "+stops.get(destination).name+(left>0?"\nSonraki: "+stops.get(from+(destination>from?1:-1)).name:"")+"\n"+status+"\n"+(timetable?"Süre: sefer modeli tahmini":"Süre: mesafe ve varsayılan hız tahmini")+" · canlı ETA değil.");
 }
 public void onLocationChanged(Location value){if(locatingOrigin&&!paused&&!closed&&value!=null&&value.hasAccuracy()&&value.getAccuracy()<=100&&Math.abs(System.currentTimeMillis()-value.getTime())<=30000){locatingOrigin=false;main.removeCallbacks(gpsTimeout);releaseLocation();boolean auto=autoPlanFromGps;autoPlanFromGps=false;setPlace(new JourneyData.Station("Konumum",value.getLatitude(),value.getLongitude()),false);if(auto&&targetPlace!=null)planRoute();return;}if(finalWalk&&!paused&&!closed&&value!=null&&value.hasAccuracy()&&value.getAccuracy()<=45&&Math.abs(System.currentTimeMillis()-value.getTime())<=30000){updateWalking(value);render();return;}if(waitingForBoard()&&!paused&&!closed&&value!=null&&value.hasAccuracy()&&value.getAccuracy()<=45&&Math.abs(System.currentTimeMillis()-value.getTime())<=30000){JourneyData.Station b=stops.get(board);if(valid(b)){float[] d=new float[1];Location.distanceBetween(value.getLatitude(),value.getLongitude(),b.lat,b.lon,d);distanceToBoard=d[0];if(arrivedAt==0){if(walkTarget==null)startWalking(new JourneyData.Station("Konumum",value.getLatitude(),value.getLongitude()),b,false);updateWalking(value);long walk=(long)Math.ceil(Math.max(0,walkSeconds>=0?walkSeconds:d[0]/1.2)*1000);boardingReadyElapsed=SystemClock.elapsedRealtime()+walk+(plannedIndex>0?transferBufferMillis():0);}if(d[0]+value.getAccuracy()*0.4<=55){if(++boardingHits>=2&&!rail)markAtBoard();}else boardingHits=0;render();}return;}if(!active||paused||closed||value==null||!value.hasAccuracy()||value.getAccuracy()>45||Math.abs(System.currentTimeMillis()-value.getTime())>30000)return;fix=value;lastFix=System.currentTimeMillis();if(value.hasSpeed()){String warning=deviation.observe(stops,current,step,new JourneyData.Station("",value.getLatitude(),value.getLongitude()),value.getAccuracy(),value.getSpeed(),value.getTime());if(warning!=null){learnRideAt=0;alert(warning,"GPS ve durak geometrisi seçilen rota ile uyuşmayabilir. Araç hattını, yönünü ve durakları kontrol et; kesin araç kimliği doğrulanmadı.");}}JourneyData.Station exit=stops.get(destination);if(!distanceAlert&&Math.abs(destination-current)<=2&&valid(exit)){double distance=meters(new JourneyData.Station("",value.getLatitude(),value.getLongitude()),exit);if(distance+value.getAccuracy()<=350){distanceAlert=true;if(!approachSent){approachSent=true;alert("İniş durağı yakında · GPS",exit.name+" · yaklaşık "+Math.round(distance)+" m");}}}JourneyData.Station next=stops.get(current+step);if(valid(next)){float[] result=new float[1];Location.distanceBetween(value.getLatitude(),value.getLongitude(),next.lat,next.lon,result);JourneyData.Station previous=stops.get(current);double threshold=valid(previous)?Math.min(65,meters(previous,next)*0.30):45;if(result[0]+value.getAccuracy()*0.4<threshold){if(++hits>=2)advance(1);}else hits=0;}render();}
 public void onProviderEnabled(String provider){}public void onProviderDisabled(String provider){fix=null;render();}public void onStatusChanged(String provider,int status,Bundle extras){}
 public void pause(boolean value){if(value)resetLearningMeasurements();uiHidden=value;map.pause(value);if(value&&foregroundJourney&&(active||waitingForBoard()||finalWalk))return;if(!value&&!paused&&foregroundJourney){render();return;}paused=value;main.removeCallbacks(journeyTick);main.removeCallbacks(waitingTick);if(!value){main.post(waitingTick);if(waitingForBoard())requestWait();}if(value){if(voice!=null)try{voice.stop();}catch(Exception ignored){}main.removeCallbacks(gpsTimeout);releaseLocation();fix=null;hits=0;}else if(locatingOrigin){requestLocation(false);main.postDelayed(gpsTimeout,30000);}else if(active){segmentStart=SystemClock.elapsedRealtime();requestLocation(false);main.post(journeyTick);}else if(waitingForBoard()||finalWalk)requestLocation(false);}
 public void permissionChanged(){requestLocation(false);}
 public void close(){WearJourneyControl.detach(this);closed=true;syncForeground();stopVoice();clearLiveNotice();clearWalking();releaseLocation();worker.shutdownNow();main.removeCallbacksAndMessages(null);map.close();}
}
