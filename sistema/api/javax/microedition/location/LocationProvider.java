package javax.microedition.location;
import javax.microedition.sistema.Nativo;
import org.teavm.interop.Address;
/** Legge le frasi NMEA dal ricevitore GPS. A differenza di Symbian passa i satelliti anche prima della posizione. */
public abstract class LocationProvider {
    public static final int AVAILABLE=1,TEMPORARILY_UNAVAILABLE=2,OUT_OF_SERVICE=3;static Location ultima;
    public static LocationProvider getInstance(Criteria c)throws LocationException{return Nmea.unico;}
    public static Location getLastKnownLocation(){return ultima;}
    public abstract int getState();public abstract void setLocationListener(LocationListener l,int i,int t,int m);public abstract Location getLocation(int t)throws LocationException,InterruptedException;public abstract void reset();
}
final class Nmea extends LocationProvider implements Runnable {
    static final Nmea unico=new Nmea();
    private LocationListener chi;private Thread giro;private final StringBuffer riga=new StringBuffer(),giri=new StringBuffer();private Location l=new Location();private String epoca="";
    public int getState(){return AVAILABLE;} public Location getLocation(int t){return ultima;} public void reset(){}
    public synchronized void setLocationListener(LocationListener x,int i,int t,int m){chi=x;if(x!=null&&giro==null){giro=new Thread(this);giro.start();}}
    public void run(){
        byte[] b=new byte[512];
        while(true)try{
            synchronized(this){if(chi==null){giro=null;return;}}
            int n=Nativo.gps(Address.ofData(b),b.length);
            for(int i=0;i<n;i++){char c=(char)(b[i]&255);if(c=='$')riga.setLength(0);if(c=='\n'){String s=riga.toString().trim();riga.setLength(0);if(buona(s))frase(s);}else if(riga.length()<120)riga.append(c);}
            if(n<=0)Thread.sleep(80);
        }catch(InterruptedException e){}catch(RuntimeException e){Nativo.registra("gps: "+e);}
    }
    static boolean buona(String s){int z=s.lastIndexOf('*');if(!s.startsWith("$")||z<0||z+3>s.length())return false;int k=0;for(int i=1;i<z;i++)k^=s.charAt(i);try{return k==Integer.parseInt(s.substring(z+1,z+3),16);}catch(NumberFormatException e){return false;}}
    private static String[] campi(String s){java.util.Vector v=new java.util.Vector();int p=0;for(int i=0;i<=s.length();i++)if(i==s.length()||s.charAt(i)==','){v.addElement(s.substring(p,i));p=i+1;}String[] r=new String[v.size()];v.copyInto(r);return r;}
    private static double num(String s){try{return s.length()==0?Double.NaN:Double.parseDouble(s);}catch(NumberFormatException e){return Double.NaN;}}
    private static double angolo(String s,String v){double d=num(s);int g=(int)(d/100);d=g+(d-g*100)/60;return v.equals("S")||v.equals("W")?-d:d;}
    /** Un secondo di frasi comincia quando cambia l'ora di GGA o RMC. */
    private void frase(String s){
        String[] c=campi(s.substring(1,s.lastIndexOf('*')));String t=c[0].length()==5?c[0].substring(2):"";
        if((t.equals("GGA")||t.equals("RMC"))&&!c[1].equals(epoca)){if(epoca.length()>0)manda();epoca=c[1];}
        giri.append(s).append("\r\n");if(giri.length()>4000)giri.setLength(0);
        if(t.equals("GGA")&&c.length>9&&num(c[6])>0){double hdop=num(c[8]);l.q=new QualifiedCoordinates(angolo(c[2],c[3]),angolo(c[4],c[5]),(float)num(c[9]),(float)((hdop==hdop?hdop:4)*5));}
        else if(t.equals("RMC")&&c.length>8&&c[2].equals("A")){l.vel=(float)(num(c[7])*.514444);l.rotta=(float)num(c[8]);}
    }
    private void manda(){Location x=l;l=new Location();x.nmea=giri.toString();giri.setLength(0);x.quando=System.currentTimeMillis();if(x.q!=null)ultima=x;LocationListener y=chi;if(y!=null)y.locationUpdated(this,x);}
}
