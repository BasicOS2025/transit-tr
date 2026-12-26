package org.transittr;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.ContextThemeWrapper;
import android.view.Window;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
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
  @Override public AlertDialog create(){final AlertDialog dialog=super.create();Window initial=dialog.getWindow();if(initial!=null){initial.setGravity(Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);initial.setWindowAnimations(0);}dialog.setOnShowListener(new DialogInterface.OnShowListener(){public void onShow(DialogInterface ignored){if(Build.VERSION.SDK_INT>=21)style(dialog,original);else animatePopup(dialog,original);}});return dialog;}
  @Override public AlertDialog show(){AlertDialog dialog=create();dialog.show();return dialog;}
 }
 public static void animate(final Dialog dialog,final Context context){
  dialog.setOnShowListener(new DialogInterface.OnShowListener(){public void onShow(DialogInterface ignored){animatePopup(dialog,context);}});
 }
 private static void style(AlertDialog dialog,Context c){
  ThemeColors t=ThemeColors.of(c);Window w=dialog.getWindow();if(w==null)return;
  w.setBackgroundDrawable(shape(c,t.surface,24));int width=c.getResources().getDisplayMetrics().widthPixels;w.setGravity(Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);w.setLayout(Math.min(width,dp(c,600)),-2);w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);WindowManager.LayoutParams params=w.getAttributes();params.dimAmount=.48f;w.setAttributes(params);if(Build.VERSION.SDK_INT>=21){try{Window.class.getMethod("setNavigationBarColor",Integer.TYPE).invoke(w,Integer.valueOf(t.surface));}catch(Exception ignored){}}animatePopup(dialog,c);
  int id=c.getResources().getIdentifier("alertTitle","id","android");android.view.View title=id==0?null:dialog.findViewById(id);if(title instanceof TextView){TextView label=(TextView)title;label.setTextColor(t.ink);label.setTextSize(20);label.setTypeface(Typeface.DEFAULT,Typeface.BOLD);}
  android.view.View message=dialog.findViewById(android.R.id.message);if(message instanceof TextView){((TextView)message).setTextColor(t.ink);((TextView)message).setTextSize(14);}
  int[] ids={DialogInterface.BUTTON_POSITIVE,DialogInterface.BUTTON_NEGATIVE,DialogInterface.BUTTON_NEUTRAL};
  for(int n:ids){Button b=dialog.getButton(n);if(b==null||b.getVisibility()!=android.view.View.VISIBLE)continue;boolean positive=n==DialogInterface.BUTTON_POSITIVE;b.setTextColor(positive?(t.dark?0xff102033:0xffffffff):t.blue);b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);b.setBackgroundDrawable(shape(c,positive?t.blue:t.input,14));b.setMinHeight(dp(c,44));b.setPadding(dp(c,10),dp(c,6),dp(c,10),dp(c,6));}
 }
 private static void animatePopup(final Dialog dialog,final Context c){
  final View decor=dialog.getWindow().getDecorView();
  decor.post(new Runnable(){public void run(){
   if(decor.getWidth()<=0||decor.getHeight()<=0)return;
   android.view.animation.AnimationSet opening=new android.view.animation.AnimationSet(true);
   opening.addAnimation(new android.view.animation.TranslateAnimation(0,0,dp(c,12),0));
   opening.addAnimation(new android.view.animation.AlphaAnimation(.94f,1f));
   opening.setDuration(180);opening.setInterpolator(new android.view.animation.DecelerateInterpolator());decor.startAnimation(opening);
   if(!(decor instanceof ViewGroup))return;
   final ViewGroup root=(ViewGroup)decor;int width=decor.getWidth(),height=decor.getHeight();
   final Bitmap image=Bitmap.createBitmap(Math.max(1,width/4),Math.max(1,height/4),Bitmap.Config.ARGB_8888);
   Canvas snapshot=new Canvas(image);snapshot.scale(image.getWidth()/(float)width,image.getHeight()/(float)height);decor.draw(snapshot);
   final PopupTrail trail=new PopupTrail(c,image);root.addView(trail,root.getChildCount(),new ViewGroup.LayoutParams(width,height));
   android.view.animation.AnimationSet blur=new android.view.animation.AnimationSet(true);
   blur.addAnimation(new android.view.animation.TranslateAnimation(0,0,0,dp(c,4)));
   blur.addAnimation(new android.view.animation.AlphaAnimation(.28f,0f));
   blur.setDuration(100);blur.setInterpolator(new android.view.animation.DecelerateInterpolator());
   blur.setAnimationListener(new android.view.animation.Animation.AnimationListener(){
    public void onAnimationStart(android.view.animation.Animation animation){}
    public void onAnimationRepeat(android.view.animation.Animation animation){}
    public void onAnimationEnd(android.view.animation.Animation animation){if(trail.getParent()==root)root.removeView(trail);trail.release();}
   });
   trail.startAnimation(blur);
   root.postDelayed(new Runnable(){public void run(){if(trail.getParent()==root)root.removeView(trail);trail.release();}},130);
  }});
 }
 private static final class PopupTrail extends View {
  private Bitmap image;private final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG|Paint.ANTI_ALIAS_FLAG);private final Rect bounds=new Rect();
  PopupTrail(Context c,Bitmap bitmap){super(c);image=bitmap;setClickable(false);}
  @Override protected void onDraw(Canvas canvas){if(image!=null){bounds.set(0,0,getWidth(),getHeight());canvas.drawBitmap(image,null,bounds,paint);}}
  void release(){if(image!=null){image.recycle();image=null;}}
 }
}
