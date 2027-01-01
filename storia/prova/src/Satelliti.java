import java.util.Vector;
import javax.microedition.location.*;

/** Legge la posizione e, se il telefono la concede, la lista dei satelliti in formato NMEA.
 *  Il rapporto non contiene mai le coordinate. */
final class Satelliti implements LocationListener {
    static final String NMEA="application/X-jsr179-location-nmea";
    final Schermo ui;
    volatile LocationProvider lp;
    long inizio,primaPos=-1,primoNmea=-1;
    int letture,valide,stato=-1,usati=-1,maxVisti;float precisione=Float.NaN;
    boolean conNmea;String errore,altro="";
    /** Per ogni satellite: sistema*1000+numero, elevazione, azimut, segnale (-1 se manca). */
    Vector visti=new Vector(),prossimi=new Vector();
    Vector tipi=new Vector();String gsv="";
    Satelliti(Schermo s){ui=s;}
    void avvia(){
        stop();inizio=System.currentTimeMillis();primaPos=primoNmea=-1;letture=valide=0;usati=-1;maxVisti=0;stato=-1;
        precisione=Float.NaN;conNmea=false;errore=null;altro="";gsv="";visti=new Vector();prossimi=new Vector();tipi=new Vector();
        try{
            Criteria c=new Criteria();c.setCostAllowed(false);
            LocationProvider p=LocationProvider.getInstance(c);
            if(p==null){errore="Nessun GPS disponibile. Attiva solo «GPS integrato» nelle impostazioni di posizione.";return;}
            lp=p;stato=p.getState();
            p.setLocationListener(this,1,-1,-1);
        }catch(SecurityException e){errore="Permesso di posizione negato.";}
        catch(Throwable e){errore=Testo.u("Errore GPS: ",e.toString());}
    }
    void stop(){
        LocationProvider p=lp;lp=null;
        if(p!=null)try{p.setLocationListener(null,-1,-1,-1);p.reset();}catch(Throwable e){}
    }
    int secondi(){return (int)((System.currentTimeMillis()-inizio)/1000);}
    public void providerStateChanged(LocationProvider p,int s){stato=s;ui.repaint();}
    public void locationUpdated(LocationProvider p,Location l){
        if(p!=lp||l==null)return;
        letture++;
        try{
            if(l.isValid()){
                valide++;if(primaPos<0)primaPos=secondi();
                QualifiedCoordinates q=l.getQualifiedCoordinates();if(q!=null)precisione=q.getHorizontalAccuracy();
            }
            String s=l.getExtraInfo(NMEA);
            if(s!=null&&s.length()>0){conNmea=true;if(primoNmea<0)primoNmea=secondi();leggi(s);}
            if(altro.length()==0){String t=l.getExtraInfo("text/plain");if(t!=null&&t.length()>0)altro=Testo.u("testo ",Testo.n(t.length()));}
        }catch(Throwable e){altro=Testo.u("errore ",e.toString());}
        ui.repaint();
    }
    static Vector campi(String r){
        Vector v=new Vector();int p=0;
        for(int i=0;i<=r.length();i++)if(i==r.length()||r.charAt(i)==','||r.charAt(i)=='*'){
            v.addElement(r.substring(p,i));p=i+1;if(i<r.length()&&r.charAt(i)=='*')break;
        }
        return v;
    }
    static int num(Vector v,int i){
        if(i>=v.size())return -1;String s=((String)v.elementAt(i)).trim();
        int p=s.indexOf('.');if(p>=0)s=s.substring(0,p);
        try{return Integer.parseInt(s);}catch(NumberFormatException e){return -1;}
    }
    synchronized void leggi(String s){
        int p=0;
        while(p<s.length()){
            int a=s.indexOf('$',p);if(a<0)break;
            int b=s.indexOf('$',a+1);if(b<0)b=s.length();
            riga(s.substring(a+1,b).trim());p=b;
        }
    }
    void riga(String r){
        if(r.length()<6)return;
        String tipo=r.substring(0,5);if(!tipi.contains(tipo)&&tipi.size()<12)tipi.addElement(tipo);
        Vector c=campi(r);
        if(tipo.endsWith("GGA")){usati=num(c,7);return;}
        if(!tipo.endsWith("GSV"))return;
        if(gsv.length()==0)gsv=r;
        int sis=tipo.startsWith("GL")?1000:0,quanti=num(c,1),questo=num(c,2);
        if(questo==1)prossimi=new Vector();
        for(int i=4;i+3<c.size();i+=4){
            int id=num(c,i);if(id<0)continue;
            prossimi.addElement(new int[]{sis+id,num(c,i+1),num(c,i+2),num(c,i+3)});
        }
        if(questo==quanti){visti=prossimi;maxVisti=Math.max(maxVisti,visti.size());}
    }
    Vector rapporto(){
        Vector r=new Vector();
        if(errore!=null){r.addElement(errore);return r;}
        r.addElement(new StringBuffer("GPS letture ").append(letture).append(" valide ").append(valide).append(" in ").append(secondi()).append(" s  stato ").append(stato).toString());
        r.addElement(new StringBuffer("Prima posizione ").append(primaPos<0?"no":Testo.u(Testo.n(primaPos)," s")).append("  precisione ").append(Float.isNaN(precisione)?"no":Testo.u(Testo.n((long)precisione)," m")).toString());
        r.addElement(new StringBuffer("Dati satelliti ").append(conNmea?Testo.u("SI dopo ",Testo.u(Testo.n(primoNmea)," s")):"NO").append("  visti ").append(maxVisti).append(" usati ").append(usati<0?"?":Testo.n(usati)).toString());
        StringBuffer t=new StringBuffer("NMEA");for(int i=0;i<tipi.size();i++)t.append(' ').append((String)tipi.elementAt(i));
        if(tipi.size()==0)t.append(" nessuno");if(altro.length()>0)t.append("  ").append(altro);r.addElement(t.toString());
        if(gsv.length()>0)r.addElement(gsv.length()>40?gsv.substring(0,40):gsv);
        return r;
    }
}
