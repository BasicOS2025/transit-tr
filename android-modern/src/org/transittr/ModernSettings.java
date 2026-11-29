package org.transittr;
import android.app.Activity;
import android.app.NotificationManager;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import android.widget.Toast;

/** Native Android 12+ settings actions; no UI or widget framework dependency. */
public final class ModernSettings {
 private ModernSettings(){}
 public static void pinWidget(Activity a){
  AppWidgetManager manager=AppWidgetManager.getInstance(a);
  try{
   if(manager.isRequestPinAppWidgetSupported() && manager.requestPinAppWidget(new ComponentName(a,TransitWidget.class),null,null))return;
  }catch(RuntimeException ignored){}
  Toast.makeText(a,"Ana ekrana uzun bas → Widget'lar → Transit TR",Toast.LENGTH_LONG).show();
 }
 public static void notificationSettings(Activity a){
  ModernApproach.channel(a);
  try{a.startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,a.getPackageName()));}
  catch(RuntimeException e){Toast.makeText(a,"Android bildirim ayarlarını açamadım.",Toast.LENGTH_LONG).show();}
 }
}
