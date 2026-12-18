package org.transittr;
import android.app.*;
import android.content.*;
import android.os.*;
import android.service.notification.*;
/** Opt-in Wear OS notification bridge. No account, location or network relay. */
public final class WearJourneyListener extends NotificationListenerService {
 public static final String PREFS="phone-journey";
 public static final String ACTION="org.transittr.wear.JOURNEY_CHANGED";
 private static final String PREFIX="Transit TR · ";private static volatile PendingIntent remoteStop;
 public static boolean stopPhone(){PendingIntent action=remoteStop;if(action==null)return false;try{action.send();return true;}catch(PendingIntent.CanceledException e){remoteStop=null;return false;}}
 @Override public void onListenerConnected(){super.onListenerConnected();try{StatusBarNotification[] active=getActiveNotifications();if(active!=null)for(StatusBarNotification item:active)onNotificationPosted(item);}catch(Exception ignored){}}
 @Override public void onNotificationPosted(StatusBarNotification sbn){
  if(sbn==null||!"org.transittr".equals(sbn.getPackageName()))return;
  Notification n=sbn.getNotification();if(n==null||n.extras==null)return;
  CharSequence title=n.extras.getCharSequence(Notification.EXTRA_TITLE);
  if(title==null||!title.toString().startsWith(PREFIX))return;
  CharSequence longText=n.extras.getCharSequence(Notification.EXTRA_BIG_TEXT);
  if(longText==null)longText=n.extras.getCharSequence(Notification.EXTRA_TEXT);
  if(longText==null||!longText.toString().startsWith("Durum: "))return;
  remoteStop=null;if(n.actions!=null)for(Notification.Action action:n.actions)if(action!=null&&action.title!=null&&action.title.toString().toLowerCase(java.util.Locale.ROOT).contains("bitir"))remoteStop=action.actionIntent;
  android.content.SharedPreferences prefs=getSharedPreferences(PREFS,0);
  int left=fieldNumber(longText.toString(),"Kalan durak: "),transfer=fieldNumber(longText.toString(),"Aktarma: ");
  int oldLeft=prefs.getInt("left",-1),oldTransfer=prefs.getInt("transfers",-1);
  if((oldLeft>left&&left>=0&&left<=2)||(oldTransfer>transfer&&transfer>=0)){
   try{android.os.Vibrator vibrator=(android.os.Vibrator)getSystemService(Context.VIBRATOR_SERVICE);if(vibrator!=null)vibrator.vibrate(new long[]{0,160,100,160},-1);}catch(Exception ignored){}
  }
  prefs.edit().putString("title",title.toString()).putString("body",longText.toString())
   .putInt("left",left).putInt("transfers",transfer)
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
 private static int fieldNumber(String text,String key){int start=text.indexOf(key);if(start<0)return -1;start+=key.length();int end=start;while(end<text.length()&&Character.isDigit(text.charAt(end)))end++;if(start==end)return -1;try{return Integer.parseInt(text.substring(start,end));}catch(Exception ignored){return -1;}}

 @Override public void onNotificationRemoved(StatusBarNotification sbn){
  if(sbn==null||!"org.transittr".equals(sbn.getPackageName()))return;
  android.content.SharedPreferences pref=getSharedPreferences(PREFS,0);
  if(sbn.getKey().equals(pref.getString("key",""))){
   remoteStop=null;pref.edit().clear().commit();
   NotificationManager manager=(NotificationManager)getSystemService(Context.NOTIFICATION_SERVICE);
   if(manager!=null)manager.cancel(4182);
   sendBroadcast(new Intent(ACTION).setPackage(getPackageName()));
  }
 }
}