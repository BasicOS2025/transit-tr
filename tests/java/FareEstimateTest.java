package org.transittr;
public final class FareEstimateTest{
 public static void main(String[] args){
  if(FareEstimate.cents(2500,3)!=7500)throw new AssertionError("three boarding scenario");
  if(FareEstimate.cents(-1,1)!=-1||FareEstimate.cents(2500,0)!=-1||FareEstimate.cents(999999,1)!=-1)throw new AssertionError("reject unknown or invalid fares");
  if(!FareEstimate.format(1234).equals("12.34 TL"))throw new AssertionError("display");
  System.out.println("Manual fare scenario passed");
 }
}
