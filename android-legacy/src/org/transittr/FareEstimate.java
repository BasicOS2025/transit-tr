package org.transittr;
import java.util.Locale;
/** Explicit user-set, per-boarding cost scenario; not a provider fare or actual charge. */
public final class FareEstimate {
 private FareEstimate(){}
 public static long cents(long perBoarding,int boardings){if(perBoarding<0||perBoarding>100000||boardings<1||boardings>40)return -1;return perBoarding*boardings;}
 public static String format(long cents){if(cents<0)return "bilinmiyor";return String.format(Locale.US,"%.2f TL",cents/100.0);}
}
