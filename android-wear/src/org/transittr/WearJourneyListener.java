package org.transittr;
import android.app.*;
import android.content.*;
import android.os.*;
import android.service.notification.*;
/** Opt-in Wear OS notification bridge. No account, location or network relay. */
public final class WearJourneyListener extends NotificationListenerService {
 public static final String PREFS="phone-journey";
 public static final String ACTION="org.transittr.wear.JOURNEY_CHANGED";
 private static final String PREFIX="Transit TR · ";
 @Override public void onNotificationPosted(StatusBarNotification sbn){
  if(sbn==null||!"org.transittr".equals(sbn.getPackageName()))return;
  Notification n=sbn.getNotification();if(n==null||n.extras==null)return;
  CharSequence title=n.extras.getCharSequence(Notification.EXTRA_TITLE);
  if(title==null||!title.toString().startsWith(PREFIX))return;
  CharSequence longText=n.extras.getCharSequence(Notification.EXTRA_BIG_TEXT);
  if(longText==null)longText=n.extras.getCharSequence(Notification.EXTRA_TEXT);
  if(longText==null||!longText.toString().startsWith("Durum: "))return;
  getSharedPreferences(PREFS,0).edit().putString("title",title.toString()).putString("body",longText.toString())
   .putLong("updated",System.currentTimeMillis()).putString("key",sbn.getKey()).commit();
  sendBroadcast(new Intent(ACTION).setPackage(getPackageName()));
  NotificationManager manager=(NotificationManager)getSystemService(Context.NOTIFICATION_SERVICE);
  if(manager!=null){
   Intent open=new Intent(this,WearActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP|Intent.FLAG_ACTIVITY_CLEAR_TOP);
   int flags=PendingIntent.FLAG_UPDATE_CURRENT|(Build.VERSION.SDK_INT>=23?PendingIntent.FLAG_IMMUTABLE:0);
   Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,"transit_phone_sync"):new Notification.Builder(this);
   if(Build.VERSION.SDK_INT>=26){NotificationChannel channel=new NotificationChannel("transit_phone_sync","Telefon navigasyonu",NotificationManager.IMPORTANCE_DEFAULT);manager.createNotificationChannel(channel);}
   b.setSmallIcon(android.R.drawable.ic_dialog_map).setContentTitle("Transit TR · Telefon navigasyonu")
    .setContentText(title.toString().substring(PREFIX.length())).setContentIntent(PendingIntent.getActivity(this,4182,open,flags))
    .setOnlyAlertOnce(true).setOngoing(true).setLocalOnly(true);
   manager.notify(4182,b.build());
  }
 }
 @Override public void onNotificationRemoved(StatusBarNotification sbn){
  if(sbn==null||!"org.transittr".equals(sbn.getPackageName()))return;
  android.content.SharedPreferences pref=getSharedPreferences(PREFS,0);
  if(sbn.getKey().equals(pref.getString("key",""))){
   pref.edit().clear().commit();
   NotificationManager manager=(NotificationManager)getSystemService(Context.NOTIFICATION_SERVICE);
   if(manager!=null)manager.cancel(4182);
   sendBroadcast(new Intent(ACTION).setPackage(getPackageName()));
  }
 }
}