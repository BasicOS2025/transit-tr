package org.transittr;
/** Model-based travel advisory, not an official emergency warning or road-closure feed. */
public final class WeatherTravel {
 public final boolean rain,snow,storm,floodRisk,ice;
 public WeatherTravel(double rainMm,double showers,double snowCm,double precipitation,double temperature,double gust,int code){
  rain=rainMm>0||showers>0||code>=51&&code<=67||code>=80&&code<=82;
  snow=snowCm>0||code>=71&&code<=77||code==85||code==86;
  storm=gust>=60||code>=95&&code<=99;
  floodRisk=precipitation>=10||code==65||code==82||code==97||code==99;
  ice=code==56||code==57||code==66||code==67||temperature<=0&&(rain||snow);
 }
 public boolean limitedWalking(){return rain||snow||storm||floodRisk||ice;}
 public boolean severe(){return storm||floodRisk||ice;}
 public String label(){StringBuilder b=new StringBuilder();if(snow)b.append("Kar ");if(ice)b.append("Buzlanma riski ");if(storm)b.append("Fırtına riski ");if(floodRisk)b.append("Kuvvetli yağış / su baskını riski ");if(rain)b.append("Yağmur ");return b.toString().trim();}
 public int accessMeters(){return severe()?350:limitedWalking()?500:1000;}
 public int transferMeters(){return severe()?100:limitedWalking()?150:300;}
}
