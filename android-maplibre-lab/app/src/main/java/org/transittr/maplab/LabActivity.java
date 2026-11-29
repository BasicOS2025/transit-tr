package org.transittr.maplab;
import android.app.Activity;
import android.os.Bundle;
import android.os.Debug;
import android.os.Handler;
import android.os.Looper;
import android.content.ComponentCallbacks2;
import android.widget.*;
import android.view.View;
import android.util.Log;
import org.maplibre.android.MapLibre;
import org.maplibre.android.maps.MapView;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.MapLibreMapOptions;
import org.maplibre.android.maps.Style;
import org.maplibre.android.camera.CameraPosition;
import org.maplibre.android.geometry.LatLng;

/** Isolated test APK, no transit data, never automatically starts network maps. */
public final class LabActivity extends Activity {
 private static final int BUDGET_KIB=30*1024;
 private final Handler handler=new Handler(Looper.getMainLooper());
 private MapView view;
 private MapLibreMap map;
 private LinearLayout host;
 private TextView status;
 private boolean resumed,started,online;
 private int peak,overBudget,serial;
 private final Runnable monitor=new Runnable(){public void run(){
   if(!resumed)return;
   Debug.MemoryInfo info=new Debug.MemoryInfo();Debug.getMemoryInfo(info);
   int pss=info.getTotalPss();peak=Math.max(peak,pss);
   status.setText("PSS "+pss+" KiB · peak "+peak+" KiB / "+BUDGET_KIB+" KiB");
   Log.i("TransitMapLab","pss_kib="+pss+" peak_kib="+peak+" map="+(view!=null)+" online="+online);
   if(view!=null){if(pss>=BUDGET_KIB){if(++overBudget>=3){destroyMap();status.append(" · limit exceeded; map closed");}}else overBudget=0;}
   handler.postDelayed(this,3000);
 }};
 @Override public void onCreate(Bundle state){
  super.onCreate(state);
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(0xff080808);
  status=new TextView(this);status.setTextColor(0xffffffff);root.addView(status);
  LinearLayout bar=new LinearLayout(this);root.addView(bar);
  button(bar,"Offline test",()->open(false));button(bar,"OSM test",()->open(true));button(bar,"Unload",()->destroyMap());
  host=new LinearLayout(this);host.setOrientation(1);root.addView(host,new LinearLayout.LayoutParams(-1,0,1));
  TextView credit=new TextView(this);credit.setText("Experimental · synthetic overlays · © OpenStreetMap contributors (OSM test)");
  credit.setTextColor(0xffcccccc);root.addView(credit);setContentView(root);
  credit.setOnClickListener(v->{try{startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse("https://www.openstreetmap.org/copyright")));}catch(Exception ignored){}});
 }
 private void button(LinearLayout bar,String title,Runnable action){Button b=new Button(this);b.setText(title);bar.addView(b,new LinearLayout.LayoutParams(0,-2,1));b.setOnClickListener(v->action.run());}
 private void open(boolean useNetwork){
  destroyMap();online=useNetwork;overBudget=0;final int token=++serial;
  try{
   MapLibre.getInstance(this);
   MapLibreMapOptions options=new MapLibreMapOptions().textureMode(false).prefetchesTiles(false).camera(new CameraPosition.Builder().target(new LatLng(39.9255,32.8538)).zoom(13).build());
   view=new MapView(this,options);host.addView(view,new LinearLayout.LayoutParams(-1,-1));
   view.onCreate(null);view.setMaximumFps(20);
   if(started)view.onStart();if(resumed)view.onResume();
   view.getMapAsync(m->{if(token!=serial||view==null)return;map=m;m.setPrefetchZoomDelta(0);m.setTileCacheEnabled(false);m.getUiSettings().setTiltGesturesEnabled(false);m.getUiSettings().setRotateGesturesEnabled(false);m.setMaxZoomPreference(18);m.setStyle(new Style.Builder().fromJson(style(useNetwork)));});
  }catch(RuntimeException|LinkageError e){Log.e("TransitMapLab","Map init failed",e);destroyMap();status.setText("MapLibre unavailable");}
 }
 private static String style(boolean network){
  // Minimal background, optional single raster source, and deterministic synthetic vector geometry.
  return "{\"version\":8,\"sources\":{"+(network?"\"osm\":{\"type\":\"raster\",\"tiles\":[\"https://tile.openstreetmap.org/{z}/{x}/{y}.png\"],\"tileSize\":256,\"maxzoom\":18,\"attribution\":\"© OpenStreetMap contributors\"},":"")+
    "\"test\":{\"type\":\"geojson\",\"data\":{\"type\":\"FeatureCollection\",\"features\":[{\"type\":\"Feature\",\"properties\":{},\"geometry\":{\"type\":\"LineString\",\"coordinates\":[[32.835,39.92],[32.8538,39.9255],[32.87,39.93]]}},{\"type\":\"Feature\",\"properties\":{},\"geometry\":{\"type\":\"Point\",\"coordinates\":[32.8538,39.9255]}}]}}},\"layers\":[{\"id\":\"bg\",\"type\":\"background\",\"paint\":{\"background-color\":\"#171717\"}},"+
    (network?"{\"id\":\"osm\",\"type\":\"raster\",\"source\":\"osm\",\"paint\":{\"raster-saturation\":-1,\"raster-brightness-max\":0.55}},":"")+
    "{\"id\":\"route\",\"type\":\"line\",\"source\":\"test\",\"paint\":{\"line-color\":\"#90bfff\",\"line-width\":4}},{\"id\":\"bus\",\"type\":\"circle\",\"source\":\"test\",\"paint\":{\"circle-radius\":7,\"circle-color\":\"#4285f4\"}}]}";
 }
 private void destroyMap(){++serial;if(view!=null){MapView old=view;view=null;map=null;if(resumed)old.onPause();if(started)old.onStop();host.removeView(old);old.onDestroy();}online=false;overBudget=0;}
 @Override protected void onStart(){super.onStart();started=true;if(view!=null)view.onStart();}
 @Override protected void onResume(){super.onResume();resumed=true;if(view!=null)view.onResume();handler.removeCallbacks(monitor);handler.post(monitor);}
 @Override protected void onPause(){handler.removeCallbacks(monitor);if(view!=null)view.onPause();resumed=false;super.onPause();}
 @Override protected void onStop(){if(view!=null)view.onStop();started=false;super.onStop();}
 @Override public void onLowMemory(){super.onLowMemory();if(view!=null){view.onLowMemory();destroyMap();}}
 @Override public void onTrimMemory(int level){super.onTrimMemory(level);if(view!=null&&level>=ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW){view.onLowMemory();destroyMap();}}
 @Override protected void onDestroy(){handler.removeCallbacks(monitor);destroyMap();super.onDestroy();}
}
