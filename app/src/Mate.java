/** Le funzioni che mancano a CLDC 1.1, e i conti sulla Terra. */
final class Mate {
    static double atan(double x){
        if(x<0)return -atan(-x);
        if(x>1)return Math.PI/2-atan(1/x);
        if(x>.2679491924311227)return Math.PI/6+atan((x*1.7320508075688772-1)/(1.7320508075688772+x));
        double q=x*x;return x*(1-q*(1/3.-q*(1/5.-q*(1/7.-q*(1/9.-q*(1/11.-q*(1/13.-q/15.)))))));
    }
    static double atan2(double y,double x){
        if(x>0)return atan(y/x);
        if(x<0)return y>=0?atan(y/x)+Math.PI:atan(y/x)-Math.PI;
        return y>0?Math.PI/2:y<0?-Math.PI/2:0;
    }
    static double asin(double x){if(x>=1)return Math.PI/2;if(x<=-1)return -Math.PI/2;return atan(x/Math.sqrt(1-x*x));}
    static double acos(double x){return Math.PI/2-asin(x);}
    static double log(double x){
        if(x<=0)return Double.NaN;int k=0;
        while(x>1.5){x/=2;k++;}while(x<.75){x*=2;k--;}
        double y=(x-1)/(x+1),q=y*y,s=0,p=y;for(int i=1;i<24;i+=2){s+=p/i;p*=q;}
        return 2*s+k*.6931471805599453;
    }
    static double exp(double x){int k=0;while(Math.abs(x)>.5){x/=2;k++;}double s=1,t=1;for(int i=1;i<16;i++){t*=x/i;s+=t;}while(k-->0)s*=s;return s;}
    // Mercatore: il mondo intero misura 2^30 unita'.
    static final double MONDO=1073741824.0;
    static int mx(double lon){return (int)((lon+180)/360*MONDO);}
    static int my(double lat){double f=Math.toRadians(lat);return (int)((1-log(Math.tan(f)+1/Math.cos(f))/Math.PI)/2*MONDO);}
    static double lon(int x){return x/MONDO*360-180;}
    static double lat(int y){double e=exp(Math.PI*(1-2*y/MONDO));return Math.toDegrees(2*atan(e)-Math.PI/2);}
    static double distanza(double la,double lo,double lb,double lp){
        double a=Math.toRadians(la),b=Math.toRadians(lb),s=Math.sin((b-a)/2),t=Math.sin(Math.toRadians(lp-lo)/2),h=s*s+Math.cos(a)*Math.cos(b)*t*t;
        return 2*6371008.8*asin(Math.sqrt(Math.min(1,h)));
    }
    static double rotta(double la,double lo,double lb,double lp){
        double a=Math.toRadians(la),b=Math.toRadians(lb),d=Math.toRadians(lp-lo);
        double r=Math.toDegrees(atan2(Math.sin(d)*Math.cos(b),Math.cos(a)*Math.sin(b)-Math.sin(a)*Math.cos(b)*Math.cos(d)));return r<0?r+360:r;
    }
    static final String[] VENTI={"nord","nord-est","est","sud-est","sud","sud-ovest","ovest","nord-ovest"};
    static String vento(double r){return VENTI[((int)((r+22.5)/45))%8];}
}
