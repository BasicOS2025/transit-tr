package org.transittr;
import android.app.*;import android.content.*;import android.os.*;
/** Keeps an explicitly started journey controller eligible for screen-off location access.
 * Does not persist or recover the controller after process death. */
public final class JourneyForeground extends Service {
 private static final int ID=17306;
 public static boolean enable(Context c){try{Intent i=new Intent(c,JourneyForeground.class);c.startService(i);return true;}catch(Exception e){return false;}}
 public static void disable(Context c){try{c.stopService(new Intent(c,JourneyForeground.class));}catch(Exception ignored){}}
 @Override public IBinder onBind(Intent i){return null;}
 @Override public int onStartCommand(Intent i,int flags,int startId){try{String channel="transit_active_journey";NotificationManager manager=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);if(Build.VERSION.SDK_INT>=26)manager.createNotificationChannel(new NotificationChannel(channel,"Aktif yolculuk takibi",NotificationManager.IMPORTANCE_LOW));Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,channel):new Notification.Builder(this);PendingIntent open=PendingIntent.getActivity(this,ID,new Intent(this,TransitActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);b.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("Transit TR · yolculuk takibi").setContentText("Ekran kapalıyken konum ve sefer takibi · uygulamadan bitir").setOngoing(true).setOnlyAlertOnce(true).setContentIntent(open).setVisibility(Notification.VISIBILITY_PRIVATE);startForeground(ID,b.build());return START_NOT_STICKY;}catch(Exception e){stopSelf();return START_NOT_STICKY;}}
 @Override public void onDestroy(){stopForeground(true);super.onDestroy();}
}
