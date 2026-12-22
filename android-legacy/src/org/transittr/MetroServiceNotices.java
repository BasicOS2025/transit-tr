package org.transittr;

import java.util.*;
import org.json.*;

/** Official Metro İstanbul notices, never a prediction of normal service or vehicle position. */
public final class MetroServiceNotices {
 public static final String URL="https://api.ibb.gov.tr/MetroIstanbul/api/MetroMobile/V2/GetServiceStatuses";
 public static final int MAX_RESPONSE=1048576;
 public static final class Notice {
  public final String line,description,updated;
  Notice(String line,String description,String updated){this.line=line;this.description=description;this.updated=updated;}
 }
 public static ArrayList<Notice> parse(String raw)throws JSONException{
  JSONObject envelope=new JSONObject(raw);
  if(!Boolean.TRUE.equals(envelope.opt("Success")))throw new JSONException("Unsuccessful service response");
  JSONArray rows=envelope.getJSONArray("Data");
  if(rows.length()>ServiceAlertMatch.MAX_NOTICES)throw new JSONException("Notice limit exceeded");
  Map<String,Notice> notices=new LinkedHashMap<String,Notice>();
  int valid=0;
  for(int i=0;i<rows.length();i++){
   JSONObject row=rows.optJSONObject(i);
   if(row==null)continue;
   Object active=row.opt("IsActive"),code=row.opt("LineName"),description=row.opt("Description");
   if(!(active instanceof Boolean)||!(code instanceof String))continue;
   if(((String)code).replaceAll("\\s+","").length()>16)continue;
   String line=ServiceAlertMatch.normalize((String)code);
   if(!line.matches("[A-Z0-9-]{1,16}"))continue;
   if(Boolean.FALSE.equals(active)){valid++;continue;}
   if(!(description instanceof String))continue;
   String text=ServiceAlertMatch.clean((String)description);
   if(text.length()==0)continue;
   valid++;
   String updated=row.optString("UpdateDate","");
   if(!updated.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9:.+Z-]{5,24}"))updated="";
   String key=line+"\n"+text;
   Notice previous=notices.get(key);
   if(previous==null||updated.compareTo(previous.updated)>0)notices.put(key,new Notice(line,text,updated));
  }
  if(rows.length()>0&&valid!=rows.length())throw new JSONException("Incomplete service response");
  return new ArrayList<Notice>(notices.values());
 }
 /** null filter means all; an empty filter means no selected lines, not all. */
 public static ArrayList<Notice> select(List<Notice> notices,Set<String> filter){
  ArrayList<Notice> result=new ArrayList<Notice>();
  if(filter==null){result.addAll(notices);return result;}
  String[] lines=new String[notices.size()],texts=new String[notices.size()];
  for(int i=0;i<notices.size();i++){lines[i]=notices.get(i).line;texts[i]=notices.get(i).description;}
  Set<String> seen=new HashSet<String>();
  for(String line:filter){
   String wanted=ServiceAlertMatch.normalize(line);
   if(!seen.add(wanted))continue;
   List<String> matching=ServiceAlertMatch.matching(wanted,lines,texts);
   for(Notice n:notices)if(wanted.equals(n.line)&&matching.contains(n.description))result.add(n);
  }
  return result;
 }
 private MetroServiceNotices(){}
}
