package org.transittr;
import java.util.*;
/** Offline recognition of isolated, high-contrast printed stop digits.
 * Returns null rather than guessing when a picture is ambiguous. */
final class StopNumberOcr {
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
 private static final class Glyph {
  int x,y,w,h,digit;double error;
  Glyph(int x,int y,int w,int h){this.x=x;this.y=y;this.w=w;this.h=h;}
 }
 static String scan(int[] argb,int width,int height,int expected) {
  if(argb==null||width<40||height<20||argb.length!=width*height||width*height>480*480)return null;
  int[] hist=new int[256],lum=new int[argb.length];
  for(int i=0;i<argb.length;i++){int c=argb[i],v=(((c>>>16)&255)*77+((c>>>8)&255)*150+(c&255)*29)>>8;lum[i]=v;hist[v]++;}
  int total=lum.length,sum=0;for(int i=0;i<256;i++)sum+=i*hist[i];
  int bestT=127,bg=0,lo=0;double best=-1;
  for(int t=0;t<255;t++){bg+=hist[t];if(bg==0||bg==total)continue;lo+=t*hist[t];double diff=(double)sum*bg-(double)total*lo;double v=diff*diff/(bg*(double)(total-bg));if(v>best){best=v;bestT=t;}}
  if(best<=0)return null;
  String chosen=null;double bestScore=Double.POSITIVE_INFINITY,second=Double.POSITIVE_INFINITY;
  for(int inverse=0;inverse<2;inverse++){
   boolean[] dark=new boolean[total];int count=0;
   for(int i=0;i<total;i++){dark[i]=inverse==0?lum[i]<=bestT:lum[i]>bestT;if(dark[i])count++;}
   if(count<total/200||count>total*3/4)continue;
   boolean[] seen=new boolean[total];int[] queue=new int[total];ArrayList<Glyph> glyphs=new ArrayList<Glyph>();
   for(int y=0;y<height;y++)for(int x=0;x<width;x++){
    int at=y*width+x;if(!dark[at]||seen[at])continue;
    int head=0,tail=1,xmin=x,xmax=x,ymin=y,ymax=y;queue[0]=at;seen[at]=true;
    while(head<tail){int p=queue[head++],px=p%width,py=p/width;
     if(px<xmin)xmin=px;if(px>xmax)xmax=px;if(py<ymin)ymin=py;if(py>ymax)ymax=py;
     for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){if(dx==0&&dy==0)continue;int xx=px+dx,yy=py+dy;if(xx<0||xx>=width||yy<0||yy>=height)continue;int n=yy*width+xx;if(dark[n]&&!seen[n]){seen[n]=true;queue[tail++]=n;}}
    }
    int cw=xmax-xmin+1,ch=ymax-ymin+1;
    if(ch<12||ch>height*9/10||cw<2||cw>ch*1.3||cw<ch*0.12||tail<ch*2/3)continue;
    Glyph g=new Glyph(xmin,ymin,cw,ch);g.error=Double.POSITIVE_INFINITY;
    for(int d=0;d<10;d++){
     String[] f=FONT[d];int left=5,right=-1,top=7,bottom=-1;
     for(int fy=0;fy<7;fy++)for(int fx=0;fx<5;fx++)if(f[fy].charAt(fx)=='1'){left=Math.min(left,fx);right=Math.max(right,fx);top=Math.min(top,fy);bottom=Math.max(bottom,fy);}
     int misses=0;
     for(int gy=0;gy<7;gy++)for(int gx=0;gx<5;gx++){
      int xx=xmin+Math.min(cw-1,(int)((gx+.5)*cw/5)),yy=ymin+Math.min(ch-1,(int)((gy+.5)*ch/7));
      int tx=left+Math.min(right-left,(int)((gx+.5)*(right-left+1)/5));
      int ty=top+Math.min(bottom-top,(int)((gy+.5)*(bottom-top+1)/7));
      if(dark[yy*width+xx]!=(f[ty].charAt(tx)=='1'))misses++;
     }
     double err=misses/35.0;if(err<g.error){g.error=err;g.digit=d;}
    }
    if(g.error<=0.30)glyphs.add(g);
   }
   Collections.sort(glyphs,new Comparator<Glyph>(){public int compare(Glyph a,Glyph b){return a.x-b.x;}});
   for(int i=0;i<glyphs.size();i++){
    int min=expected>0?expected:4,max=expected>0?expected:6;
    for(int size=min;size<=max&&i+size<=glyphs.size();size++){
     StringBuilder number=new StringBuilder();double score=0;boolean valid=true;Glyph first=glyphs.get(i),last=null;
     for(int j=i;j<i+size;j++){
      Glyph g=glyphs.get(j);
      if(last!=null&&(g.x<last.x+last.w||g.x-last.x-last.w>first.h*0.95||Math.abs((g.y+g.h/2)-(first.y+first.h/2))>first.h*0.24||g.h<first.h*0.70||g.h>first.h*1.3)){valid=false;break;}
      number.append(g.digit);score+=g.error;last=g;
     }
     if(!valid)continue;score/=size;
     if(score>0.17)continue;
     String candidate=number.toString();
     double rank=expected==0?score-(size-4)*.11:score;
     if(rank<bestScore){if(chosen!=null&&!chosen.equals(candidate))second=bestScore;bestScore=rank;chosen=candidate;}
     else if(!candidate.equals(chosen)&&rank<second)second=rank;
    }
   }
  }
  return chosen!=null&&(second==Double.POSITIVE_INFINITY||second-bestScore>0.07)?chosen:null;
 }
}

// Additional high-contrast red printed number recognizer for municipal stop signs.
// Binary normalized glyph shapes (DejaVu Sans Bold, Arimo Bold, Carlito Bold, Clear Sans Bold).
// No font files, image uploads, SDKs or server dependencies.
final class RedStopDigits {
 private static final String[][] PRINT={
{"0f03fc7fe79e70ff0ff0ff0ff0ff0ff0f70f79e7fe3fc0f0","3f0ff0ff08f00f00f00f00f00f00f00f00f00f0fffffffff","7f8ffcffec1f01f00f01e03e07c0f81f03e0780fffffffff","7f87fe7fe01f01f01e1fc1f81fe01f00f00f81fffeffc7f8","03c07c0fc0fc1fc1bc3bc73c63ce3cfffffffff03c03c03c","7fe7fe7fe7007007f07fc7fe41f00f00f00fc1fffeffc3f8","0fc3fe3fe780700f30ffcffef9ff0ff0ff0f78f7fe3fc1f8","fffffffff01e01e01e03c03c0780780f00f01e01e01c03c0","1f87fe7fef0ff0f79e7fc3f87fef0ff0ff0ff0f7fe7fe1f8","1f03fc7fef1ef0ef0ff0ff9f7ff3ff00f00e01e7fc7f83f0"},
{"0f03fc7fe70e70ff0ff0ff0ff0ff0ff0f70e70e7fe3fc0f0","0f03f0ff0ef08f00f00f00f00f00f00f00f00f00f0ffffff","1f83fc7fef0f60f00f01e03c07c0f01e03c0780ffeffffff","1f83fc7fe70f00f00e07c0f80fc00e00f607f0f7fe3fe1f8","03c03c07c0fc0dc1dc39c31c71c61cffeffffff01c01c01c","7fe7fe7007007007707fc7fe70f00f00700ff0f7fe7fc1f8","0f83fc3fe78e700f00f7cffef8ff0ff0770f70f7fe3fe0f8","ffffff7ff00e01c03c0380780700f00e01e01e01c01c01c0","1f83fc79e70ef0e70e3fc1f87fe70ee0fe0ff0f70e7fe1f8","1f03fc7fef0ef0ff0ff0f79f7ff3ff00f00f70e7fe3fc1f0"},
{"0f03fc79e70ee0ee07e07e07e07e07e07e0e70e79e3fc0f0","0780f81f87f87786780780780780780780780780783ff3ff","0f03fc7fe70e60f00e00e01e03c0780f01e03c07feffffff","0f83fc79e70f70700e00e07c07e00f007607f0f79e3fc0f0","01c03c03c07c0ec1cc1cc38c70c61cfff7ff00c00c00c00c","1fe3fe3fe3803803807fc7fe00f00700700720e7fe7fc1f0","03c0780f00e01c03c07fc7fef0fe0fe0fe0ff0e79e3fc0f0","fffffffff00e01c01c0380380700700e00e01c03c0380780","0f03fc79e70e70e70e39e1fc3fe70ef0ff0ff0f79e3fe0f0","0f03fc7fef0fe07e07f0f79f7fe1fe01c0380700e01e03c0"},
{"1f83fc7fe70ef0fe07e07e07e07e07e0770f70e7fe3fc1f8","01f01f0ffffffff03f03f03f03f03f03f03f03f03f03f03f","1f87fcffe71e00e00e01e03c03c0780f03e0780fffffffff","1f87fe7fe30f00e00e0fc0f80fe01e00f00f70fffe7fe1f8","01c03c07c07c0fc1dc1dc39c71c71cffeffffff01c01c01c","3fe3fe3fe3007007f07fc7fe70f00f00700f70fffe7fc1f8","0fc1fe3fc780700700ffcffef9ff0ff0770778f7fe3fc0f8","fffffffff00e01e01c01c03c0380780700f00e00e01e01c0","1f87fc7bef0ef0e70e7fc3f87fc79ee0fe07f0fffe7fe1f8","1f03fc7fef0ee0fe0ff0ff9f7ff3ff00f00e01e7fc7f83f0"}
 };
 private static final int[][][] SHAPES=new int[PRINT.length][10][16];
 static {for(int f=0;f<PRINT.length;f++)for(int d=0;d<10;d++)for(int y=0;y<16;y++)SHAPES[f][d][y]=Integer.parseInt(PRINT[f][d].substring(y*3,y*3+3),16);}
 private static final class Digit {int x,y,w,h,d;double score;Digit(int x,int y,int w,int h){this.x=x;this.y=y;this.w=w;this.h=h;}}
 private static final class Match {String code;double score;Match(String c,double s){code=c;score=s;}}
 private static boolean sameRow(Digit a,Digit b){return b.h>=a.h*.68&&b.h<=a.h*1.43&&Math.abs((a.y+a.h*.5)-(b.y+b.h*.5))<=Math.max(a.h,b.h)*.30;}
 static String scan(int[] pixels,int w,int h,int expected){
  if(pixels==null||w<40||h<20||pixels.length!=w*h||w*h>480*480)return null;
  int stride=w+1;int[] sat=new int[(w+1)*(h+1)];short[] chroma=new short[pixels.length];int count=0;
  for(int y=0;y<h;y++){int row=0;for(int x=0;x<w;x++){int c=pixels[y*w+x],r=(c>>16)&255,g=(c>>8)&255;int v=255*(r-g)/Math.max(1,r+g);if(v>20)count++;chroma[y*w+x]=(short)v;row+=v;sat[(y+1)*stride+x+1]=sat[y*stride+x+1]+row;}}
  if(count<50)return null;
  int size=Math.min(w,h);int[] radii={Math.max(12,size/18),Math.max(15,size/12),Math.max(20,size/8)};
  HashMap<String,Integer> votes=new HashMap<String,Integer>();
  int[] labels=new int[pixels.length],queue=new int[pixels.length];
  for(int radius:radii){
   Arrays.fill(labels,0);
   for(int y=0;y<h;y++)for(int x=0;x<w;x++){int i=y*w+x,v=chroma[i];if(v<=20)continue;int l=Math.max(0,x-radius),r=Math.min(w,x+radius+1),t=Math.max(0,y-radius),b=Math.min(h,y+radius+1);int mean=(sat[b*stride+r]-sat[t*stride+r]-sat[b*stride+l]+sat[t*stride+l])/((r-l)*(b-t));if(v-mean>=9)labels[i]=-1;}
   Match m=match(labels,queue,w,h,expected);
   if(m!=null)votes.put(m.code,Integer.valueOf((votes.containsKey(m.code)?votes.get(m.code).intValue():0)+1));
  }
  String winner=null;int best=1;boolean tie=false;
  for(Map.Entry<String,Integer> e:votes.entrySet()){int v=e.getValue().intValue();if(v>best){best=v;winner=e.getKey();tie=false;}else if(v==best&&winner!=null&&!winner.equals(e.getKey()))tie=true;}
  return tie?null:winner;
 }
 private static Match match(int[] labels,int[] queue,int w,int h,int expected){
  ArrayList<Digit> digits=new ArrayList<Digit>();int id=0;
  for(int y=0;y<h;y++)for(int x=0;x<w;x++){int pos=y*w+x;if(labels[pos]!=-1)continue;id++;int head=0,tail=1,x0=x,x1=x,y0=y,y1=y;queue[0]=pos;labels[pos]=id;
   while(head<tail){int p=queue[head++],px=p%w,py=p/w;x0=Math.min(x0,px);x1=Math.max(x1,px);y0=Math.min(y0,py);y1=Math.max(y1,py);
    for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){int xx=px+dx,yy=py+dy;if(xx<0||xx>=w||yy<0||yy>=h)continue;int n=yy*w+xx;if(labels[n]==-1){labels[n]=id;queue[tail++]=n;}}
   }
   int cw=x1-x0+1,ch=y1-y0+1;if(ch<12||ch>h*.84||cw<3||cw<ch*.13||cw>ch*1.12||tail<cw*ch*.16||tail>cw*ch*.94)continue;
   int[] bits=new int[16];
   for(int gy=0;gy<16;gy++)for(int gx=0;gx<12;gx++){int hits=0,total=0;for(int sy=0;sy<3;sy++)for(int sx=0;sx<3;sx++){int xx=x0+Math.min(cw-1,(int)((gx+(sx+.5)/3)*cw/12)),yy=y0+Math.min(ch-1,(int)((gy+(sy+.5)/3)*ch/16));if(labels[yy*w+xx]==id)hits++;total++;}if(hits*2>=total)bits[gy]|=1<<(11-gx);}
   double best=1,second=1;int number=-1;
   for(int d=0;d<10;d++){int err=192;for(int f=0;f<SHAPES.length;f++){int e=0;for(int gy=0;gy<16;gy++)e+=Integer.bitCount(bits[gy]^SHAPES[f][d][gy]);err=Math.min(err,e);}double s=err/192.0;if(s<best){second=best;best=s;number=d;}else if(s<second)second=s;}
   if(best<=.30&&second-best>=.035){Digit d=new Digit(x0,y0,cw,ch);d.d=number;d.score=best;digits.add(d);if(digits.size()>160)return null;}
  }
  Collections.sort(digits,new Comparator<Digit>(){public int compare(Digit a,Digit b){return a.x-b.x;}});
  HashMap<String,Double> candidates=new HashMap<String,Double>();int min=expected>0?expected:4,max=expected>0?expected:6;
  for(int i=0;i<digits.size();i++){Digit first=digits.get(i),last=first;ArrayList<Digit> row=new ArrayList<Digit>();row.add(first);
   boolean hasPrevious=false;for(int p=i-1;p>=0;p--){Digit prev=digits.get(p);if(first.x-prev.x-prev.w>first.h*.85)continue;if(sameRow(first,prev)&&prev.x+prev.w<=first.x){hasPrevious=true;break;}}
   if(hasPrevious)continue;
   for(int j=i+1;j<digits.size();j++){Digit next=digits.get(j);if(next.x-last.x-last.w>Math.max(last.h,next.h)*.85)break;if(next.x<last.x+last.w||!sameRow(first,next))continue;row.add(next);last=next;if(row.size()>max)break;}
   if(row.size()<min||row.size()>max)continue;double sum=0;StringBuilder code=new StringBuilder();for(Digit d:row){sum+=d.score;code.append(d.d);}double score=sum/row.size();if(score>.235)continue;
   score-=Math.min(.05,first.h/(double)h*.10);String s=code.toString();Double prev=candidates.get(s);if(prev==null||score<prev.doubleValue())candidates.put(s,Double.valueOf(score));
  }
  Match winner=null;double second=Double.POSITIVE_INFINITY;
  for(Map.Entry<String,Double> e:candidates.entrySet()){double s=e.getValue().doubleValue();if(winner==null||s<winner.score){if(winner!=null)second=winner.score;winner=new Match(e.getKey(),s);}else second=Math.min(second,s);}
  return winner!=null&&second-winner.score>.035?winner:null;
 }
 // Package-private test fixture drawn from one printed template, not a captured user photo.
 static int glyphRow(int digit,int row){return SHAPES[1][digit][row];}
}
