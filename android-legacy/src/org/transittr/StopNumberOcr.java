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
