import java.util.*;

/** Sole e Luna, con formule semplici: errore di uno o due minuti. */
final class Cielo {
    private static double rad(double g){return Math.toRadians(g);}
    private static double giro(double g){g%=360;return g<0?g+360:g;}
    private static double g(long t){return t/86400000.0+2440587.5-2451545.0;}
    /** ascensione retta e declinazione del Sole, in gradi. */
    private static double[] sole(double n){
        double l=280.460+.9856474*n,m=rad(357.528+.9856003*n),e=rad(l+1.915*Math.sin(m)+.020*Math.sin(2*m)),o=rad(23.439-.0000004*n);
        return new double[]{giro(Math.toDegrees(Mate.atan2(Math.cos(o)*Math.sin(e),Math.cos(e)))),Math.toDegrees(Mate.asin(Math.sin(o)*Math.sin(e)))};
    }
    /** altezza e direzione da nord. */
    static double[] dove(long t,double lat,double lon){
        double n=g(t);double[] s=sole(n);double h=rad(giro(280.46061837+360.98564736629*n+lon-s[0])),d=rad(s[1]),f=rad(lat);
        double a=Mate.asin(Math.sin(f)*Math.sin(d)+Math.cos(f)*Math.cos(d)*Math.cos(h));
        return new double[]{Math.toDegrees(a),giro(Math.toDegrees(Mate.atan2(-Math.sin(h),Math.tan(d)*Math.cos(f)-Math.sin(f)*Math.cos(h))))};
    }
    /** Alba, mezzogiorno solare e tramonto del giorno locale di t; -1 se il Sole non sorge o non tramonta. altezza: -0,833 o -6 per il crepuscolo. */
    static long[] giorno(long t,double lat,double lon,double altezza){
        Calendar c=Calendar.getInstance();c.setTime(new Date(t));c.set(Calendar.HOUR_OF_DAY,12);c.set(Calendar.MINUTE,0);c.set(Calendar.SECOND,0);c.set(Calendar.MILLISECOND,0);long m=c.getTime().getTime();
        for(int i=0;i<3;i++){double n=g(m),h=giro(280.46061837+360.98564736629*n+lon-sole(n)[0]);if(h>180)h-=360;m-=(long)(h/360.98564736629*86400000);}
        long[] r={-1,m,-1};
        for(int k=-1;k<2;k+=2){
            long x=m;boolean ok=true;
            for(int i=0;i<4&&ok;i++){double d=rad(sole(g(x))[1]),f=rad(lat),q=(Math.sin(rad(altezza))-Math.sin(f)*Math.sin(d))/(Math.cos(f)*Math.cos(d));if(q<-1||q>1)ok=false;else x=m+(long)(k*Math.toDegrees(Mate.acos(q))/360.98564736629*86400000);}
            if(ok)r[k<0?0:2]=x;
        }
        return r;
    }
    /** Distanza in gradi fra Luna e Sole: 0 nuova, 180 piena. */
    static double luna(long t){
        double n=g(t),l=218.316+13.176396*n,m=rad(134.963+13.064993*n),d=rad(297.850+12.190749*n),s=rad(357.529+.98560028*n),f=rad(93.272+13.229350*n);
        double lo=l+6.289*Math.sin(m)+1.274*Math.sin(2*d-m)+.658*Math.sin(2*d)+.214*Math.sin(2*m)-.186*Math.sin(s)-.114*Math.sin(2*f);
        double so=280.460+.9856474*n+1.915*Math.sin(s)+.020*Math.sin(2*s);return giro(lo-so);
    }
    static int illuminata(double f){return (int)((1-Math.cos(rad(f)))*50+.5);}
    static String fase(double f){
        if(f<7||f>353)return "Luna nuova";if(f<83)return "Luna crescente";if(f<97)return "Primo quarto";if(f<173)return "Gibbosa crescente";
        if(f<187)return "Luna piena";if(f<263)return "Gibbosa calante";if(f<277)return "Ultimo quarto";return "Luna calante";
    }
    /** Il prossimo momento in cui la fase vale f. */
    static long prossima(long t,double f){double a=giro(f-luna(t));if(a<1)a+=360;long x=t+(long)(a/360*29.530588*86400000);for(int i=0;i<4;i++){double e=giro(f-luna(x));if(e>180)e-=360;x+=(long)(e/360*29.530588*86400000);}return x;}
}
