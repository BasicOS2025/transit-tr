package org.transittr;
/** Self-contained offline camera OCR smoke tests; no Android SDK required. */
public final class StopNumberOcrTest {
 private static final String[][] FONT={
 {"01110","10001","10011","10101","11001","10001","01110"},
 {"00100","01100","00100","00100","00100","00100","01110"},
 {"01110","10001","00001","00010","00100","01000","11111"},
 {"11110","00001","00001","01110","00001","00001","11110"},
 {"00010","00110","01010","10010","11111","00010","00010"},
 {"11111","10000","10000","11110","00001","00001","11110"},
 {"01111","10000","10000","11110","10001","10001","01110"},
 {"11111","00001","00010","00100","01000","01000","01000"},
 {"01110","10001","10001","01110","10001","10001","01110"},
 {"01110","10001","10001","01111","00001","00001","11110"}};
 private static int[] render(String text,boolean inverted) {
  int w=20+text.length()*27,h=80,background=inverted?0xff000000:0xffffffff,ink=inverted?0xffffffff:0xff000000;
  int[] pixels=new int[w*h];java.util.Arrays.fill(pixels,background);
  for(int i=0;i<text.length();i++){String[] glyph=FONT[text.charAt(i)-'0'];for(int y=0;y<7;y++)for(int x=0;x<5;x++)if(glyph[y].charAt(x)=='1')for(int yy=0;yy<4;yy++)for(int xx=0;xx<4;xx++)pixels[(18+y*4+yy)*w+10+i*27+x*4+xx]=ink;}
  return pixels;
 }
 private static void check(String number,boolean invert){
  int w=20+number.length()*27;String result=StopNumberOcr.scan(render(number,invert),w,80,number.length());
  if(!number.equals(result))throw new AssertionError("Expected "+number+" got "+result+" invert="+invert);
 }
 private static void redSign(){
  int w=400,h=260;int[] p=new int[w*h];java.util.Arrays.fill(p,0xffe6b16e);
  // Colored oval rim is a distraction, not a digit.
  for(int y=0;y<h;y++)for(int x=0;x<w;x++){double q=Math.pow((x-200)/190.0,2)+Math.pow((y-130)/120.0,2);if(q>.88&&q<1.05)p[y*w+x]=0xffaa3032;}
  String code="12167";for(int i=0;i<code.length();i++){int d=code.charAt(i)-'0';for(int y=0;y<16;y++)for(int x=0;x<12;x++)if((RedStopDigits.glyphRow(d,y)&(1<<(11-x)))!=0)for(int yy=0;yy<4;yy++)for(int xx=0;xx<3;xx++)p[(97+y*4+yy)*w+81+i*48+x*3+xx]=0xffb03237;}
  String found=RedStopDigits.scan(p,w,h,5);if(!code.equals(found))throw new AssertionError("Red EGO-style sign: "+found);
  if(RedStopDigits.scan(p,w,h,4)!=null)throw new AssertionError("Never truncate red stop number");
 }
 public static void main(String[] args){redSign();
  check("10940",false);check("27",false);check("7",true);check("224672",false);check("10940",true);
  int[] loose=render("10940",false);
  if(!"10940".equals(StopNumberOcr.scan(loose,20+5*27,80,0)))throw new AssertionError("Unknown city should accept five digits");
  int[] six=render("224672",true);
  if(!"224672".equals(StopNumberOcr.scan(six,20+6*27,80,0)))throw new AssertionError("Unknown city should accept six digits");
  if(StopNumberOcr.scan(six,20+6*27,80,5)!=null)throw new AssertionError("Never truncate a longer stop number");
  if(StopNumberOcr.scan(new int[80*80],80,80,5)!=null)throw new AssertionError("Blank image must not be accepted");
  System.out.println("Offline camera OCR synthetic tests passed");
 }
}
