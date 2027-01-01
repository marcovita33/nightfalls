import java.util.*;
import javax.microedition.lcdui.*;

interface Sintonia{void apri()throws Exception;int minima();int massima();int cerca(int da)throws Exception;int vai(int f);int segnale();String nome();boolean volume(int p);void chiudi();}

/** Radio FM: giro di tutta la banda, ripetuto finche' trova. Il sintonizzatore arriva dal programma nativo (RadioNativa) o, dove c'e', da Java (RadioFm). Se mancano tutti e due resta l'elenco scritto a mano. */
final class Radio extends Elenco implements Runnable {
    private static Sintonia s;private static boolean negata;
    private volatile boolean cerca,occupata;private int qui,giri;private static int volume=50;private String stato="";
    Radio(){nome="Radio FM";}
    int alta(){return 68;} int cima(){return Ui.TESTA+(negata?0:124);}
    static boolean provata(){return s!=null||negata;} static boolean c(){return s!=null;}
    static String mhz(int f){return T.dec(f/10000.,1);}
    void riempi(){
        righe.removeAllElements();String t=u.mem.leggi("radio");if(t.length()>0){String[] a=T.dividi(t,'\n');for(int i=0;i<a.length;i++){int p=a[i].indexOf(' ');int f=Integer.parseInt(a[i].substring(0,p));metti(I.RADIO,T.u(mhz(f)," MHz"),a[i].substring(p+1),new Integer(f));if(f==qui&&!cerca)((Riga)righe.lastElement()).destra="In ascolto";}}
        if(negata){metti(I.TEL,"Usa la radio del Nokia","Cerca da sola tutte le stazioni: leggi come","guida");}
        piede=negata?new String[]{"+ Segna stazione"}:cerca?new String[]{"Ferma"}:qui>0?new String[]{"Cerca","+ Segna","Spegni"}:new String[]{"Cerca tutte","+ Segna"};
        vuoto=cerca?"Ascolto la banda...":"Collega gli auricolari: fanno da antenna. Poi tocca Cerca tutte.";
    }
    void aperta(){super.aperta();if(s==null&&!negata&&!occupata)apri(false);}
    private void apri(final boolean poi){
        occupata=true;stato="Accendo la radio...";new Thread(){public void run(){
            Sintonia k=null;try{k=trova();s=k;stato="Pronta";qui=0;}
            catch(IllegalStateException e){stato=e.getMessage();}catch(SecurityException e){stato="Permesso negato. Esci e riprova.";}catch(Throwable e){negata=true;}
            occupata=false;riempi();if(poi&&s!=null)parti();u.repaint();
        }}.start();
    }
    private Sintonia trova()throws Exception{
        RadioNativa n=new RadioNativa(u.disco);
        try{n.apri();return n;}catch(IllegalStateException e){n.chiudi();throw e;}catch(SecurityException e){throw e;}catch(Exception e){n.chiudi();}
        Sintonia k=(Sintonia)Class.forName("RadioFm").newInstance();k.apri();return k;
    }
    private void parti(){cerca=true;occupata=true;riempi();new Thread(this).start();}
    boolean vivo(){return cerca;}
    void chiusa(){cerca=false;final Sintonia k=s;if(k!=null&&qui==0){s=null;new Thread(){public void run(){k.chiudi();}}.start();}}
    static void spegni(){if(s!=null){s.chiudi();s=null;}}
    void disegna(Graphics c){
        super.disegna(c);if(negata)return;int W=u.W;c.setColor(0);c.fillRect(0,Ui.TESTA,W,124);
        u.num.scrivi(c,qui>0?mhz(qui):"--,-",T.LIME,16,66);boolean v=s!=null&&qui>0&&!cerca;u.t.scrivi(c,cerca?T.u("Giro ",T.n(giri),", cerco..."):v?u.t.taglia(stato,W-262):stato,T.GRIGIO,v?122:190,v?76:92);
        if(v)for(int i=0;i<2;i++){int x=W-132+i*62;c.setColor(Ui.BORDO);c.drawRect(x,Ui.TESTA+8,54,40);u.t.centro(c,i==0?"-":"+",T.BIANCO,x,Ui.TESTA+16,54);}
        c.setColor(Ui.BORDO);c.fillRect(16,150,W-32,4);if(qui>0){int x=16+(int)((long)(Math.max(875000,Math.min(1080000,qui))-875000)*(W-32)/205000);c.setColor(Ui.LIME);c.fillRect(x-3,140,6,24);}
        for(int i=0;i<righe.size();i++){Object o=((Riga)righe.elementAt(i)).dato;if(o instanceof Integer){int x=16+(int)((long)(((Integer)o).intValue()-875000)*(W-32)/205000);c.setColor(Ui.BIANCO);c.fillRect(x-1,147,3,10);}}
        c.setColor(Ui.BORDO);c.fillRect(0,Ui.TESTA+123,W,1);
    }
    /** Trova la stazione dopo, senza mai fermarsi sulla stessa. Ogni giro completo si ripete finche' non ne ha trovata almeno una. */
    public void run(){
        int trovate=0;giri=0;
        try{
            int min=s.minima(),max=s.massima();
            while(cerca&&trovate==0&&giri<20){
                giri++;int f=min;
                while(cerca&&f<max){
                    int k=s.cerca(f);if(k<=f&&!(f==min&&k==min&&trovate==0))break;if(k>max)break;qui=k;u.repaint();
                    // Il nome arriva a pezzi con il segnale: si aspetta poco, poi si va avanti.
                    String n="";for(int i=0;i<6&&cerca&&n.length()==0;i++){Thread.sleep(300);n=s.nome();}
                    int q=s.segnale();segna(k,n.length()>0?n:q>=0?T.u("segnale ",T.n(q),"%"):"");trovate++;riempi();u.repaint();f=k+1000;
                }
                if(trovate==0)Thread.sleep(1000);
            }
            stato=trovate==0?cerca?"Niente. Cambia posto":"Fermata":T.u(T.n(trovate),trovate==1?" stazione":" stazioni");
        }catch(Throwable e){stato="Ricerca interrotta";}
        cerca=false;occupata=false;if(trovate==0)qui=0;riempi();u.repaint();if(trovate>0)u.avvisa("Giro finito. Tocca una stazione per ascoltarla.");
    }
    /** Una stazione gia' segnata a mano tiene il suo nome. */
    private void segna(int f,String n){
        Vector v=new Vector();String t=u.mem.leggi("radio");boolean c=false;if(t.length()>0){String[] a=T.dividi(t,'\n');for(int i=0;i<a.length;i++){int g=Integer.parseInt(a[i].substring(0,a[i].indexOf(' ')));if(Math.abs(g-f)<500){c=true;if(n.length()>0&&(a[i].indexOf("segnale")>0||a[i].endsWith(" ")))a[i]=T.u(T.n(g)," ",n);}v.addElement(a[i]);}}
        if(!c)v.addElement(T.u(T.n(f)," ",n));scrivi(v);
    }
    private void scrivi(Vector v){
        T.ordina(v,new Confronto(){public boolean prima(Object a,Object b){return num((String)a)<num((String)b);}private int num(String s){return Integer.parseInt(s.substring(0,s.indexOf(' ')));}});
        StringBuffer b=new StringBuffer();for(int i=0;i<v.size();i++){if(i>0)b.append('\n');b.append((String)v.elementAt(i));}u.mem.scrivi("radio",b.toString());
    }
    void tocco(int x,int y){
        if(s==null||qui==0||cerca||x<u.W-136||y<Ui.TESTA||y>Ui.TESTA+56){super.tocco(x,y);return;}
        volume=Math.max(0,Math.min(100,volume+(x<u.W-74?-10:10)));stato=T.u("Volume ",T.n(volume),"%");final int v=volume;final Sintonia k=s;if(!occupata){occupata=true;new Thread(){public void run(){try{if(!k.volume(v))stato="Usa i tasti del volume";}catch(Throwable e){}occupata=false;u.repaint();}}.start();}
    }
    void scegli(Riga r){
        if(r.dato instanceof String){u.apri(new GuidaRadio());return;}
        final int f=((Integer)r.dato).intValue();if(s==null){u.avvisa(T.u("Apri la radio del Nokia e vai su ",mhz(f)," MHz."));return;}
        if(cerca||occupata)return;occupata=true;new Thread(){public void run(){try{int k=s.vai(f);qui=k>0?k:0;stato=k>0?"In ascolto":"Non risponde";}catch(Throwable e){stato="Non risponde";}occupata=false;riempi();u.repaint();}}.start();
    }
    boolean premuto(int x,int y){
        int i=(y-cima()+scorri)/alta();if(y<cima()||y>=fondo()||i<0||i>=righe.size())return false;final Object o=((Riga)righe.elementAt(i)).dato;if(!(o instanceof Integer))return false;
        u.apri(new Conferma("Togli",T.u("Tolgo ",mhz(((Integer)o).intValue())," MHz dall'elenco?"),"Togli"){void fai(){Vector v=new Vector();String[] a=T.dividi(u.mem.leggi("radio"),'\n');for(int j=0;j<a.length;j++)if(!a[j].startsWith(T.u(((Integer)o).toString()," ")))v.addElement(a[j]);scrivi(v);u.vista().aperta();}});return true;
    }
    void premi(int i){
        if(i==2){qui=0;stato="Spenta";final Sintonia k=s;s=null;riempi();if(k!=null)new Thread(){public void run(){k.chiudi();}}.start();return;}
        if(i==0&&!negata){
            if(cerca){cerca=false;return;}if(occupata)return;if(s==null){apri(true);return;}parti();return;
        }
        u.apri(new Numero("Frequenza","MHz, per esempio 89,7"){
            boolean vale(String s){double v=Calc.numero(s);if(v>=87.5&&v<=108)return true;u.avvisa("La banda FM va da 87,5 a 108 MHz.");return false;}
            void fatto(String s){final int f=(int)(Calc.numero(s)*10+.5)*1000;u.apri(new Tastiera("Che stazione è?","","Salva",false){void fatto(String n){segna(f,n);u.vista().aperta();}});}
        });
    }
}
final class GuidaRadio extends Pagina {
    GuidaRadio(){nome="Radio del Nokia";}
    void aperta(){
        if(blocchi.size()>0)return;metti(new Blocco(Blocco.TITOLO,"La radio non risponde a Nightfalls"));testo("Per comandarla da qui serve il programma Nightfalls GPS, dalla versione 1.1. Installalo e apri Nightfalls dalla sua icona, poi torna su Radio. Se non risponde lo stesso, la radio del Nokia fa il giro di tutta la banda da sola:");
        testo("1. Collega gli auricolari: fanno da antenna.\n2. Apri Radio nel menu del telefono, nella cartella della musica.\n3. Scegli la ricerca automatica e salva le stazioni trovate.\n4. Torna qui e segna quelle che danno notizie.");
        metti(new Blocco(Blocco.GRIGIO,"Se non trova niente, cambia posto: vicino a una finestra o in alto. In un blackout riprova ogni ora."));Categoria[] c=u.man.categorie;for(int i=0;i<c.length;i++)if(c[i].id.equals("radio"))metti(new Blocco(Blocco.LINK,I.MANUALI,c[i].titolo,"Manuale",c[i]));
    }
    void tocca(Blocco b){if(b.dato instanceof Categoria)u.apri(new Capitolo((Categoria)b.dato));}
}
