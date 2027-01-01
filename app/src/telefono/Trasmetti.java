import java.util.*;
import javax.microedition.lcdui.*;

interface Invio{void cerca(Vector dove,Runnable novita)throws Exception;void ferma();void manda(Object chi,String nome,String tipo,byte[] b)throws Exception;}
interface Messaggi{void manda(String numero,String testo)throws Exception;}

/** Che cosa mandare. */
final class Trasmetti extends Elenco {
    Trasmetti(){nome="Trasmetti";}
    private long ultimo;boolean vivo(){u.gps.serve();if(System.currentTimeMillis()-ultimo<3000)return false;ultimo=System.currentTimeMillis();riempi();return true;}
    void riempi(){
        righe.removeAllElements();metti(I.GPS,"La mia posizione",u.gps.nota()?T.quando(u.gps.tempo):"Aspetto il GPS","p");metti(I.NOTA,"Un messaggio","Bluetooth, SMS o Morse","m");
        metti(I.MEMORIA,"Tutti i miei dati","Note, luoghi, scorte e diario","d");metti(I.LUCE,"SOS con la luce","Visibile da lontano, di notte","l");metti(I.SOS,"SOS con il fischio","Suono e luce insieme","f");metti(I.MANUALI,"Fin dove arriva","Portata di ogni sistema","a");
    }
    static String posizione(Ui u){
        String n=u.mem.leggi("p.nome");return T.u(T.u(n.length()>0?T.u("Sono ",n,". "):"","Posizione: "),T.u(T.dec(u.gps.lat,5).replace(',','.')," ",T.dec(u.gps.lon,5).replace(',','.')),T.u(u.gps.prec==u.gps.prec?T.u(", errore ",T.metri(u.gps.prec)):"",", ore ",T.ora(u.gps.tempo),"."));
    }
    void scegli(Riga r){
        char k=((String)r.dato).charAt(0);
        if(k=='p'){if(!u.gps.nota())u.avvisa("Non ho ancora la posizione. Vai all'aperto: ti avviso quando arriva.");else u.apri(new Come("posizione.txt",posizione(u)));}
        else if(k=='m')u.apri(new Tastiera("Messaggio","","Avanti",true){void fatto(String s){u.apri(new Come("messaggio.txt",s));}});
        else if(k=='d')u.apri(new Vicini("nightfalls-dati.txt","text/plain",Disco.utf8(u.mem.esporta())));
        else if(k=='a')u.apri(new Portata());else u.apri(new Segnale(k=='f'));
    }
}
final class Portata extends Pagina {
    Portata(){nome="Fin dove arriva";}
    void aperta(){
        if(blocchi.size()>0)return;metti(new Blocco(Blocco.CAPO,"Bluetooth"));testo("Una decina di metri, meno attraverso i muri. Funziona senza rete e senza spendere, verso telefoni e computer che accettano file. Gli iPhone no.");
        metti(new Blocco(Blocco.CAPO,"SMS"));testo("Ovunque ci sia campo, anche senza internet. Con la rete sovraccarica un SMS può passare dove una chiamata non passa. Serve credito.");
        metti(new Blocco(Blocco.CAPO,"Luce e fischio"));testo("La luce dello schermo si vede solo al buio e in linea retta. L'altoparlante si sente da vicino: un fischietto vero arriva molto più lontano.");
        metti(new Blocco(Blocco.CAPO,"Radio"));testo("Questo Nokia riceve la FM ma non può trasmettere. Per parlare a chilometri serve una ricetrasmittente.");
    }
}
/** Con che mezzo mandare un testo. */
final class Come extends Pagina {
    private final String file,testo;Come(String f,String t){file=f;testo=t;nome="Come lo mando?";}
    void aperta(){
        blocchi.removeAllElements();testo(testo);metti(new Blocco(Blocco.LINK,I.TRASMETTI,"Bluetooth","A un dispositivo vicino","b"));metti(new Blocco(Blocco.LINK,I.TEL,"SMS","Dove c'è campo","s"));
        if(testo.length()<=300)metti(new Blocco(Blocco.LINK,I.LUCE,"Morse","Con luce e suono","m"));metti(new Blocco(Blocco.LINK,I.NOTA,"Salva in Memoria",null,"n"));
    }
    void tocca(Blocco b){
        char k=((String)b.dato).charAt(0);
        if(k=='b')u.apri(new Vicini(file,"text/plain",Disco.utf8(testo)));else if(k=='m')u.apri(new Segnale(true,testo));
        else if(k=='n'){Voce v=new Voce(Voce.NOTA);String e=Dettaglio.registra(u,v,testo);u.avvisa(e!=null?e:"Salvato in Memoria.");}
        else u.apri(new Numero("Numero di telefono","Con il prefisso, per esempio +39"){
            {max=16;sesto="+";}
            boolean vale(String s){if(s.length()>=3&&s.lastIndexOf('+')<=0)return true;u.avvisa("Numero non valido.");return false;}
            String mostra(String s){return s;}
            void fatto(final String n){u.apri(new Conferma("Invia SMS",T.u(T.u("Mando a ",n,"?\n\n"),testo,"\n\nCosta come un normale SMS."),"Invia"){void fai(){spedisci(n);}});}
        });
    }
    private void spedisci(final String n){
        u.avvisa("Invio l'SMS...");new Thread(){public void run(){try{((Messaggi)Class.forName("Sms").newInstance()).manda(n,testo);u.avvisa("SMS affidato alla rete. Non so dirti se è stato letto.");}catch(SecurityException e){u.avvisa("Permesso negato: SMS non inviato.");}catch(Throwable e){u.avvisa("SMS non inviato. Forse manca il campo o il credito.");}}}.start();
    }
}
/** Dispositivi Bluetooth nei dintorni. */
final class Vicini extends Elenco implements Runnable {
    private final String file,tipo;private final byte[] dati;private final Vector v=new Vector();private Invio k;private volatile boolean occupato;
    Vicini(String f,String t,byte[] b){file=f;tipo=t;dati=b;nome="Bluetooth";piede=new String[]{"Cerca ancora"};}
    void aperta(){super.aperta();if(k==null&&!occupato)cerca();}
    private void cerca(){
        occupato=true;v.removeAllElements();vuoto="Cerco dispositivi vicini. Sull'altro telefono accendi il Bluetooth e rendilo visibile.";riempi();
        new Thread(){public void run(){
            try{if(k==null)k=(Invio)Class.forName("Dente").newInstance();k.cerca(v,Vicini.this);vuoto="Nessuno nei dintorni. L'altro dispositivo dev'essere acceso, visibile e a pochi metri.";}
            catch(SecurityException e){vuoto="Permesso negato.";}catch(Throwable e){vuoto="Il Bluetooth non risponde. Accendilo nelle impostazioni del Nokia e tocca Cerca ancora.";}
            occupato=false;riempi();u.repaint();
        }}.start();
    }
    public void run(){riempi();u.repaint();}
    void riempi(){Vector r=new Vector();for(int i=0;i<v.size();i++){Object[] o=(Object[])v.elementAt(i);r.addElement(new Riga(I.TRASMETTI,(String)o[0],"Tocca per mandare",o[1]));}righe=r;}
    void chiusa(){final Invio x=k;if(x!=null&&occupato)new Thread(){public void run(){x.ferma();}}.start();}
    void premi(int i){if(occupato)u.avvisa("Sto ancora lavorando.");else cerca();}
    void scegli(final Riga r){
        if(occupato){u.avvisa("Aspetta la fine della ricerca.");return;}occupato=true;u.avvisa(T.u("Mando a ",r.titolo,". Dall'altra parte devono accettare."));
        new Thread(){public void run(){String e;try{k.manda(r.dato,file,tipo,dati);e=T.u("Arrivato a ",r.titolo,".");}catch(SecurityException x){e="Permesso negato.";}catch(Throwable x){e=T.u("Non inviato: ",x.getMessage()==null?"collegamento perso":x.getMessage(),".");}occupato=false;u.avvisa(e);}}.start();
    }
}
/** Alfabeto Morse internazionale. */
final class Morse {
    private static final String[] L={".-","-...","-.-.","-..",".","..-.","--.","....","..",".---","-.-",".-..","--","-.","---",".--.","--.-",".-.","...","-","..-","...-",".--","-..-","-.--","--.."},
        N={"-----",".----","..---","...--","....-",".....","-....","--...","---..","----."};
    static String di(char c){if(c>='a'&&c<='z')return L[c-'a'];if(c>='0'&&c<='9')return N[c-'0'];return c=='.'?".-.-.-":c==','?"--..--":c=='?'?"..--..":c=='-'?"-....-":c=='/'?"-..-.":"";}
}
