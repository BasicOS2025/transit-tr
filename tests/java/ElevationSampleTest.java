package org.transittr;
public final class ElevationSampleTest {
 public static void main(String[] args){
  ElevationSample.Summary s=ElevationSample.calculate(new double[]{100,109,101,120},new double[]{0,100,200,300});
  if(s==null||Math.round(s.ascent)!=28||Math.round(s.descent)!=8||Math.round(s.maxSegmentGrade)!=19)throw new AssertionError("terrain samples");
  if(ElevationSample.calculate(new double[]{100,110},new double[]{0,0})!=null)throw new AssertionError("zero distance");
  if(ElevationSample.calculate(new double[]{100,Double.NaN},new double[]{0,100})!=null)throw new AssertionError("invalid height");
  System.out.println("Coarse terrain estimate checks passed");
 }
}
