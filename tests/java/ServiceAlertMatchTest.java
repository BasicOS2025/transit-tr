package org.transittr;
import java.util.*;

public final class ServiceAlertMatchTest {
 public static void main(String[] args){
  String[] lines={"M1A","M2","M2","M4"};
  String[] texts={"Arıza nedeniyle seferler gecikmeli","Bakım çalışması","Bakım çalışması","Yalnızca M4 bilgisi"};

  ArrayList<String> hit=ServiceAlertMatch.matching("M2",lines,texts);
  if(hit.size()!=1||!hit.get(0).equals("Bakım çalışması"))throw new AssertionError("duplicate notices for one line must collapse to one");

  if(ServiceAlertMatch.matching(" m2 ",lines,texts).size()!=1)throw new AssertionError("line code match must ignore case and surrounding spaces");

  if(!ServiceAlertMatch.matching("M9",lines,texts).isEmpty())throw new AssertionError("unrelated line must not match");

  if(!ServiceAlertMatch.matching(null,lines,texts).isEmpty())throw new AssertionError("null favourite must return empty");
  if(!ServiceAlertMatch.matching("M2",null,texts).isEmpty())throw new AssertionError("null line names must return empty");
  if(!ServiceAlertMatch.matching("",lines,texts).isEmpty())throw new AssertionError("blank favourite must return empty");

  String[] blankLines={"M1A"};String[] blankText={"   "};
  if(!ServiceAlertMatch.matching("M1A",blankLines,blankText).isEmpty())throw new AssertionError("blank notice text must be skipped");

  String[] longLines={"M1A"};String[] longText={repeat('x',1000)};
  String clipped=ServiceAlertMatch.matching("M1A",longLines,longText).get(0);
  if(clipped.length()>ServiceAlertMatch.MAX_TEXT)throw new AssertionError("notice text must be bounded");

  String[] spaced={"M1A"};String[] spacedText={"Seferler   \n  gecikmeli"};
  if(!ServiceAlertMatch.matching("M1A",spaced,spacedText).get(0).equals("Seferler gecikmeli"))throw new AssertionError("whitespace must collapse");

  System.out.println("Service alert matching checks passed");
 }

 private static String repeat(char c,int n){StringBuilder b=new StringBuilder();for(int i=0;i<n;i++)b.append(c);return b.toString();}
}
