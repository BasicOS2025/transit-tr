package org.transittr;
import java.io.StringReader;
public final class JourneyComfortTest {
 public static void main(String[] args)throws Exception{
  int a=JourneyComfort.score(200,180,0,1800,false),b=JourneyComfort.score(1100,1300,2,5400,false);
  if(a<=b||a<0||b>100)throw new AssertionError("comfort ordering");
  if(JourneyComfort.score(800,600,1,3600,true)>=JourneyComfort.score(800,600,1,3600,false))throw new AssertionError("weather penalty");
  if(JourneyComfort.effort(300,0,180,1800,false)>=JourneyComfort.effort(200,2,180,1800,false))throw new AssertionError("low effort balances transfer and walking");
  if(JourneyComfort.effort(500,1,600,2400,true)<=JourneyComfort.effort(500,1,600,2400,false))throw new AssertionError("rain increases walking effort");
  if(JourneyComfort.effort(300,1,900,2400,false)<=JourneyComfort.effort(300,1,60,2400,false))throw new AssertionError("waiting effort");
  if(!Double.isInfinite(JourneyComfort.effort(Double.NaN,0,0,0,false)))throw new AssertionError("reject missing distance");
  String lines="city\tplate\tfleet\tbrand\tmodel\tyear\tconfidence\tsource\n"+
    "0\t06AB1234\t\tMaker\tModel Z\t2021\testimated\thttps://example.org/fleet\n";
  VehicleModelCatalog.Entry e=VehicleModelCatalog.lookup(new StringReader(lines),"0","06 AB 1234","");
  if(e==null||!e.label().contains("tahmini"))throw new AssertionError("registry match");
  if(VehicleModelCatalog.lookup(new StringReader(lines),"0","06ZZ999","")==null){}
  else throw new AssertionError("plate cannot imply model");
  System.out.println("Comfort ranking and evidence-based fleet lookups passed");
 }
}
