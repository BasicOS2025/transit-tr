package org.transittr;
import android.graphics.Typeface;import android.graphics.drawable.GradientDrawable;import android.graphics.drawable.StateListDrawable;import android.app.*;import android.content.*;import android.os.*;import android.view.*;import android.widget.*;import java.util.*;import java.util.concurrent.*;
/** Independent optional place screen, with no retained place or weather files. */
final class ExploreScreen {
 interface Navigation{void target(JourneyData.Station p);}
 private Typeface font;private final Activity a;private final int city;private final ThemeColors theme;private final Navigation nav;private final Handler main=new Handler();private final ExecutorService worker=Executors.newSingleThreadExecutor(),weatherWorker=Executors.newSingleThreadExecutor();
 private final TextView weather,status;private final EditText query;private final LinearLayout results;private final OsmMapView map;private boolean closed,paused;private int generation;private long weatherRequest;private boolean weatherPending;private Dialog detail;
 private final Runnable tick=new Runnable(){public void run(){if(closed||paused)return;refreshWeather();main.postDelayed(this,900000L);}};
 ExploreScreen(Activity activity,LinearLayout body,int id,Navigation n){a=activity;city=id;nav=n;theme=ThemeColors.of(a);try{font=Typeface.createFromAsset(a.getAssets(),"Geist-Regular.ttf");}catch(Exception ignored){}LinearLayout top=new LinearLayout(a);top.setOrientation(1);top.setPadding(dp(14),dp(4),dp(14),dp(6));body.addView(top,new LinearLayout.LayoutParams(-1,-2));top.addView(text("Keşfet · "+CityRegistry.get(city).name,20,theme.ink));weather=text("Hava durumu alınıyor…",14,theme.ink);top.addView(weather);weather.setOnClickListener(new View.OnClickListener(){public void onClick(View v){refreshWeather();}});weather.setContentDescription("Şehir hava durumunu yenile");
 LinearLayout search=new LinearLayout(a);top.addView(search);query=new EditText(a);query.setSingleLine(true);query.setHint("Yer adı veya kategori");query.setTextColor(theme.ink);query.setHintTextColor(theme.muted);query.setTextSize(14);if(font!=null)query.setTypeface(font);query.setPadding(dp(10),0,dp(8),0);query.setBackgroundDrawable(shape(theme.surface,theme.border,6));LinearLayout.LayoutParams searchParams=new LinearLayout.LayoutParams(0,dp(44),1);searchParams.rightMargin=dp(8);search.addView(query,searchParams);Button find=button("Ara",true);search.addView(find,new LinearLayout.LayoutParams(dp(70),dp(44)));find.setOnClickListener(new View.OnClickListener(){public void onClick(View v){load(query.getText().toString());}});
 Button categories=button("Kategoriler");LinearLayout.LayoutParams categoryParams=new LinearLayout.LayoutParams(-1,dp(44));categoryParams.topMargin=dp(6);top.addView(categories,categoryParams);categories.setOnClickListener(new View.OnClickListener(){public void onClick(View v){final String[] items={"Kafe","Restoran","Park","Müze","Tarihi yer","AVM","Kütüphane","Eczane","Hastane","Market","Spor tesisi"};new TransitDialogs.Builder(a).setTitle("Keşfet").setItems(items,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){query.setText(items[w]);load(items[w]);}}).show();}});
 status=text("Yerleri ara veya kategori seç. Şehir merkezine göre sonuçlar.",12,theme.muted);top.addView(status);
 map=new OsmMapView(a);map.metro(false);CityRegistry.City c=CityRegistry.get(city);map.center(c.lat,c.lon,12);body.addView(map,new LinearLayout.LayoutParams(-1,dp(a.getPackageName().equals("org.transittr.wear")?140:180)));
 ScrollView scroll=new ScrollView(a);results=new LinearLayout(a);results.setOrientation(1);results.setPadding(dp(10),0,dp(10),dp(10));scroll.addView(results);body.addView(scroll,new LinearLayout.LayoutParams(-1,a.getPackageName().equals("org.transittr.wear")?dp(200):0,a.getPackageName().equals("org.transittr.wear")?0:1));main.post(tick);
 }
 private int dp(int v){return (int)(a.getResources().getDisplayMetrics().density*v+.5f);}
 private TextView text(String s,int size,int color){TextView t=new TextView(a);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(font!=null)t.setTypeface(font);t.setPadding(dp(4),dp(4),dp(4),dp(4));return t;}
 private GradientDrawable shape(int fill,int border,int radius){GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(dp(radius));if(border!=0)d.setStroke(dp(1),border);return d;}
 private Button button(String s){return button(s,false);}
 private Button button(String s,boolean primary){Button b=new Button(a);b.setText(AppLanguage.text(a,s));b.setTextSize(13);b.setTextColor(primary?theme.surface:theme.ink);if(font!=null)b.setTypeface(font);b.setPadding(dp(10),dp(6),dp(10),dp(6));b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(dp(44));b.setMinimumHeight(dp(44));StateListDrawable states=new StateListDrawable();states.addState(new int[]{android.R.attr.state_pressed},shape(primary?(theme.dark?0xffd2dbd2:0xff363636):theme.input,0,6));states.addState(new int[]{},shape(primary?theme.ink:theme.surface,primary?0:theme.border,6));b.setBackgroundDrawable(states);return b;}
 private void refreshWeather(){if(closed||paused||weatherPending)return;long now=SystemClock.elapsedRealtime();if(weatherRequest>0&&now-weatherRequest<60000L)return;weatherRequest=now;weatherPending=true;weatherWorker.execute(new Runnable(){public void run(){String data;try{data=CityWeather.get(city);}catch(Exception e){data="Hava durumu alınamadı · yenilemek için dokun";}final String value=data;main.post(new Runnable(){public void run(){weatherPending=false;if(!closed&&!paused)weather.setText(value);}});}});}
 private void load(final String q){if(closed||paused)return;if(q.trim().length()<2){status.setText("En az iki karakter yaz.");return;}final int token=++generation;status.setText("Yerler aranıyor…");results.removeAllViews();map.busStops(new ArrayList<JourneyData.Station>());worker.execute(new Runnable(){public void run(){ArrayList<ExplorePlaces.Place> list;try{list=ExplorePlaces.search(a,city,q);}catch(Exception e){list=null;}final ArrayList<ExplorePlaces.Place> found=list;main.post(new Runnable(){public void run(){if(closed||paused||token!=generation)return;if(found==null||found.isEmpty()){status.setText(found==null?"Yer verisi alınamadı.":"Bu aramada sonuç bulunamadı.");return;}status.setText(found.size()+" sonuç · © OpenStreetMap");ArrayList<JourneyData.Station> pins=new ArrayList<JourneyData.Station>();for(final ExplorePlaces.Place p:found){pins.add(p.station);LinearLayout item=new LinearLayout(a);item.setOrientation(1);item.setPadding(dp(8),dp(6),dp(8),dp(6));item.setBackgroundDrawable(shape(theme.surface,theme.border,6));item.addView(text(p.name,16,theme.ink));if(p.address.length()>0)item.addView(text(p.address,12,theme.muted));Button directions=button("Yol tarifi al",true);item.addView(directions,new LinearLayout.LayoutParams(-1,dp(44)));directions.setOnClickListener(new View.OnClickListener(){public void onClick(View v){if(!closed&&nav!=null)nav.target(p.station);}});LinearLayout.LayoutParams itemParams=new LinearLayout.LayoutParams(-1,-2);itemParams.topMargin=dp(6);results.addView(item,itemParams);item.setOnClickListener(new View.OnClickListener(){public void onClick(View v){show(p);}});}map.busStops(pins);map.center(found.get(0).station.lat,found.get(0).station.lon,14);}});}});}
 private void show(final ExplorePlaces.Place p){
 if(closed||paused)return;if(detail!=null)detail.dismiss();map.selectedStop(p.station);map.center(p.station.lat,p.station.lon,16);
 final Dialog d=new Dialog(a);detail=d;d.requestWindowFeature(Window.FEATURE_NO_TITLE);
 LinearLayout panel=new LinearLayout(a);panel.setOrientation(1);panel.setPadding(dp(16),dp(8),dp(16),dp(12));panel.setBackgroundDrawable(shape(theme.surface,theme.border,18));
 View grip=new View(a);grip.setBackgroundDrawable(shape(theme.muted,0,3));LinearLayout.LayoutParams gp=new LinearLayout.LayoutParams(dp(36),dp(4));gp.gravity=Gravity.CENTER_HORIZONTAL;panel.addView(grip,gp);
 panel.addView(text(p.name,22,theme.ink));
 Button route=button("Yol tarifi al",true);panel.addView(route);route.setOnClickListener(new View.OnClickListener(){public void onClick(View v){d.dismiss();if(!closed&&nav!=null)nav.target(p.station);}});
 ScrollView scroll=new ScrollView(a);panel.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));LinearLayout content=new LinearLayout(a);content.setOrientation(1);scroll.addView(content);
 final ImageView photo=new ImageView(a);photo.setScaleType(ImageView.ScaleType.CENTER_CROP);photo.setVisibility(View.GONE);content.addView(photo,new LinearLayout.LayoutParams(-1,dp(180)));
 final HorizontalScrollView galleryScroll=new HorizontalScrollView(a);galleryScroll.setVisibility(View.GONE);final LinearLayout gallery=new LinearLayout(a);galleryScroll.addView(gallery);content.addView(galleryScroll,new LinearLayout.LayoutParams(-1,dp(150)));
 final TextView credit=text("",12,theme.muted);content.addView(credit);
 final TextView wiki=text(ExplorePlaces.isMall(p)?"Alışveriş yapmak, kahve içmek, çalışmak veya dinlenmek için uygun bir yerdir.":"Yer bilgileri yükleniyor…",14,theme.ink);content.addView(wiki);
 final TextView info=text(ExplorePlaces.detailsText(p).replaceAll("(?m)^(Kategori|Vikipedi):[^\\n]*\\n",""),14,theme.ink);content.addView(info);
 Button osm=button("OSM kaydı");content.addView(osm);osm.setOnClickListener(new View.OnClickListener(){public void onClick(View v){try{a.startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(p.osmUrl())));}catch(Exception ignored){}}});
 Button close=button("Kapat");panel.addView(close);close.setOnClickListener(new View.OnClickListener(){public void onClick(View v){d.dismiss();}});
 d.setContentView(panel);d.show();final Window w=d.getWindow();if(w!=null){w.setBackgroundDrawableResource(android.R.color.transparent);w.setGravity(Gravity.BOTTOM);w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);w.setWindowAnimations(android.R.style.Animation_Dialog);w.setLayout(-1,(int)(a.getResources().getDisplayMetrics().heightPixels*.65));}
 grip.setOnTouchListener(new View.OnTouchListener(){float y;public boolean onTouch(View v,android.view.MotionEvent e){if(e.getAction()==0){y=e.getRawY();return true;}if(e.getAction()==1){float delta=e.getRawY()-y;if(delta>dp(100))d.dismiss();else if(w!=null)w.setLayout(-1,(int)(a.getResources().getDisplayMetrics().heightPixels*(delta<0?.9:.4)));return true;}return true;}});
 worker.execute(new Runnable(){public void run(){
 try{ExplorePlaces.details(p);}catch(Exception ignored){}
 final String txt=ExplorePlaces.detailsText(p).replaceAll("(?m)^(Kategori|Vikipedi):[^\\n]*\\n","");
 final boolean mall=ExplorePlaces.isMall(p);
 final String image=p.tags.get("image"),mapillary=p.tags.get("mapillary");
 android.graphics.Bitmap loaded=null;
 // OSM's image=* is an explicit photograph attached to this exact place.
 // Do not scrape image-search results or show unrelated nearby buildings.
 if(image!=null&&image.startsWith("https://")&&!image.contains("wikipedia.org")&&!image.contains("wikimedia.org")&&image.matches("(?i)^https://[^\\\\s]+\\\\.(jpg|jpeg|png|webp)(\\\\?[^\\\\s]*)?$")){
  try{
   byte[] bytes=MapHttp.request(image,null,"",1048576);
   android.graphics.BitmapFactory.Options options=new android.graphics.BitmapFactory.Options();
   options.inJustDecodeBounds=true;android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.length,options);
   if(options.outWidth>=240&&options.outHeight>=160&&options.outWidth<=options.outHeight*4){
    options.inJustDecodeBounds=false;options.inSampleSize=Math.max(1,Math.max(options.outWidth,options.outHeight)/720);
    loaded=android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.length,options);
   }
  }catch(Exception ignored){}
 }
 final android.graphics.Bitmap picture=loaded;
 main.post(new Runnable(){public void run(){
  if(closed||paused||!d.isShowing())return;
  info.setText(txt);
  wiki.setText(mall?"Alışveriş yapmak, kahve içmek, çalışmak veya dinlenmek için uygun bir yerdir.":"Yer açıklaması için OpenStreetMap kaydını inceleyebilirsiniz.");
  if(picture!=null){
   photo.setImageBitmap(picture);photo.setVisibility(View.VISIBLE);
   credit.setText("Bina dışı fotoğraf · OpenStreetMap image etiketi. Kaynak ve kullanım iznini doğrulayın.");
   credit.setOnClickListener(new View.OnClickListener(){public void onClick(View v){try{a.startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(image)));}catch(Exception ignored){}}});
  }else if(mapillary!=null&&mapillary.matches("[0-9]{5,25}")){
   credit.setText("Mapillary sokak fotoğrafını aç · Bina eşleşmesini kontrol edin.");
   credit.setOnClickListener(new View.OnClickListener(){public void onClick(View v){try{a.startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://www.mapillary.com/app/?pKey="+mapillary)));}catch(Exception ignored){}}});
  }else credit.setText("Bu yer için doğrulanmış dış cephe fotoğrafı bulunamadı.");
 }});
 }});

 }
 private static String claim(org.json.JSONObject claims,String key){try{return claims.getJSONArray(key).getJSONObject(0).getJSONObject("mainsnak").getJSONObject("datavalue").getString("value");}catch(Exception ignored){return "";}}
 void pause(boolean value){paused=value;map.pause(value);main.removeCallbacks(tick);if(!value)main.post(tick);}
 void close(){closed=true;generation++;main.removeCallbacksAndMessages(null);worker.shutdownNow();weatherWorker.shutdownNow();if(detail!=null&&detail.isShowing())detail.dismiss();map.close();}
}
