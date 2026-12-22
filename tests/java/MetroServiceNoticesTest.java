package org.transittr;

import java.util.*;
import java.io.*;
import org.json.JSONException;

public final class MetroServiceNoticesTest {
 private static String row(String line,String text,boolean active,String time){
  return "{\"LineName\":\""+line+"\",\"Description\":\""+text+"\",\"IsActive\":"+active+",\"UpdateDate\":\""+time+"\"}";
 }
 private static String response(String rows){return "{\"Success\":true,\"Data\":["+rows+"]}";}
 private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
 private static void rejected(String raw)throws Exception{
  try{MetroServiceNotices.parse(raw);}catch(JSONException expected){return;}
  throw new AssertionError("Invalid response accepted");
 }
 public static void main(String[] args)throws Exception{
  String a=row("M7","Bakım nedeniyle gecikme",true,"2026-12-20T10:00:00");
  String b=row(" m7 ","Bakım nedeniyle gecikme",true,"2026-12-22T10:00:00");
  String c=row("T5","Seferler gecikmeli",true,"2026-12-22T08:34:34.207");
  String d=row("M2","Eski kayıt",false,"2026-12-21T10:00:00");
  ArrayList<MetroServiceNotices.Notice> all=MetroServiceNotices.parse(response(a+","+b+","+c+","+d));
  check(all.size()==2,"Inactive and duplicate rows must be removed");
  check(all.get(0).updated.equals("2026-12-22T10:00:00"),"Keep latest timestamp for duplicate notice");
  Set<String> filter=new LinkedHashSet<String>(Arrays.asList("M7"," m7 ","M2","M9"));
  check(MetroServiceNotices.select(all,filter).size()==1,"Only matching favourite lines, no duplicates");
  check(MetroServiceNotices.select(all,Collections.<String>emptySet()).isEmpty(),"Empty selection never means all");
  check(MetroServiceNotices.select(all,null).size()==2,"All mode");
  check(MetroServiceNotices.parse(response("")).isEmpty(),"Valid empty response");
  check(MetroServiceNotices.parse(response(d)).isEmpty(),"Only inactive rows");
  rejected("{\"Success\":false,\"Data\":[]}");
  rejected("{\"Success\":true,\"Data\":null}");
  rejected(response(a+",{}"));
  rejected(response(row("M2"," ",true,"")));
  rejected("{\"Success\":\"true\",\"Data\":[]}");
  rejected(response("{\"LineName\":\"M2\",\"Description\":\"X\"}"));
  if(args.length>0){
   BufferedReader in=new BufferedReader(new InputStreamReader(new FileInputStream(args[0]),"UTF-8"));
   StringBuilder raw=new StringBuilder();String line;try{while((line=in.readLine())!=null)raw.append(line);}finally{in.close();}
   System.out.println("Official response parsed: "+MetroServiceNotices.parse(raw.toString()).size()+" active notices.");
  }
  System.out.println("Metro service notice checks passed");
 }
}
