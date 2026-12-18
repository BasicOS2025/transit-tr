package org.transittr;
import android.content.Context;import java.io.*;
/** One compressed APK asset avoids hundreds of repeated timetable strings and ZIP headers. */
public final class EgoScheduleAsset {
 public static InputStream open(Context context,String code)throws IOException{
  DataInputStream in=new DataInputStream(new BufferedInputStream(new java.util.zip.GZIPInputStream(context.getAssets().open("ego-schedules.dbz"),8192),8192));
  try{int count=in.readInt();if(count<0||count>2000)throw new IOException("Saat dizini sınırı");for(int i=0;i<count;i++){String name=in.readUTF();int size=in.readInt();if(size<0||size>262144)throw new IOException("Saat kaydı sınırı");if(name.equals(code)){byte[] raw=new byte[size];in.readFully(raw);return new ByteArrayInputStream(raw);}int left=size;while(left>0){int skipped=in.skipBytes(left);if(skipped==0){if(in.read()==-1)throw new EOFException();skipped=1;}left-=skipped;}}throw new FileNotFoundException(code);
  }finally{in.close();}
 }
 /** Only exclude lines whose published EGO schedule explicitly contains at most two departures on the selected day. Unknown lines stay eligible. */
 public static java.util.HashSet<String> sparseLines(Context context,int dayIndex)throws IOException{
  java.util.HashSet<String> excluded=new java.util.HashSet<String>();
  if(dayIndex<0||dayIndex>2)return excluded;
  DataInputStream in=new DataInputStream(new BufferedInputStream(new java.util.zip.GZIPInputStream(context.getAssets().open("ego-schedules.dbz"),8192),8192));
  try{
   int count=in.readInt();if(count<0||count>2000)throw new IOException("Saat dizini sınırı");
   for(int i=0;i<count;i++){
    String code=in.readUTF();int size=in.readInt();if(size<0||size>262144)throw new IOException("Saat kaydı sınırı");
    byte[] raw=new byte[size];in.readFully(raw);
    try{
     org.json.JSONObject row=new org.json.JSONObject(new String(raw,"UTF-8"));
     org.json.JSONArray days=row.optJSONArray("days");
     if(code.equals(row.optString("code"))&&days!=null&&days.length()==3){
      org.json.JSONArray times=days.optJSONArray(dayIndex);
      if(times!=null&&times.length()<=2)excluded.add(code);
     }
    }catch(org.json.JSONException ignored){} // Invalid or missing data is unknown, not a low-frequency fact.
   }
  }finally{in.close();}
  return excluded;
 }
}
