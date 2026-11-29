package org.transittr;
import android.app.Activity;import android.content.Context;import android.os.Build;import android.view.View;
/** Shared persistent palette for native screens and RemoteViews; no duplicate raster tiles. */
public final class ThemeColors {
 public final boolean dark;public final int ink,muted,ground,surface,input,border,rule,blue;
 private ThemeColors(boolean value,boolean amoled){dark=value;ink=dark?0xffeef3ee:0xff141414;muted=dark?0xffb4bdb4:0xff606460;ground=dark?(amoled?0xff000000:0xff111511):0xfff4f3f1;surface=dark?(amoled?0xff171717:0xff202620):0xffffffff;input=dark?(amoled?0xff262626:0xff293129):0xffeeeeeb;border=dark?(amoled?0xff383838:0xff424c42):0xffd1d3ce;rule=dark?(amoled?0xff252525:0xff303930):0xffeef0ec;blue=dark?0xff90bfff:0xff1d5fbf;}
 private static boolean android12plus(Context c){if(Build.VERSION.SDK_INT<31)return false;try{android.content.pm.ApplicationInfo info=c.getPackageManager().getApplicationInfo(c.getPackageName(),android.content.pm.PackageManager.GET_META_DATA);return info.metaData!=null&&info.metaData.getBoolean("org.transittr.ANDROID12PLUS",false);}catch(android.content.pm.PackageManager.NameNotFoundException e){return false;}}
 public static ThemeColors of(Context c){boolean modern=android12plus(c);return new ThemeColors(c.getSharedPreferences("appearance-v1",0).getBoolean("dark",modern),modern);}
 public static void setDark(Context c,boolean value){c.getSharedPreferences("appearance-v1",0).edit().putBoolean("dark",value).commit();}
 public void window(Activity activity){activity.setTheme(dark?android.R.style.Theme_NoTitleBar:android.R.style.Theme_Light_NoTitleBar);if(Build.VERSION.SDK_INT>=23)try{activity.getWindow().addFlags(0x80000000);activity.getWindow().getClass().getMethod("setStatusBarColor",Integer.TYPE).invoke(activity.getWindow(),ground);activity.getWindow().getClass().getMethod("setNavigationBarColor",Integer.TYPE).invoke(activity.getWindow(),Build.VERSION.SDK_INT>=26?ground:0xff141414);View.class.getMethod("setSystemUiVisibility",Integer.TYPE).invoke(activity.getWindow().getDecorView(),dark?0:8192|(Build.VERSION.SDK_INT>=26?16:0));}catch(Exception ignored){}}
}
