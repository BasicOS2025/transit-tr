package org.transittr;
import java.io.StringReader;
public final class JourneyComfortTest {
 public static void main(String[] args)throws Exception{
  int a=JourneyComfort.score(200,180,0,1800,false),b=JourneyComfort.score(1100,1300,2,5400,false);
  if(a<=b||a<0||b>100)throw new AssertionError("comfort ordering");
  if(JourneyComfort.score(800,600,1,3600,true)>=JourneyComfort.score(800,600,1,3600,false))throw new AssertionError("weather penalty");
  String lines="city\tplate\tfleet\tbrand\tmodel\tyear\tconfidence\tsource\n"+
    "0\t06AB1234\t\tMaker\tModel Z\t2021\testimated\thttps://example.org/fleet\n";
  VehicleModelCatalog.Entry e=VehicleModelCatalog.lookup(new StringReader(lines),"0","06 AB 1234","");
  if(e==null||!e.label().contains("tahmini"))throw new AssertionError("registry match");
  if(VehicleModelCatalog.lookup(new StringReader(lines),"0","06ZZ999","")==null){}
  else throw new AssertionError("plate cannot imply model");
  System.out.println("Comfort ranking and evidence-based fleet lookups passed");
 }
}
