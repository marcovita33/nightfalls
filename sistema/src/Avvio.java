import javax.microedition.lcdui.*;
import javax.microedition.sistema.*;

/** Il primo programma dopo il nucleo: avvia Nightfalls e da' un compito ai tasti del telefono. */
public final class Avvio implements Display.Tasti {
    static final int MENU=1001,ACCESO=1002,PIU=1003,MENO=1004,CHIAMA=-10;
    private final Nightfalls app=new Nightfalls();private boolean spento;
    public static void main(String[] a)throws Exception{
        System.setProperty("microedition.platform","Nightfalls OS "+new String(Risorse.tutto("sistema.txt"),"UTF-8").trim());System.setProperty("MIDlet-Version",new String(Risorse.tutto("versione.txt"),"UTF-8").trim());
        System.setProperty("fileconn.dir.memorycard","file:///E:/");System.setProperty("supports.video.capture","false");
        batteria();new Avvio().vai();
    }
    static void batteria(){int b=Nativo.batteria();if(b>=0)System.setProperty("com.nokia.mid.batterylevel",Integer.toString(b));}
    private void vai()throws Exception{
        final T[] t=new T[1];Graphics.penna=new Graphics.Penna(){public void scrivi(Graphics g,String s,int x,int y){try{if(t[0]==null)t[0]=new T("testo");t[0].scrivi(g,s,T.BIANCO,x,y);}catch(java.io.IOException e){}}};
        Display.tasti=this;app.startApp();Nativo.registra("Nightfalls OS pronto");
        new Thread(){public void run(){while(true)try{Thread.sleep(30000);batteria();}catch(InterruptedException e){}}}.start();
        Display.gira();
    }
    public boolean giu(int k){
        if(spento&&k!=ACCESO)return true;
        if(k==MENU){app.ui.inizio();return true;}
        if(k==CHIAMA||k==PIU||k==MENO)return true;
        if(k==ACCESO){
            if(spento){spento=false;Nativo.luce(100);app.ui.repaint();}
            else if(app.ui.vista() instanceof Spegni){app.ui.indietro();}
            else app.ui.apri(new Spegni(this));
            return true;
        }
        return false;
    }
    public boolean su(int k){return k>1000||spento;}
    void buio(){spento=true;Nativo.luce(0);}
}
/** Tasto di accensione. */
final class Spegni extends Elenco {
    private final Avvio a;Spegni(Avvio x){a=x;nome="Spegnere?";}
    void riempi(){righe.removeAllElements();metti(I.LUCE,"Spegni solo lo schermo","Il telefono resta acceso","s");metti(I.CROCE,"Spegni il telefono","I dati sono già salvati","o");metti(I.CONV,"Riavvia","Riparte Nightfalls OS","r");}
    void scegli(Riga r){char k=((String)r.dato).charAt(0);if(k=='s'){u.indietro();a.buio();}else{u.gps.viaggio.conserva(u.mem,true);u.gps.ferma();Nativo.spegni(k=='r'?1:0);}}
}
