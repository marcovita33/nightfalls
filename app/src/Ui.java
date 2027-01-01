import javax.microedition.lcdui.*;

/** Lo schermo di Nightfalls: al telaio comune aggiunge GPS, manuali, mappe e AI. */
final class Ui extends Telaio {
    final Nightfalls app;Manuali man;Gps gps;Mappa mappa;Ia ia;
    Ui(Nightfalls a,Display d){
        super(d);app=a;gps=new Gps(this);disco=new Disco();
        try{
            caratteri(true);logo=Image.createImage("/logo.png");
            mem=new Memoria();Gps.sessagesimali=mem.leggi("gradi").equals("1");gps.viaggio.riprendi(mem);man=new Manuali();Ia.manuali=man;mappa=new Mappa(this);ia=new Ia();
            apri(new Inizio());Sveglie.carica(this);if(mem.leggi("gpsavvio").equals("1"))gps.serve();
        }catch(Throwable e){guasto=e.toString();}
        avvia();
        new Thread(){public void run(){disco.cerca();Ia.cartella=disco.radice;repaint();}}.start();
    }
    String nomeApp(){return "Nightfalls";}
    boolean sola(){return false;}
    void modifica(Gioco g){apri(new Banco(g));}
    void righeApp(Elenco e,App a){Comuni.righe(e,a);} void scegliApp(App a,char k){Comuni.scegli(this,a,k);}
    void controlla(){gps.controlla();Sveglie.controlla(this);Batteria.controlla();}
}
