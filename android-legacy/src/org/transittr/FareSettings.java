package org.transittr;
import android.app.Activity;
import android.content.*;
import android.widget.*;
import android.text.InputType;
import java.util.Locale;
/** Per-city local configuration; no account or network requests. */
public final class FareSettings {
 private FareSettings(){}
 private static final String[] KEYS={"transfer","student-transfer","student","full","full-transfer"};
 private static final String[] LABELS={"Aktarma (genel/yedek)","Öğrenci aktarma","Öğrenci","Tam","Tam aktarma"};
 private static final long[] ANKARA={-1,1200,2000,4000,2000};
 private static SharedPreferences prefs(Context c){return c.getSharedPreferences("journey-experience",0);}
 private static String key(int city,int i){return "fare-v2-"+city+"-"+KEYS[i];}
 private static long value(Context c,int city,int i){return prefs(c).getLong(key(city,i),city==0?ANKARA[i]:i==3?prefs(c).getLong("fare-cents-"+city,-1):-1);}
 public static long[] charges(Context c,int city,JourneyPlanner.Plan p){
  boolean student=prefs(c).getBoolean("fare-student-"+city,false);
  long base=value(c,city,student?2:3),transfer=value(c,city,student?1:4);
  if(transfer<0)transfer=value(c,city,0);
  return FareEstimate.charges(city,p,base,transfer,prefs(c).getInt("fare-window-"+city,75),prefs(c).getInt("fare-limit-"+city,2));
 }
 public static long total(Context c,int city,JourneyPlanner.Plan p){return FareEstimate.total(charges(c,city,p));}
 public static String summary(Context c,int city,JourneyPlanner.Plan p){long[] a=charges(c,city,p);if(a==null)return "Ücret bilinmiyor";StringBuilder s=new StringBuilder("Tahmini ücret: "+FareEstimate.format(FareEstimate.total(a))+" ("+(prefs(c).getBoolean("fare-student-"+city,false)?"öğrenci":"tam")+")");for(int i=0;i<a.length;i++)s.append("\n").append(p.legs.get(i).code).append(": ").append(FareEstimate.format(a[i]));String pass=PassBudget.summary(c,city,a.length,FareEstimate.total(a));if(pass.length()>0)s.append("\n").append(pass);return s.toString();}
 public static void show(final Activity a,final int city){
  final SharedPreferences p=prefs(a);LinearLayout box=new LinearLayout(a);box.setOrientation(1);
  ScrollView scroll=new ScrollView(a);scroll.addView(box);final CheckBox student=new CheckBox(a);student.setText("Öğrenci tarifesiyle hesapla");student.setChecked(p.getBoolean("fare-student-"+city,false));box.addView(student);
  final EditText[] inputs=new EditText[7];
  for(int i=0;i<inputs.length;i++){TextView label=new TextView(a);label.setText(i<5?LABELS[i]+" (TL)":i==5?"Aktarma süresi (dk)":"Azami aktarma sayısı");box.addView(label);EditText e=new EditText(a);e.setSingleLine(true);e.setInputType(InputType.TYPE_CLASS_NUMBER|(i<5?InputType.TYPE_NUMBER_FLAG_DECIMAL:0));long v=i<5?value(a,city,i):p.getInt(i==5?"fare-window-"+city:"fare-limit-"+city,i==5?75:2);if(v>=0)e.setText(i<5?String.format(Locale.US,"%.2f",v/100.0):Long.toString(v));inputs[i]=e;box.addView(e);}
  TextView note=new TextView(a);note.setText("Normal şehir içi tahmin. Boş aktarma alanında genel aktarma kullanılır. Ankara: EGO listesindeki ring ↔ Metro/Ankaray ilk aktarması ücretsiz; istisnai hatlar ve özel saat tarifeleri ayrıca kontrol edilmelidir. Ankara varsayılanları 23.08.2026 tarifesi; diğer şehirlerin değerlerini gir.");box.addView(note);
  new TransitDialogs.Builder(a).setTitle("Ulaşım ücreti · "+CityRegistry.get(city).name).setView(scroll).setPositiveButton("Kaydet",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){try{long[] v=new long[5];for(int i=0;i<5;i++){String s=inputs[i].getText().toString().trim().replace(',','.');if(s.length()==0){v[i]=-1;continue;}double n=Double.parseDouble(s);if(Double.isNaN(n)||Double.isInfinite(n)||n<0||n>1000)throw new IllegalArgumentException();v[i]=Math.round(n*100);}int window=Integer.parseInt(inputs[5].getText().toString()),limit=Integer.parseInt(inputs[6].getText().toString());if(window<1||window>360||limit<0||limit>20)throw new IllegalArgumentException();SharedPreferences.Editor e=p.edit();for(int i=0;i<5;i++)e.putLong(key(city,i),v[i]);e.putBoolean("fare-student-"+city,student.isChecked()).putInt("fare-window-"+city,window).putInt("fare-limit-"+city,limit).commit();Toast.makeText(a,"Ücret ayarları kaydedildi",Toast.LENGTH_SHORT).show();}catch(Exception ex){Toast.makeText(a,"Geçerli ücret, süre ve aktarma sayısı gir.",Toast.LENGTH_LONG).show();}}}).setNegativeButton("Vazgeç",null).show();
 }
}
