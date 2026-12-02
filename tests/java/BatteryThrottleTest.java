package org.transittr;
public final class BatteryThrottleTest {
 public static void main(String[] args){
  if(!BatteryThrottle.shouldSave(10,100,0)||BatteryThrottle.shouldSave(10,100,1)||BatteryThrottle.shouldSave(-1,100,0)||BatteryThrottle.shouldSave(80,100,0))throw new AssertionError("battery state");
  if(BatteryThrottle.periodMillis(5000,true)!=60000L||BatteryThrottle.periodMillis(120000,true)!=120000L||BatteryThrottle.periodMillis(5000,false)!=5000L)throw new AssertionError("poll interval");
  System.out.println("Legacy-compatible battery throttling passed");
 }
}
