package org.transittr;
import java.util.*;

/**
 * Pure matching for Metro İstanbul service notices against saved favourite lines.
 * No Android or JSON dependency, so it stays testable on a plain JVM.
 * An empty result means "no notice matched", never "all lines are normal".
 */
public final class ServiceAlertMatch {
 public static final int MAX_TEXT=300,MAX_NOTICES=50;

 /** Returns notice texts whose line matches the favourite line, de-duplicated, bounded. */
 public static ArrayList<String> matching(String favouriteLine,String[] lineNames,String[] descriptions){
  ArrayList<String> out=new ArrayList<String>();
  if(favouriteLine==null||lineNames==null||descriptions==null)return out;
  String wanted=normalize(favouriteLine);
  if(wanted.length()==0)return out;
  int n=Math.min(lineNames.length,descriptions.length);
  for(int i=0;i<n&&i<MAX_NOTICES;i++){
   if(!wanted.equals(normalize(lineNames[i])))continue;
   String text=clean(descriptions[i]);
   if(text.length()==0||out.contains(text))continue;
   out.add(text);
  }
  return out;
 }

 /** Uppercase, trimmed line code without spaces; Character.toUpperCase is locale-free. */
 static String normalize(String line){
  if(line==null)return "";
  StringBuilder b=new StringBuilder();
  String s=line.trim();
  for(int i=0;i<s.length()&&b.length()<16;i++){
   char c=s.charAt(i);
   if(Character.isWhitespace(c))continue;
   b.append(Character.toUpperCase(c));
  }
  return b.toString();
 }

 /** Collapses whitespace and bounds length so a notice cannot flood the UI. */
 static String clean(String text){
  if(text==null)return "";
  String s=text.replaceAll("\\s+"," ").trim();
  return s.length()>MAX_TEXT?s.substring(0,MAX_TEXT-1)+"\u2026":s;
 }
}
