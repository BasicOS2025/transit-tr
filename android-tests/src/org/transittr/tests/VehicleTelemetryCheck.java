package org.transittr.tests;
import android.app.Instrumentation;import android.os.Bundle;import org.json.JSONObject;import java.lang.reflect.*;
public final class VehicleTelemetryCheck extends Instrumentation {
 public void onCreate(Bundle b){super.onCreate(b);start();}
 public void onStart(){Bundle out=new Bundle();boolean pass=false;try{
  ClassLoader loader=getTargetContext().getClassLoader();Class<?> vehicle=loader.loadClass("org.transittr.JourneyData$Vehicle"),telemetry=loader.loadClass("org.transittr.VehicleTelemetry");
  Method read=telemetry.getMethod("read",vehicle,JSONObject.class,String[].class),format=telemetry.getMethod("displayPlate",String.class);
  if(!"06 HO 9999".equals(format.invoke(null,"06ho9999"))||!"34 ABC 123".equals(format.invoke(null,"34-abc-123")))throw new AssertionError("plate spacing");
  Object bus=vehicle.newInstance();read.invoke(null,bus,new JSONObject("{\"engelliDurumu\":true,\"plaka_no\":\"06ho9999\"}"),new String[]{"plaka_no"});
  if(!"06 HO 9999".equals(vehicle.getField("plate").get(bus)))throw new AssertionError("normalized plate display");
  if(!"Tekerlekli sandalye erişimi var".equals(vehicle.getField("accessibility").get(bus)))throw new AssertionError("accessibility boolean");
  Object no=vehicle.newInstance();read.invoke(null,no,new JSONObject("{\"ENGELLI_DURUMU\":\"yok\"}"),new String[0]);
  if(!"Tekerlekli sandalye erişimi yok".equals(vehicle.getField("accessibility").get(no)))throw new AssertionError("accessibility negative");
  pass=true;out.putString("stream","PASS plate spacing and accessibility source labels\n");
 }catch(Throwable e){java.io.StringWriter w=new java.io.StringWriter();e.printStackTrace(new java.io.PrintWriter(w));out.putString("stream","FAIL "+w);}finish(pass?-1:0,out);}
}
