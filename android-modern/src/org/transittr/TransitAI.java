package org.transittr;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.app.Dialog;
import android.app.DownloadManager;
import android.content.Context;
import android.content.DialogInterface;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Handler;
import android.os.StatFs;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONObject;

/** Optional, on-device Transit AI for the Android 12+ APK only. */
public final class TransitAI {
    private static final String MODEL_NAME = "yedikule-1.4-Q4_K_M.gguf";
    private static final long MODEL_SIZE = 140275104L;
    private static final String MODEL_SHA256 = "1e89e29a8ff7df6de9ab9a957def2a22804f433a9b9cd0e00653118f80440ce0";
    private static final String MODEL_URL = "https://huggingface.co/MarulAI/Yedikule-1.4-GGUF/resolve/0a79486a3b441e06b12f2e629c21aa183559b93f/yedikule-1.4-Q4_K_M.gguf";
    private static final String PREFS = "transit-ai-v1";
    private static final String ACCEPTED = "yedikule-license-v2-accepted";
    private static final String DOWNLOAD_ID = "model-download-id";
    private static final long MIN_AVAILABLE_RAM = 500L * 1024L * 1024L;

    private final Activity activity;
    private final int city;
    private final Handler handler = new Handler();
    private Dialog dialog;
    private LinearLayout root;
    private TextView status, messages;
    private EditText question;
    private Button send, downloadButton;
    private boolean closed, busy;
    private long activeDownload;
    private File modelFile;

    private TransitAI(Activity a, int selectedCity) { activity = a; city = selectedCity; }

    public static void open(Activity activity, int city) {
        if (!ThemeColors.android12plus(activity)) return;
        new TransitAI(activity, city).show();
    }

    private int dp(float n) { return (int)(n * activity.getResources().getDisplayMetrics().density + .5f); }
    private File modelFile() { return new File(new File(activity.getFilesDir(), "transit-ai"), MODEL_NAME); }

    private void show() {
        dialog = new Dialog(activity); dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        root = new LinearLayout(activity); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dp(18), dp(14), dp(18), dp(14));
        ThemeColors theme = ThemeColors.of(activity); root.setBackgroundColor(theme.surface);
        LinearLayout title = new LinearLayout(activity); title.setGravity(Gravity.CENTER_VERTICAL);
        TextView heading = label("Transit AI", 22, theme.ink); title.addView(heading, new LinearLayout.LayoutParams(0, -2, 1));
        Button close = new Button(activity); close.setText("✕"); close.setContentDescription("Transit AI'yi kapat"); title.addView(close, new LinearLayout.LayoutParams(dp(48), dp(44)));
        close.setOnClickListener(new View.OnClickListener(){public void onClick(View v){dialog.dismiss();}}); root.addView(title);
        status = label("Model denetleniyor…", 13, theme.muted); root.addView(status);
        ScrollView scroll = new ScrollView(activity); messages = label("Transit TR'nin canlı varış servisleri, kayıtlı saatleri ve rota planlayıcısı kullanılır. Model tek başına canlı veri üretmez.", 14, theme.ink);
        messages.setPadding(dp(10), dp(10), dp(10), dp(10)); scroll.addView(messages);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout entry = new LinearLayout(activity); entry.setGravity(Gravity.CENTER_VERTICAL);
        question = new EditText(activity); question.setSingleLine(false); question.setMaxLines(3); question.setHint("Örn. 500T, 12345 durağına kaç dakika?");
        entry.addView(question, new LinearLayout.LayoutParams(0, dp(52), 1));
        send = new Button(activity); send.setText("Sor"); entry.addView(send, new LinearLayout.LayoutParams(dp(72), dp(48)));
        send.setOnClickListener(new View.OnClickListener(){public void onClick(View v){ask();}}); root.addView(entry);
        dialog.setContentView(root);
        if(dialog.getWindow()!=null){dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));dialog.getWindow().setLayout(Math.min(activity.getResources().getDisplayMetrics().widthPixels-dp(24),dp(480)),(int)(activity.getResources().getDisplayMetrics().heightPixels*.88));}
        dialog.setOnDismissListener(new DialogInterface.OnDismissListener(){public void onDismiss(DialogInterface d){closed=true;handler.removeCallbacks(downloadPoll);TransitAIEngine.unload();}});
        dialog.show(); if(dialog.getWindow()!=null)dialog.getWindow().setLayout(Math.min(activity.getResources().getDisplayMetrics().widthPixels-dp(24),dp(480)),(int)(activity.getResources().getDisplayMetrics().heightPixels*.88));
        modelFile = modelFile();
        if(modelFile.isFile() && modelFile.length()==MODEL_SIZE)loadModel();
        else {question.setVisibility(View.GONE);send.setVisibility(View.GONE);showDownload();}
    }

    private TextView label(String value,int size,int color){TextView t=new TextView(activity);t.setText(value);t.setTextSize(size);t.setTextColor(color);return t;}

    private void showDownload(){
        if(closed)return;
        status.setText("Yedikule 1.4 · Q4_K_M · 140 MB · yalnız sen indirince alınır");
        if(downloadButton==null){downloadButton=new Button(activity);downloadButton.setText("Transit AI modelini indir");root.addView(downloadButton,2,new LinearLayout.LayoutParams(-1,dp(48)));downloadButton.setOnClickListener(new View.OnClickListener(){public void onClick(View v){acceptLicenseAndDownload();}});}else downloadButton.setVisibility(View.VISIBLE);
        long saved=activity.getSharedPreferences(PREFS,0).getLong(DOWNLOAD_ID,-1);
        if(saved>0){activeDownload=saved;startDownloadPoll();}
    }

    private void acceptLicenseAndDownload(){
        new AlertDialog.Builder(activity).setTitle("Yedikule model lisansı")
                .setMessage("Bu model Yedikule Model Lisansı v2 ile sunulur. Ticari olmayan kullanım içindir; ticari kullanım için Marul AI'dan yazılı izin gerekir. Model telefona indirilir. Devam ederek lisansı kabul ettiğini onaylarsın.")
                .setNegativeButton("Vazgeç",null).setPositiveButton("Kabul et ve indir",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){activity.getSharedPreferences(PREFS,0).edit().putBoolean(ACCEPTED,true).commit();startDownload();}}).show();
    }

    private void startDownload(){
        try{
            File dir=activity.getExternalFilesDir("transit-ai");if(dir==null)throw new IllegalStateException("Uygulama indirme alanı açılamadı.");dir.mkdirs();
            StatFs fs=new StatFs(dir.getAbsolutePath());if(fs.getAvailableBytes()<MODEL_SIZE+48L*1024L*1024L)throw new IllegalStateException("Model için en az 190 MB boş alan gerekli.");
            DownloadManager dm=(DownloadManager)activity.getSystemService(Context.DOWNLOAD_SERVICE);
            DownloadManager.Request request=new DownloadManager.Request(Uri.parse(MODEL_URL));
            request.setTitle("Transit AI modeli");request.setDescription("Yedikule 1.4 Q4_K_M indiriliyor");
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setAllowedOverRoaming(false);request.setDestinationInExternalFilesDir(activity,"transit-ai",MODEL_NAME+".download");
            activeDownload=dm.enqueue(request);activity.getSharedPreferences(PREFS,0).edit().putLong(DOWNLOAD_ID,activeDownload).commit();
            question.setVisibility(View.GONE);send.setVisibility(View.GONE);status.setText("Model indiriliyor… Uygulama içinden başlatıldı.");startDownloadPoll();
        }catch(Exception e){status.setText(e.getMessage()==null?"İndirme başlatılamadı.":e.getMessage());}
    }

    private final Runnable downloadPoll=new Runnable(){public void run(){
        if(closed||activeDownload<=0)return;
        try{
            DownloadManager dm=(DownloadManager)activity.getSystemService(Context.DOWNLOAD_SERVICE);Cursor c=dm.query(new DownloadManager.Query().setFilterById(activeDownload));
            if(c==null||!c.moveToFirst()){if(c!=null)c.close();status.setText("İndirme kaydı bulunamadı; tekrar deneyebilirsin.");activeDownload=0;return;}
            int state=c.getInt(c.getColumnIndex(DownloadManager.COLUMN_STATUS));long got=c.getLong(c.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));long total=c.getLong(c.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));int reason=c.getInt(c.getColumnIndex(DownloadManager.COLUMN_REASON));c.close();
            if(state==DownloadManager.STATUS_SUCCESSFUL){finishDownload();return;}
            if(state==DownloadManager.STATUS_FAILED){status.setText("İndirme başarısız ("+reason+"). İnterneti kontrol edip tekrar dene.");activeDownload=0;activity.getSharedPreferences(PREFS,0).edit().remove(DOWNLOAD_ID).commit();return;}
            int pct=total>0?(int)(got*100/total):0;status.setText("Model indiriliyor… "+pct+"% · "+(got/1048576)+" / "+(total>0?total:MODEL_SIZE)/1048576+" MB");handler.postDelayed(this,800);
        }catch(Exception e){status.setText("İndirme durumu okunamadı.");}
    }};

    private void startDownloadPoll(){handler.removeCallbacks(downloadPoll);handler.post(downloadPoll);}

    private void finishDownload(){
        if(closed)return;
        try{
            File source=new File(activity.getExternalFilesDir("transit-ai"),MODEL_NAME+".download");
            if(source.length()!=MODEL_SIZE||!MODEL_SHA256.equals(sha256(source))){source.delete();throw new IllegalStateException("Model doğrulaması başarısız; bozuk dosya silindi. Tekrar indir.");}
            File parent=modelFile.getParentFile();if(!parent.exists()&&!parent.mkdirs())throw new IllegalStateException("Model klasörü oluşturulamadı.");
            File temp=new File(parent,MODEL_NAME+".tmp");copy(source,temp);if(modelFile.exists())modelFile.delete();if(!temp.renameTo(modelFile)){temp.delete();throw new IllegalStateException("Doğrulanmış model kaydedilemedi.");}source.delete();
            activity.getSharedPreferences(PREFS,0).edit().remove(DOWNLOAD_ID).commit();activeDownload=0;loadModel();
        }catch(Exception e){status.setText(e.getMessage()==null?"Model doğrulanamadı.":e.getMessage());activeDownload=0;activity.getSharedPreferences(PREFS,0).edit().remove(DOWNLOAD_ID).commit();}
    }

    private static void copy(File from,File to)throws Exception{InputStream in=new FileInputStream(from);FileOutputStream out=new FileOutputStream(to);try{byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1)out.write(b,0,n);out.getFD().sync();}finally{try{in.close();}finally{out.close();}}}
    private static String sha256(File file)throws Exception{MessageDigest d=MessageDigest.getInstance("SHA-256");InputStream in=new FileInputStream(file);try{byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1)d.update(b,0,n);}finally{in.close();}StringBuilder s=new StringBuilder();for(byte b:d.digest())s.append(String.format(Locale.US,"%02x",b&255));return s.toString();}

    private void loadModel(){
        if(downloadButton!=null)downloadButton.setVisibility(View.GONE);question.setVisibility(View.VISIBLE);send.setVisibility(View.VISIBLE);send.setEnabled(false);status.setText("Model telefonda hazırlanıyor…");
        final ActivityManager.MemoryInfo info=new ActivityManager.MemoryInfo();((ActivityManager)activity.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(info);
        if(((ActivityManager)activity.getSystemService(Context.ACTIVITY_SERVICE)).isLowRamDevice()||info.availMem<MIN_AVAILABLE_RAM){status.setText("Şu an boş RAM yetersiz. Diğer uygulamaları kapatıp yeniden aç; model için yaklaşık 500 MB boş RAM bırak.");return;}
        new Thread(new Runnable(){public void run(){String error=null;try{if(modelFile.length()!=MODEL_SIZE||!MODEL_SHA256.equals(sha256(modelFile)))throw new IllegalStateException("Model dosyası doğrulanamadı.");TransitAIEngine.load(activity,modelFile);}catch(Throwable e){error=e.getMessage()==null?e.getClass().getSimpleName():e.getMessage();}final String failure=error;handler.post(new Runnable(){public void run(){if(closed){if(failure==null)TransitAIEngine.unload();return;}if(failure==null){status.setText("Model hazır · yanıtlar telefonda üretilir; canlı ulaşım verisi için internet gerekir.");send.setEnabled(true);}else{status.setText("Model açılamadı: "+failure);if(failure.contains("doğrulanamadı")){modelFile.delete();question.setVisibility(View.GONE);send.setVisibility(View.GONE);showDownload();}}}});}},"TransitAI-ModelLoad").start();
    }

    private void ask(){
        final String q=question.getText().toString().trim();if(q.length()<2||busy)return;
        question.setText("");append("Sen",q);busy=true;send.setEnabled(false);status.setText("Transit TR verileri denetleniyor…");
        try{((InputMethodManager)activity.getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(question.getWindowToken(),0);}catch(Exception ignored){}
        new Thread(new Runnable(){public void run(){String evidence;try{evidence=appEvidence(activity,city,q);}catch(Exception e){evidence="Kaynak alınamadı: "+(e.getMessage()==null?"bilinmiyor":e.getMessage());}final String facts=evidence;String answer=null,error=null;try{answer=TransitAIEngine.answer("Kullanıcı sorusu: "+q+"\n\nTransit TR uygulamasından alınan doğrulanmış veri:\n"+facts+"\n\nYalnız bu veriye dayan. Bilgi eksikse açıkça söyle.");}catch(Exception e){error=e.getMessage()==null?"Yanıt üretilemedi.":e.getMessage();}final String reply=answer,fail=error;handler.post(new Runnable(){public void run(){if(closed)return;busy=false;send.setEnabled(true);if(reply!=null){append("Transit AI",reply);status.setText("Kaynak: "+sourceSummary(facts));}else status.setText("Yanıt üretilemedi: "+fail);}});}},"TransitAI-Question").start();
    }

    private void append(String who,String text){if(messages.length()>9000)messages.setText(messages.getText().subSequence(Math.max(0,messages.length()-6000),messages.length()));messages.append("\n\n"+who+"\n"+text);}
    private static String sourceSummary(String evidence){int i=evidence.indexOf("Kaynak:");if(i<0)return "uygulama verisi";int end=evidence.indexOf('\n',i);return end<0?evidence.substring(i+7).trim():evidence.substring(i+7,end).trim();}

    private static String appEvidence(Context c,int city,String q)throws Exception{
        String lower=CatalogStore.normalize(q);if(isRouteQuestion(lower))return routeEvidence(c,city,q);
        String line=lineCode(q),stop=stopCode(q,line);StringBuilder out=new StringBuilder();
        if(stop.length()==0)stop=resolveStopCode(c,city,q);
        if(stop.length()==0 && (lower.contains("yaklas") || lower.contains("geliyor") || lower.contains("kac dakika") || lower.contains("kac dk"))) {
            stop=c.getSharedPreferences("TransitActivity",0).getString("track-stop:"+city,"");
            if(line.length()==0)line=c.getSharedPreferences("TransitActivity",0).getString("track-line:"+city,"");
        }
        if(stop.length()>0){
            try{JourneyData.Snapshot snapshot=TrackingClient.query(city,stop,line);long now=System.currentTimeMillis();ArrayList<LiveTrackingAssistant.Arrival> arrivals=LiveTrackingAssistant.upcoming(snapshot,stop,now,40);out.append("Kaynak: ").append(snapshot.source).append(" · canlı durak servisi\nDurak kodu: ").append(stop).append('\n');
                int shown=0;for(LiveTrackingAssistant.Arrival a:arrivals){if(line.length()>0&&!line.equalsIgnoreCase(a.line))continue;shown++;out.append("Hat ").append(a.line).append(": yaklaşık ").append(Math.max(0,(a.seconds+59)/60)).append(" dk");if(a.name!=null&&a.name.length()>0)out.append(" · ").append(a.name);out.append("\n");}
                if(shown==0)out.append("Servis bu sorguda doğrulanmış yaklaşan araç vermedi; dakika tahmini yok.\n");
            }catch(Exception e){out.append("Canlı API sorgusu başarısız: ").append(e.getMessage()==null?"bilinmiyor":e.getMessage()).append('\n');}
            if(city==0&&line.length()>0){try{JSONObject timetable=EgoSchedule.get(c,line,false);long at=EgoSchedule.nextStopDeparture(c,line,stop,System.currentTimeMillis());if(at>0)out.append("Kaynak: EGO kayıtlı tarife; ara durak saati yaklaşık, canlı ETA değil. Sonraki geçiş ").append(clock(at)).append(" (yaklaşık ").append(Math.max(1,(at-System.currentTimeMillis()+59999)/60000)).append(" dk).\n");else if(timetable!=null)out.append("EGO kayıtlı saat verisi bulundu; ara durağa dakika hesabı doğrulanamadı.\n");}catch(Exception ignored){}}
            return out.length()==0?"Kaynak: Transit TR canlı API'leri. Bu durak için doğrulanmış sonuç yok.":out.toString();
        }
        if(isScheduleQuestion(lower)){String code=line;if(code.length()==0)return "Kaynak: Transit TR çizelge araçları. Hat kodu belirlenemedi; hangi hattı sorduğunu sor.";
            if(city==0){JSONObject table=EgoSchedule.get(c,code,false);if(table!=null){Calendar cal=Calendar.getInstance();int day=cal.get(Calendar.DAY_OF_WEEK)==Calendar.SATURDAY?1:cal.get(Calendar.DAY_OF_WEEK)==Calendar.SUNDAY?2:0;out.append("Kaynak: EGO yayımlanmış tarife · ").append(table.optString("name",code)).append("\n").append(EgoSchedule.description(table,day));return out.toString();}}
            return "Kaynak: Transit TR çizelge araçları. Bu şehir ve hat için uygulama kayıtlı bir kalkış saati sağlamadı; canlı araç varışı için durak kodu gerekli.";
        }
        return "Kaynak: Transit TR canlı varış ve rota araçları. Sorguda durak numarası, hat veya başlangıç-varış yeri bulunamadı. Daha net konum iste.";
    }

    private static boolean isRouteQuestion(String q){return q.contains("nasil gider")||q.contains("nasil gidebil")||q.contains("rota")||q.contains("gidebilirim");}
    private static boolean isScheduleQuestion(String q){return q.contains("saat")||q.contains("tarife")||q.contains("sefer ne zaman")||q.contains("kalkis");}
    private static String stopCode(String q,String line){Matcher m=Pattern.compile("(?i)(?:durak(?:ta|a|ina|inda)?\\s*(?:no|numarasi|kodu)?\\s*[:#]?\\s*|([0-9]{2,8})\\s*(?:nolu\\s*)?durak)([0-9]{2,8})?").matcher(q);if(m.find()){String v=m.group(2);if(v==null)v=m.group(1);if(v!=null)return v;}m=Pattern.compile("(?<![0-9])([0-9]{3,8})(?![0-9])").matcher(q);while(m.find()){String n=m.group(1);if(!line.matches("[0-9].*")||!line.startsWith(n))return n;}return "";}
    private static String resolveStopCode(Context c,int city,String q){try{String term=CatalogStore.normalize(q).replaceAll("(?i)\\b(kac|dakika|dk|sonra|su|su an|suan|yaklasan|yaklasiyor|otobus|otobusu|hat|hatti|durak|duraga|durakta|geliyor|gelir|ne zaman|hangi)\\b"," ").replaceAll("[0-9]{2,8}"," ").replaceAll("\\s+"," ").trim();if(term.length()<3)return "";CatalogStore.Page page=new CatalogStore(c).page(city,1,term,0);return page.items.isEmpty()?"":page.items.get(0).code;}catch(Exception ignored){return "";}}
    private static String lineCode(String q){Matcher m=Pattern.compile("(?i)\\b([0-9]{1,5}[a-zçğıöşü]{0,3}|[a-zçğıöşü]{1,3}[0-9]{1,5})\\s+hatt(?:i|inda|ina|a)?\\b").matcher(q);if(m.find())return m.group(1).toUpperCase(new Locale("tr","TR"));m=Pattern.compile("(?i)(?:hat(?:ti|ta|tinda|tina)?\\s*[:#]?\\s*)([a-z0-9çğıöşü-]{1,10})").matcher(q);return m.find()?m.group(1).toUpperCase(new Locale("tr","TR")):"";}
    private static String clock(long millis){java.text.SimpleDateFormat f=new java.text.SimpleDateFormat("HH:mm",Locale.US);f.setTimeZone(java.util.TimeZone.getTimeZone("GMT+03:00"));return f.format(new java.util.Date(millis));}

    private static String routeEvidence(Context c,int city,String q)throws Exception{
        Matcher m=Pattern.compile("(?i)(.{2,70}?)['’]?(?:dan|den|tan|ten)\\s+(.{2,70}?)['’]?(?:ya|ye|a|e)\\s+(?:nasil|gidebilirim|giderim|ulasabilirim|rota)").matcher(CatalogStore.normalize(q));
        if(!m.find())return "Kaynak: Transit TR rota planlayıcısı. Başlangıç ve varış yerini 'X'den Y'ye' biçiminde belirt.";
        String from=m.group(1).replaceAll("(?i)^(?:su|buradan|suradan|ben)\\s+","").trim(),to=m.group(2).trim();
        ArrayList<ExplorePlaces.Place> origins=ExplorePlaces.search(c,city,from),destinations=ExplorePlaces.search(c,city,to);
        if(origins.isEmpty()||destinations.isEmpty())return "Kaynak: OpenStreetMap yer araması ve Transit TR rota planlayıcısı. Başlangıç veya varış yeri bulunamadı.";
        JourneyPlanner.Network network=new JourneyPlanner.Network();
        try{if(NetworkCatalog.city(city))CityCatalogOTA.network(c,city,network);else new StreamCatalog(c).journeyNetwork(city,network);}catch(Exception ignored){}
        try{network.rails(MetroData.lines(c,city));}catch(Exception ignored){}
        JourneyData.Station a=origins.get(0).station,b=destinations.get(0).station;
        ArrayList<JourneyPlanner.Plan> plans=JourneyPlanner.find(network,a,b,JourneyPlanner.DEFAULT_COSTS,1000,300);
        if(plans.isEmpty())return "Kaynak: OpenStreetMap ve Transit TR rota planlayıcısı. "+origins.get(0).name+" ile "+destinations.get(0).name+" arasında katalogda bir rota bulunamadı.";
        JourneyPlanner.Plan p=plans.get(0);StringBuilder out=new StringBuilder("Kaynak: ").append(NetworkCatalog.city(city)?"güncel şehir kataloğu":"Transit TR uygulama rota kataloğu").append(" + JourneyPlanner\n").append(origins.get(0).name).append(" → ").append(destinations.get(0).name).append("\n");
        for(JourneyPlanner.Leg leg:p.legs)out.append(leg.rail?"Raylı sistem ":"Otobüs hattı ").append(leg.code).append(" · ").append(leg.name).append("\n");
        out.append("Tahmini toplam: ").append(Math.max(1,Math.round(p.seconds/60))).append(" dk · ").append(p.transfers).append(" aktarma. Bu rota katalog ve varsayılan sürelerle tahmindir; canlı kalkış garantisi değildir.");return out.toString();
    }
}
