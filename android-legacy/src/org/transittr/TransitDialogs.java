package org.transittr;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.ContextThemeWrapper;
import android.view.Window;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;
/** Native alerts with a shared lightweight palette. API 8 retains its system alert layout. */
public final class TransitDialogs {
 private static int dp(Context c,int n){return (int)(n*c.getResources().getDisplayMetrics().density+.5f);}
 private static Context themed(Context c){if(Build.VERSION.SDK_INT<21)return c;int id=c.getResources().getIdentifier(ThemeColors.of(c).dark?"Theme.Material":"Theme.Material.Light","style","android");return id==0?c:new ContextThemeWrapper(c,id);}
 private static GradientDrawable shape(Context c,int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(c,radius));return d;}
 public static String version(Context c){try{return c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionName;}catch(Exception ignored){return "2.5.0";}}
 public static final class Builder extends AlertDialog.Builder {
  private final Context original;
  public Builder(Context c){super(themed(c));original=c;}
  @Override public AlertDialog create(){final AlertDialog dialog=super.create();Window initial=dialog.getWindow();if(initial!=null){initial.setGravity(Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);initial.setWindowAnimations(0);}if(Build.VERSION.SDK_INT>=21)dialog.setOnShowListener(new DialogInterface.OnShowListener(){public void onShow(DialogInterface ignored){style(dialog,original);}});return dialog;}
  @Override public AlertDialog show(){AlertDialog dialog=create();dialog.show();return dialog;}
 }
 private static void style(AlertDialog dialog,Context c){
  ThemeColors t=ThemeColors.of(c);Window w=dialog.getWindow();if(w==null)return;
  w.setBackgroundDrawable(shape(c,t.surface,24));int width=c.getResources().getDisplayMetrics().widthPixels;w.setGravity(Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);w.setLayout(Math.min(width,dp(c,600)),-2);w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);WindowManager.LayoutParams params=w.getAttributes();params.dimAmount=.48f;w.setAttributes(params);if(Build.VERSION.SDK_INT>=21){try{Window.class.getMethod("setNavigationBarColor",Integer.TYPE).invoke(w,Integer.valueOf(t.surface));}catch(Exception ignored){}}if(Build.VERSION.SDK_INT>=11){View sheet=w.getDecorView();android.view.animation.AnimationSet opening=new android.view.animation.AnimationSet(true);opening.addAnimation(new android.view.animation.TranslateAnimation(android.view.animation.Animation.RELATIVE_TO_SELF,0f,android.view.animation.Animation.RELATIVE_TO_SELF,0f,android.view.animation.Animation.RELATIVE_TO_SELF,1f,android.view.animation.Animation.RELATIVE_TO_SELF,0f));opening.addAnimation(new android.view.animation.AlphaAnimation(.92f,1f));opening.setDuration(190);opening.setInterpolator(new android.view.animation.DecelerateInterpolator());sheet.startAnimation(opening);}
  int id=c.getResources().getIdentifier("alertTitle","id","android");android.view.View title=id==0?null:dialog.findViewById(id);if(title instanceof TextView){TextView label=(TextView)title;label.setTextColor(t.ink);label.setTextSize(20);label.setTypeface(Typeface.DEFAULT,Typeface.BOLD);}
  android.view.View message=dialog.findViewById(android.R.id.message);if(message instanceof TextView){((TextView)message).setTextColor(t.ink);((TextView)message).setTextSize(14);}
  int[] ids={DialogInterface.BUTTON_POSITIVE,DialogInterface.BUTTON_NEGATIVE,DialogInterface.BUTTON_NEUTRAL};
  for(int n:ids){Button b=dialog.getButton(n);if(b==null||b.getVisibility()!=android.view.View.VISIBLE)continue;boolean positive=n==DialogInterface.BUTTON_POSITIVE;b.setTextColor(positive?(t.dark?0xff102033:0xffffffff):t.blue);b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);b.setBackgroundDrawable(shape(c,positive?t.blue:t.input,14));b.setMinHeight(dp(c,44));b.setPadding(dp(c,10),dp(c,6),dp(c,10),dp(c,6));}
 }
}
