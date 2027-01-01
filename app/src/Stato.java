import javax.microedition.io.Connector;
import javax.microedition.io.file.FileConnection;
import java.util.*;
import javax.microedition.lcdui.*;

/** Che cosa funziona su questo telefono, in una pagina da fotografare. */
final class Stato extends Pagina {
    private String mappe="Controllo...";Stato(){nome="Cosa funziona qui";}
    private static boolean c(String k){try{Class.forName(k);return true;}catch(Throwable e){return false;}}
    private static String p(String k){try{String s=System.getProperty(k);return s==null?"-":s;}catch(Throwable e){return "-";}}
    private String strade="Controllo...";
    private String strade(){
        if(u.disco.radice==null)return "Senza microSD non ci sono";FileConnection c=null;
        try{c=Disco.apri(T.u(u.disco.radice,"mappe/V_W.nfm"),Connector.READ);return c.exists()?"Presenti sulla microSD":"Mancano: serve il pacchetto Nightfalls-strade";}catch(Throwable e){return "Non riesco a leggerle";}finally{Disco.chiudi(c);}
    }
    private void riga(Vector v,String n,String s){v.addElement(new Blocco(Blocco.CAPO,n));v.addElement(new Blocco(Blocco.TESTO,s));}
    void aperta(){mostra();new Thread(){public void run(){mappe=u.mappa.stato();strade=strade();mostra();u.repaint();}}.start();Wikipedia.conta(u,new Runnable(){public void run(){if(u.vista()==Stato.this)mostra();u.repaint();}});}
    private synchronized void mostra(){
        Vector v=new Vector();Gps g=u.gps;int b=Batteria.adesso();Runtime r=Runtime.getRuntime();
        riga(v,"microSD",u.disco.scheda==null?"Non trovata":T.u("Trovata: ",u.disco.scheda));
        riga(v,"Mappe",mappe);
        riga(v,"Strade e posti utili",strade);
        riga(v,"Enciclopedia",Wikipedia.voci==0?"Controllo...":T.u(Wikipedia.migliaia(Wikipedia.voci),Wikipedia.scheda()?" voci dalla microSD":" voci brevi dal telefono: manca Nightfalls/ia"));
        riga(v,"GPS",g.errore!=null?g.errore:T.u(g.valida()?"Posizione valida":g.acceso?"Acceso, in ricerca":"Spento",g.conAiuto?", satelliti da Nightfalls GPS":g.aiutoFermo?", aperta senza Nightfalls GPS":g.conNmea?", con i satelliti":g.nota()?", senza lista dei satelliti":"",g.assistito?", con aiuto della rete":""));
        riga(v,"Radio FM",!Radio.provata()?"Non ancora provata: apri Radio":Radio.c()?"Comandabile da qui":"Non risponde: serve Nightfalls GPS 1.1");
        riga(v,"Sveglie ad app chiusa",Sveglie.esito==0?"Non ancora provate: metti una sveglia":Sveglie.esito>0?"Accettate dal telefono":"Rifiutate: suonano solo con l'app aperta");
        riga(v,"Fotocamera",c("javax.microedition.media.control.VideoControl")&&!p("supports.video.capture").equals("false")?"Disponibile":"Non offerta alle app");
        riga(v,"Bluetooth e SMS",T.u(c("javax.bluetooth.LocalDevice")?c("javax.obex.ClientSession")?"Bluetooth con invio file":"Bluetooth senza invio file":"Bluetooth non offerto",c("javax.wireless.messaging.MessageConnection")?", SMS disponibili":", SMS non offerti"));
        riga(v,"Batteria",b<0?"Il telefono non dice la carica":T.u(T.n(b),"%"));
        riga(v,"Telefono",T.u(T.u(p("microedition.platform"),"\nMemoria libera ",T.n(r.freeMemory()/1024))," KB su ",T.n(r.totalMemory()/1024)));
        blocchi.removeAllElements();for(int i=0;i<v.size();i++)metti((Blocco)v.elementAt(i));
    }
}
