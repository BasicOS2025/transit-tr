package org.transittr;
import java.util.Locale;
/** Stable numeric release versions only; no downgrade, no prerelease. */
public final class UpdateVersion {
 public static String releaseVersion(String tag){if(tag==null)return "";return tag.replaceFirst("(?i)-android$","");}
 public static int[] parse(String raw){if(raw==null||!raw.matches("[vV]?[0-9]{1,6}(\\.[0-9]{1,6}){1,2}"))return null;String[] p=raw.replaceFirst("^[vV]","").split("\\.");int[] v=new int[3];for(int i=0;i<p.length;i++)v[i]=Integer.parseInt(p[i]);return v;}
 public static int compare(String a,String b){int[] x=parse(a),y=parse(b);if(x==null||y==null)return 0;for(int i=0;i<3;i++)if(x[i]!=y[i])return x[i]<y[i]?-1:1;return 0;}
 public static int rank(String name,String version,int sdk){int[] v=parse(version);if(v==null||name==null)return 0;String n=name.toLowerCase(Locale.US);java.util.regex.Matcher m=java.util.regex.Pattern.compile("^transit-?tr-v([0-9]{1,6}(?:\\.[0-9]{1,6}){1,2})-(legacy|android22|modern|android6(?:-plus)?|android12plus)\\.apk$").matcher(n);if(!m.matches()||compare(m.group(1),version)!=0)return 0;String type=m.group(2);if(type.equals("android12plus"))return sdk>=31?3:0;if(type.equals("modern")||type.startsWith("android6"))return sdk>=23?2:0;return sdk>=8?1:0;}
}
