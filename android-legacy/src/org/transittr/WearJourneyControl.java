package org.transittr;
import android.content.*;
import java.lang.ref.WeakReference;
/** Executes only a PendingIntent created by this application for a paired Wear OS notification. */
public final class WearJourneyControl extends BroadcastReceiver {
 public static final String END="org.transittr.END_JOURNEY";
 private static WeakReference<RouteJourneyScreen> screen=new WeakReference<RouteJourneyScreen>(null);
 public static void attach(RouteJourneyScreen value){screen=new WeakReference<RouteJourneyScreen>(value);}
 public static void detach(RouteJourneyScreen value){if(screen.get()==value)screen.clear();}
 @Override public void onReceive(Context c,Intent intent){
  if(intent==null||!END.equals(intent.getAction()))return;
  RouteJourneyScreen value=screen.get();if(value!=null)value.stopFromWear();
 }
}