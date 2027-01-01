import java.util.*;
import javax.microedition.location.*;

/** Posizione e satelliti. Su Symbian Java riceve satelliti e coordinate solo insieme alla prima posizione: prima arrivano letture vuote.
    La lista dei satelliti e' facoltativa nello standard: se manca, conNmea resta falso. Con «Nightfalls GPS» aperto arriva invece da Antenna. */
final class Gps implements LocationListener {
    final Ui ui;private LocationProvider lp;private long uso;private Vector prossimi=new Vector();
    double lat=Double.NaN,lon=Double.NaN,quota=Double.NaN,rotta=Double.NaN;float prec=Float.NaN,vel=Float.NaN;
    long tempo,inizio;int usati=-1,letture;boolean conNmea,acceso;
    /** conAiuto: i satelliti arrivano da «Nightfalls GPS». aiutoFermo: e' installato, ma non e' aperto. */
    boolean conAiuto,aiutoFermo;String errore;
    /** sistema*1000+numero, elevazione, azimut, segnale (-1 se manca). */
    Vector visti=new Vector();
    /** Ultimi punti percorsi, in unita' della mappa. */
    final int[] scia=new int[1200];int passi;
    private double la0=Double.NaN,lo0;
    /** Finche' non c'e' la prima posizione si continua a cercare anche con altre schermate aperte, al massimo per CERCA. */
    private static final long CERCA=1200000;private boolean trovata,fermo;
    boolean assistito,temporaneo;static boolean sessagesimali;
    final Viaggio viaggio=new Viaggio();
    Gps(Ui u){ui=u;}
    /** Da chiamare finche' serve: senza richieste per due minuti il GPS si spegne e risparmia batteria. */
    synchronized void serve(){
        uso=System.currentTimeMillis();if(fermo||acceso||errore!=null)return;
        acceso=true;trovata=false;inizio=uso;usati=-1;letture=0;
        new Thread(){public void run(){avvia();}}.start();
    }
    void riprova(){ferma();errore=null;fermo=false;serve();}
    /** Spento da chi usa l'app: resta spento finche' non lo riaccende. */
    void spegni(){ferma();errore=null;fermo=true;}
    boolean spento(){return fermo;}
    boolean cerca(){return acceso&&!trovata;}
    private boolean opzione(String k){return ui.mem!=null&&ui.mem.leggi(k).equals("1");}
    /** Velocita', direzione e quota arrivano solo se richieste qui. Si parte dalla scelta piu' completa. */
    private LocationProvider scegli()throws LocationException{
        boolean rete=opzione("gpsrete");LocationException guasto=null;
        for(int i=0;i<3;i++)try{
            Criteria c=null;if(i<2||!rete){c=new Criteria();c.setCostAllowed(rete);if(i==0)c.setAltitudeRequired(true);if(i<2)c.setSpeedAndCourseRequired(true);}
            LocationProvider p=LocationProvider.getInstance(c);if(p!=null)return p;
        }catch(LocationException e){guasto=e;}
        if(guasto!=null)throw guasto;return null;
    }
    private static final String ATTIVA="Il GPS del Nokia è disattivato, e da qui non posso riattivarlo. Apri le impostazioni di posizionamento del telefono, attiva «GPS integrato» e torna. Si fa una volta sola.";
    private void avvia(){
        try{
            LocationProvider p=scegli();
            if(p==null){errore=ATTIVA;acceso=false;return;}
            synchronized(this){if(!acceso)return;lp=p;}
            try{Location l=LocationProvider.getLastKnownLocation();if(l!=null&&tempo==0){prendi(l);rotta=Double.NaN;}}catch(Throwable e){}
            p.setLocationListener(this,1,-1,-1);final LocationProvider q=p;
            new Thread(){public void run(){new Antenna().segui(Gps.this,q);}}.start();
        }catch(SecurityException e){errore="Il permesso di usare la posizione è stato negato. Tocca Riprova e consenti.";acceso=false;}
        catch(LocationException e){errore=ATTIVA;acceso=false;}
        catch(Throwable e){errore=T.u("Il GPS non risponde: ",e.toString());acceso=false;}
        ui.repaint();
    }
    synchronized void ferma(){
        LocationProvider p=lp;lp=null;acceso=conAiuto=aiutoFermo=false;visti=new Vector();usati=-1;vel=Float.NaN;
        if(p!=null)try{p.setLocationListener(null,-1,-1,-1);p.reset();}catch(Throwable e){}
    }
    boolean usa(Object p){return acceso&&lp==p;}
    /** Vera se si sa quali satelliti sono in vista. */
    boolean elenco(){return conAiuto||conNmea;}
    synchronized void aiuto(Antenna a,boolean viva,boolean tardi){
        if(!acceso)return;
        if(viva){visti=a.visti;usati=a.stato==2?a.usati:-1;}else if(conAiuto){visti=new Vector();usati=-1;}
        conAiuto=viva;aiutoFermo=!viva&&tardi;if(viva)ui.repaint();
    }
    /** L'app va in secondo piano: si spegne solo se nessuno sta aspettando la posizione. */
    void pausa(){if(acceso&&lp!=null&&!cerca()&&!viaggio.attivo&&!opzione("gpssempre"))ferma();}
    void controlla(){
        if(opzione("gpssempre")||viaggio.attivo)serve();
        long t=System.currentTimeMillis();if(acceso&&lp!=null&&t-uso>(trovata?120000:CERCA))ferma();
        viaggio.conserva(ui.mem,false);
    }
    boolean nota(){return lat==lat;}
    /** Vera se la posizione e' di adesso. */
    boolean valida(){return nota()&&System.currentTimeMillis()-tempo<20000;}
    int secondi(){return (int)((System.currentTimeMillis()-inizio)/1000);}
    /** Da quanto si cerca, in minuti e secondi. */
    String durata(){int s=secondi();return T.u(T.n(s/60),":",T.due(s%60));}
    public void providerStateChanged(LocationProvider p,int s){temporaneo=s==LocationProvider.TEMPORARILY_UNAVAILABLE;ui.repaint();}
    public void locationUpdated(LocationProvider p,Location l){
        if(p!=lp||l==null)return;letture++;
        try{String s=l.getExtraInfo("application/X-jsr179-location-nmea");if(s!=null&&s.length()>0){conNmea=true;if(!conAiuto)leggi(s);}}catch(Throwable e){}
        try{if(l.isValid()){
            prendi(l);assistito=(l.getLocationMethod()&Location.MTA_ASSISTED)!=0;viaggio.passo(lat,lon,prec,vel,tempo);
            if(!trovata){trovata=true;uso=System.currentTimeMillis();if(!(ui.vista() instanceof Satelliti||ui.vista() instanceof Guida)){ui.avvisa(T.u("GPS: posizione trovata",prec==prec?T.u(", precisione ",T.metri(prec)):"","."));ui.bip();}else ui.vibra(150);}
        }}catch(Throwable e){}
        ui.repaint();
    }
    private void prendi(Location l){
        QualifiedCoordinates q=l.getQualifiedCoordinates();if(q==null)return;
        lat=q.getLatitude();lon=q.getLongitude();quota=q.getAltitude();prec=q.getHorizontalAccuracy();
        tempo=l.getTimestamp();if(tempo<=0||tempo>System.currentTimeMillis())tempo=System.currentTimeMillis();
        vel=l.getSpeed();float c=l.getCourse();
        // Da fermi la direzione del GPS e' casuale: vale solo se ci si muove.
        if(la0!=la0){la0=lat;lo0=lon;}
        double d=Mate.distanza(la0,lo0,lat,lon);
        if(d>Math.max(8,prec==prec?prec*.6:8)){rotta=c==c&&vel>.8f?c:Mate.rotta(la0,lo0,lat,lon);la0=lat;lo0=lon;scia();}
        else if(c==c&&vel>1.2f)rotta=c;
        if(passi==0)scia();
    }
    private void scia(){
        if(passi*2>=scia.length){int m=scia.length/4*2;for(int i=0;i<m;i+=2){scia[i]=scia[i*2];scia[i+1]=scia[i*2+1];}passi=m/2;}
        scia[passi*2]=Mate.mx(lon);scia[passi*2+1]=Mate.my(lat);passi++;
    }
    private static int num(String[] v,int i){
        if(i>=v.length)return -1;String s=v[i].trim();int p=s.indexOf('.');if(p>=0)s=s.substring(0,p);
        try{return Integer.parseInt(s);}catch(NumberFormatException e){return -1;}
    }
    private void leggi(String s){
        int p=0;
        while(p<s.length()){
            int a=s.indexOf('$',p);if(a<0)break;int b=s.indexOf('$',a+1);if(b<0)b=s.length();
            String r=s.substring(a+1,b).trim();int z=r.indexOf('*');if(z>=0)r=r.substring(0,z);if(r.length()>6)riga(r);p=b;
        }
    }
    private void riga(String r){
        String tipo=r.substring(0,5);String[] c=T.dividi(r,',');
        if(tipo.endsWith("GGA")){usati=num(c,7);return;}
        if(!tipo.endsWith("GSV"))return;
        int sis=tipo.startsWith("GL")?1000:0;if(num(c,2)==1)prossimi=new Vector();
        for(int i=4;i+3<c.length;i+=4){int id=num(c,i);if(id>=0)prossimi.addElement(new int[]{sis+id,num(c,i+1),num(c,i+2),num(c,i+3)});}
        if(num(c,2)==num(c,1)){
            T.ordina(prossimi,new Confronto(){public boolean prima(Object a,Object b){return ((int[])a)[3]>((int[])b)[3];}});visti=prossimi;
        }
    }
    int agganciati(){if(usati>=0)return Math.min(usati,Math.max(usati,0));int n=0;for(int i=0;i<visti.size();i++)if(((int[])visti.elementAt(i))[3]>0)n++;return n;}
    static String gradi(double v,String piu,String meno){
        if(sessagesimali){long d=(long)(Math.abs(v)*36000+.5);return T.u(T.u(T.n(d/36000),"°",T.due((int)(d/600%60)),"'"),T.u(T.due((int)(d/10%60)),",",T.n(d%10),"\" "),v<0?meno:piu);}
        return T.u(T.dec(Math.abs(v),5)," ",v<0?meno:piu);}
    String coordinate(){return T.u(gradi(lat,"N","S"),", ",gradi(lon,"E","O"));}
}
