package org.transittr;
import java.util.Locale;
/** User-configured normal city fares; values in kuruş. Not a card charge or exceptional-line tariff. */
public final class FareEstimate {
 private FareEstimate(){}
 // EGO official free-transfer ring list, retrieved 2026-12-12:
 // https://www.ego.gov.tr/tr/sayfa/2385/otobusten-metroya-metrodan-otobuse-1inci-aktarmalarin-ucretsiz-oldugu-ring-hatlari
 private static final String RINGS=" 110 111 113 130 132 134 136 167 171 174 175 176 202 204 205 206 207 208 209 210 211 213 214 215 216 217 222 226 227 232 233 234 236 237 238 240 241 242 243 250 254 255 259 264 268 270 271 274 275 276 283 287 289 290 291 292 293 294 295 296 297 298 299 306 308 328 346 360 364 374 385 401 409 412 414 416 430 431 448 449 455 460 461 480 483 495 507 511 512 517 521 522 524 532 534 537 538 539 541 545 551 552 553 558 559 562 566 567 568 570 572 573 575 576 580 581 582 583 584 586 587 588 589 590 591 592 593 594 595 596 597 598 606 607 208-4 216-2 217-2 226-2 226-4 226-5 226-6 228-1 228-2 232-2 236-2 255-1 255-2 255-3 255-4 256-2 266-4 266-5 268-2 271-2 288-2 291-2 385-2 405-1 415-1 418-1 437-1 438-1 439-1 440-1 441-1 443-1 444-1 446-1 447-1 456-1 468-1 472-1 474-1 477-1 485-1 486-1 487-1 488-1 490-1 492-1 493-1 494-1 501-2 502-2 507-1 507-2 530-1 530-2 541-1 541-2 555-4 556-4 570-1 575-1 580-1 581-1 584-1 585-1 588-1 589-1 591-1 592-1 594-1 597-1 598-1 611-1 612-1 632-1 641-1 ";
 public static boolean ring(String code){return code!=null&&code.length()>0&&RINGS.indexOf(" "+code.split("_")[0]+" ")>=0;}
 public static boolean metro(String code){return code!=null&&code.toUpperCase(Locale.US).matches("M[1-4]+|A1|ANKARAY");}
 public static boolean free(int city,int transfer,String previous,boolean previousRail,String next,boolean nextRail){
  return city==0&&transfer==1&&((previousRail&&metro(previous)&&!nextRail&&ring(next))||(!previousRail&&ring(previous)&&nextRail&&metro(next)));
 }
 public static long cents(long perBoarding,int boardings){if(perBoarding<0||perBoarding>100000||boardings<1||boardings>40)return -1;return perBoarding*boardings;}
 public static long[] charges(int city,JourneyPlanner.Plan plan,long base,long transfer,int window,int limit){
  if(plan==null||base<0||base>100000||plan.legs.isEmpty()||plan.legs.size()>40)return null;
  long[] result=new long[plan.legs.size()];double time=0,first=0;int transfers=0;
  JourneyPlanner.Leg last=null;
  for(int i=0;i<result.length;i++){
   JourneyPlanner.Leg leg=plan.legs.get(i);
   if(leg.stops.isEmpty())return null;
   if(last!=null){time+=JourneyPlanner.distance(last.stops.get(last.stops.size()-1),leg.stops.get(0))/plan.walkMps+plan.transferBufferSeconds+Math.max(0,leg.waitSeconds);}
   if(Double.isNaN(time)||Double.isInfinite(time))return null;
   if(i==0||time-first>window*60.0||transfers>=limit){result[i]=base;first=time;transfers=0;}
   else{transfers++;result[i]=free(city,transfers,last.code,last.rail,leg.code,leg.rail)?0:transfer;if(result[i]<0)return null;}
   time+=Math.max(0,leg.rideSeconds);last=leg;
  }return result;
 }
 /** Distance bands supplied by a verified tariff or explicitly configured by the user.
  * Upper bounds in metres, charges in kurus; unknown beyond the final band. */
 public static long distanceCharge(double metres,int[] upperBounds,long[] charges){
  if(Double.isNaN(metres)||Double.isInfinite(metres)||metres<0||upperBounds==null||charges==null||upperBounds.length==0||upperBounds.length!=charges.length)return -1;
  int previous=-1;long result=-1;
  for(int i=0;i<upperBounds.length;i++){if(upperBounds[i]<=previous||charges[i]<0||charges[i]>100000)return -1;if(result<0&&metres<=upperBounds[i])result=charges[i];previous=upperBounds[i];}
  return result;
 }
 public static long total(long[] charges){if(charges==null)return -1;long n=0;for(long c:charges)n+=c;return n;}
 public static String format(long cents){if(cents<0)return "bilinmiyor";return String.format(Locale.US,"%.2f TL",cents/100.0);}
}
