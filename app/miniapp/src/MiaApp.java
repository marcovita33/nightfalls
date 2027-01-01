import java.util.*;
import javax.microedition.lcdui.*;
import javax.microedition.midlet.MIDlet;

/** Programma comune delle app create sul telefono: apre quello che trova in app.txt. */
public final class MiaApp extends MIDlet {
    Ui ui;
    protected void startApp(){Display d=Display.getDisplay(this);if(ui==null)ui=new Ui(this,d);d.setCurrent(ui);}
    protected void pauseApp(){}
    protected void destroyApp(boolean b){if(ui!=null)ui.luce(false);}
}
final class Ui extends Telaio {
    private final MiaApp app;private String nome="L'app";
    Ui(MiaApp a,Display d){
        super(d);app=a;disco=new Disco();
        try{caratteri(false);mem=new Memoria();String s=a.getAppProperty("MIDlet-Name");if(s!=null)nome=s;apri(prima());}catch(Throwable e){guasto=e.toString();}
        avvia();new Thread(){public void run(){disco.cerca();}}.start();
    }
    String nomeApp(){return nome;} boolean sola(){return true;} void modifica(Gioco g){}
    void righeApp(Elenco e,App a){e.metti(I.FILE,"Salva una copia","Sulla microSD, per Nightfalls","s");}
    void scegliApp(final App a,char k){avvisa("Salvo...");new Thread(){public void run(){try{avvisa(T.u("Salvata in ",disco.scrivi(T.u("app/",App.file(a.nome),"-copia.txt"),Disco.utf8(a.scrivi(true)))," sulla microSD."));}catch(Throwable e){avvisa(T.u("Non salvata: ",App.errore(e),"."));}}}.start();}
    /** Alla prima apertura mette in memoria le app del file; dopo un aggiornamento prende la nuova forma e tiene i dati. */
    private Vista prima()throws java.io.IOException{
        java.io.InputStream i=getClass().getResourceAsStream("/app.txt");java.io.ByteArrayOutputStream o=new java.io.ByteArrayOutputStream();byte[] b=new byte[2048];int k;while((k=i.read(b))>0)o.write(b,0,k);i.close();
        final Vector v=App.tutte(Disco.testo(o.toByteArray()));String ver=app.getAppProperty("MIDlet-Version");if(ver==null)ver="1";
        // Con la memoria illeggibile non si scrive niente: si rischierebbe di coprire i dati.
        if(!mem.errore&&!ver.equals(mem.leggi("versione"))){boolean si=true;for(int j=0;j<v.size();j++){App n=(App)v.elementAt(j),p=App.cerca((Ui)this,n.nome);if(p!=null){n.v=p.v;if(n instanceof Raccolta&&p instanceof Raccolta)((Raccolta)n).eredita((Raccolta)p);else if(n instanceof Gioco&&p instanceof Gioco)((Gioco)n).record=((Gioco)p).record;}si&=n.salva(this);}if(si)mem.scrivi("versione",ver);}
        if(v.size()==1)return vista(((App)v.elementAt(0)).nome);
        return new Elenco(){{nome=Ui.this.nome;}void riempi(){righe.removeAllElements();for(int j=0;j<v.size();j++){App a=(App)v.elementAt(j);Riga r=new Riga(-1,a.nome,null,a.nome);r.img=Figure.img(a.dis,Figure.PICCOLA,false);righe.addElement(r);}}void scegli(Riga r){u.apri(vista((String)r.dato));}};
    }
    private Vista vista(String n){App a=App.cerca(this,n);if(a==null)throw new IllegalStateException("non trovo i dati");return a instanceof Gioco?(Vista)new Titolo((Gioco)a):new Registro((Raccolta)a);}
}
/** Memoria.esporta scrive le coordinate con Gps, che qui non serve. */
final class Gps{static String gradi(double v,String a,String b){return T.dec(v,5);}}
