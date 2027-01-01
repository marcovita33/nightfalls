import java.util.*;
import javax.microedition.io.PushRegistry;
import javax.microedition.lcdui.*;

final class Sveglia{long quando;int ogni;String testo;Sveglia(long q,int o,String s){quando=q;ogni=o;testo=s;}}
/**
 * Le sveglie. Ad app aperta suonano da qui; ad app chiusa si chiede al telefono di riaprirla all'ora della prima (PushRegistry, una sola per app).
 * Restano nelle opzioni, una per riga: quando;ogni quanti minuti;testo.
 */
final class Sveglie extends Elenco {
    static final String TIMER="Il timer è finito.";
    private static final Vector lista=new Vector();private static long chiesta;static int esito;// 0 da provare, 1 accettata, -1 rifiutata
    static void carica(Ui u){
        String[] r=T.dividi(u.mem.leggi("sveglie"),'\n');
        for(int i=0;i<r.length;i++)try{int a=r[i].indexOf(';'),b=r[i].indexOf(';',a+1);if(a>0)lista.addElement(new Sveglia(Long.parseLong(r[i].substring(0,a)),Integer.parseInt(r[i].substring(a+1,b)),r[i].substring(b+1)));}catch(RuntimeException e){}
        for(int i=0;i<lista.size();i++){Sveglia s=(Sveglia)lista.elementAt(i);if(s.testo.equals(TIMER))Tempo.sveglia=s.quando;}
        prossima(u);
    }
    static void metti(Ui u,long q,int ogni,String s){synchronized(lista){lista.addElement(new Sveglia(q,ogni,s));salva(u);}}
    static void togli(Ui u,String s){synchronized(lista){for(int i=lista.size()-1;i>=0;i--)if(((Sveglia)lista.elementAt(i)).testo.equals(s))lista.removeElementAt(i);salva(u);}}
    private static void salva(Ui u){
        T.ordina(lista,new Confronto(){public boolean prima(Object a,Object b){return ((Sveglia)a).quando<((Sveglia)b).quando;}});
        StringBuffer b=new StringBuffer();for(int i=0;i<lista.size();i++){Sveglia s=(Sveglia)lista.elementAt(i);b.append(s.quando).append(';').append(s.ogni).append(';').append(s.testo.replace('\n',' ')).append('\n');}
        u.mem.scrivi("sveglie",b.toString());prossima(u);
    }
    /** Il telefono puo' chiedere il permesso: non si aspetta mai la risposta sul filo dello schermo. */
    private static void prossima(final Ui u){
        final long q=lista.size()==0?0:((Sveglia)lista.elementAt(0)).quando;if(q==chiesta||q>0&&q<=System.currentTimeMillis())return;chiesta=q;
        new Thread(){public void run(){try{PushRegistry.registerAlarm("Nightfalls",q);esito=1;}catch(Throwable e){esito=-1;}}}.start();
    }
    /** La prossima volta che suona una sveglia ripetuta: salta quelle passate ad app chiusa. */
    static long dopo(long q,int ogni,long t){if(ogni==1440){Calendar k=Calendar.getInstance();k.setTime(new Date(q));return alle(k.get(Calendar.HOUR_OF_DAY)*60+k.get(Calendar.MINUTE),t);}long p=ogni*60000L;return q+((t-q)/p+1)*p;}
    /** Chiamata due volte al secondo. */
    static void controlla(Ui u){
        Sveglia s;long t=System.currentTimeMillis();
        synchronized(lista){
            if(lista.size()==0||(s=(Sveglia)lista.elementAt(0)).quando>t)return;
            lista.removeElementAt(0);if(s.testo.equals(TIMER))Tempo.sveglia=0;boolean tardi=t-s.quando>1800000L;long era=s.quando;
            if(s.ogni>0)lista.addElement(new Sveglia(dopo(s.quando,s.ogni,t),s.ogni,s.testo));chiesta=0;salva(u);
            if(tardi){u.avvisa(T.u(T.u("Mentre l'app era chiusa, ",T.quando(era).toLowerCase()),": ",s.testo));return;}
        }
        if(u.vista() instanceof Guida){u.avvisa(s.testo);u.vibra(800);u.nota(88,500);}else u.apri(new Suona(s.testo));
    }
    // ---- elenco
    Sveglie(){nome="Sveglie";piede=new String[]{"Fra...","Alle...","Ogni dì"};forte=1;}
    void riempi(){
        vuoto="Suonano anche con Nightfalls in un'altra schermata. Se l'app è chiusa, chiedo al Nokia di riaprirla: può domandarti il permesso.";righe.removeAllElements();
        for(int i=0;i<lista.size();i++){Sveglia s=(Sveglia)lista.elementAt(i);Riga r=new Riga(I.TEMPO,s.testo,s.ogni>0?"Ogni giorno":T.data(s.quando,true),s);r.destra=T.ora(s.quando);righe.addElement(r);}
        if(esito<0&&lista.size()>0)metti(I.TEL,"Tieni aperta l'app","Il telefono non la riapre da solo",null);
    }
    void scegli(Riga r){final Sveglia s=(Sveglia)r.dato;if(s==null)return;u.apri(new Conferma("Sveglia",T.u(T.ora(s.quando)," ",s.testo),"Elimina"){void fai(){lista.removeElement(s);if(s.testo.equals(TIMER))Tempo.sveglia=0;salva(u);riempi();}});}
    /** «730» e «0730» sono le 7:30, «7» le 7. -1 se non e' un'ora. */
    static int minuti(String s){int n;try{n=Integer.parseInt(s);}catch(NumberFormatException e){return -1;}int h=s.length()<3?n:n/100,m=s.length()<3?0:n%100;return s.length()>4||h>23||m>59?-1:h*60+m;}
    /** Il prossimo momento in cui l'orologio segna quei minuti. */
    static long alle(int m,long t){
        Calendar k=Calendar.getInstance();k.setTime(new Date(t));long q=ora(k,m);if(q>t)return q;
        // Domani si cerca da mezzogiorno: nei giorni in cui cambia l'ora legale non durano tutti 24 ore.
        k.setTime(new Date(ora(k,720)+86400000L));return ora(k,m);
    }
    private static long ora(Calendar k,int m){k.set(Calendar.HOUR_OF_DAY,m/60);k.set(Calendar.MINUTE,m%60);k.set(Calendar.SECOND,0);k.set(Calendar.MILLISECOND,0);return k.getTime().getTime();}
    void premi(final int i){
        u.apri(new Numero(i==0?"Fra quanti minuti?":"A che ora?",i==0?"60 = un'ora, 480 = otto ore":"Esempio: 0730 per le 7:30"){
            {virgola=false;max=4;}
            String mostra(String s){return i==0||s.length()<3?s:T.u(s.substring(0,s.length()-2),":",s.substring(s.length()-2));}
            boolean vale(String s){if(i==0?s.length()>0&&Integer.parseInt(s)>0:minuti(s)>=0)return true;u.avvisa(i==0?"Scrivi i minuti.":"Ora non valida.");return false;}
            void fatto(String s){final long q=i==0?System.currentTimeMillis()+Integer.parseInt(s)*60000L:alle(minuti(s),System.currentTimeMillis());
                u.apri(new Tastiera("Che cosa ti ricordo?","","OK",false){void fatto(String k){metti(u,q,i==2?1440:0,k.trim().length()==0?"Sveglia":k.trim());u.vista().aperta();u.avvisa(T.u("Suona alle ",T.ora(q),"."));}});}
        });
    }
}
/** A tutto schermo, suona e vibra finche' si tocca, al massimo 3 minuti. */
final class Suona extends Vista implements Runnable {
    private final String testo;private volatile boolean suona;private boolean chiaro;
    Suona(String s){testo=s;}
    boolean testata(){return false;}
    void aperta(){if(suona)return;suona=true;new Thread(this).start();}void nascosta(){suona=false;}void chiusa(){suona=false;u.luce(false);}
    public void run(){for(int i=0;i<225&&suona;i++){chiaro=!chiaro;if(i%5==0)u.luce(true);u.vibra(400);u.nota(84+i%2*4,400);u.repaint();try{Thread.sleep(800);}catch(InterruptedException e){}}}
    void disegna(Graphics c){
        c.setColor(chiaro?Ui.LIME:0);c.fillRect(0,0,u.W,u.H);int k=chiaro?T.NERO:T.LIME;String o=T.ora(System.currentTimeMillis());u.num.centro(c,o,k,0,110,u.W);
        Vector r=u.g.righe(testo,u.W-40);for(int i=0;i<r.size();i++)u.g.centro(c,(String)r.elementAt(i),k,20,220+i*42,u.W-40);
        u.piede(c,new String[]{"Fra 10 minuti","Spegni"},1);
    }
    void tocco(int x,int y){int p=u.qualePiede(x,y,2);if(p<0)return;if(p==0)Sveglie.metti(u,System.currentTimeMillis()+600000L,0,testo);u.chiudi(p==0?"Suona di nuovo fra 10 minuti.":null);}
}
