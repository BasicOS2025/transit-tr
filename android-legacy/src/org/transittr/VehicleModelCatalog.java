package org.transittr;
import java.io.*;
import java.util.*;
/** Optional curated plate/fleet registry. No inference of manufacture year from plate syntax. */
public final class VehicleModelCatalog {
 private VehicleModelCatalog(){}
 public static final class Entry {
  public final String city,plate,fleet,brand,model,year,confidence,source;
  private Entry(String[] s){city=s[0];plate=s[1];fleet=s[2];brand=s[3];model=s[4];year=s[5];confidence=s[6];source=s[7];}
  public String label(){return (brand+" "+model+(year.length()>0?" · "+year:"")).trim()+" · "+(confidence.equals("verified")?"katalog kaydı":"tahmini eşleşme")+" · "+source;}
 }
 public static Entry lookup(Reader in,String city,String plate,String fleet)throws IOException {
  if(in==null||city==null)return null;
  String p=clean(plate),v=clean(fleet);
  if(p.length()==0&&v.length()==0)return null;
  BufferedReader br=new BufferedReader(in);String row;int rows=0;
  while((row=br.readLine())!=null&&++rows<=10000){
   if(row.startsWith("#")||row.startsWith("city\t"))continue;
   String[] a=row.split("\t",-1);if(a.length!=8)continue;
   if(!city.equals(a[0])||(!(p.length()>0&&p.equals(clean(a[1])))&&!(v.length()>0&&v.equals(clean(a[2])))))continue;
   if(a[3].trim().length()==0||a[4].trim().length()==0||a[7].trim().length()==0||a[7].length()>190||(!a[6].equals("verified")&&!a[6].equals("estimated")))continue;
   if(a[5].length()>0){try{int yr=Integer.parseInt(a[5]);if(yr<1970||yr>2100)continue;}catch(Exception e){continue;}}
   if(!a[7].startsWith("https://"))continue;
   return new Entry(a);
  }
  return null;
 }
 private static String clean(String s){return s==null?"":s.replaceAll("[^A-Za-z0-9]","").toUpperCase(Locale.US);}
}
