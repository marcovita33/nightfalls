import java.io.*;
import java.util.*;
import javax.microedition.lcdui.*;

final class Indice extends Elenco {
    Indice(){nome="Manuali";piede=new String[]{"Cerca nei manuali"};}
    void riempi(){
        righe.removeAllElements();Categoria[] c=u.man.categorie;
        for(int i=0;i<c.length;i++){StringBuffer b=new StringBuffer();for(int j=0;j<c[i].schede.length&&b.length()<50;j++){if(j>0)b.append(", ");b.append(c[i].schede[j].titolo);}metti(c[i].icona,c[i].titolo,b.toString(),c[i]);}
    }
    void scegli(Riga r){u.apri(new Capitolo((Categoria)r.dato));}
    void premi(int i){u.apri(new Tastiera("Cerca nei manuali","","Cerca",false){void fatto(String s){u.apri(new Trovati(s));}});}
}
final class Capitolo extends Elenco {
    private final Categoria c;Capitolo(Categoria x){c=x;nome=x.titolo;piede=new String[]{"Chiedi"};}
    void riempi(){righe.removeAllElements();for(int i=0;i<c.schede.length;i++){Scheda s=c.schede[i];StringBuffer b=new StringBuffer();for(int j=0;j<s.nomi.length;j++){if(j>0)b.append(", ");b.append(s.nomi[j]);}metti(-1,s.titolo,b.toString(),s);}}
    void scegli(Riga r){u.apri(new Lettura((Scheda)r.dato,0));}
    void premi(int i){u.apri(new Chiedi(null));}
}
final class Trovati extends Elenco {
    private final String testo;private boolean fatto,solo;
    Trovati(String s,boolean w){this(s);solo=w;}
    Trovati(String s){testo=s;nome=s;vuoto="Cerco...";piede=new String[]{"Chiedi all'AI"};}
    void riempi(){
        if(fatto)return;fatto=true;new Thread(){public void run(){
            try{
                Hashtable gia=new Hashtable();
                if(solo)try{u.ia.prepara();Vector t=Titoli.prefisso(testo,u.ia.pacco().voci,12);for(int i=0;i<t.size();i++){Risposta x=Titoli.voce((Object[])t.elementAt(i));gia.put(x.scheda,x);metti(I.WIKI,x.titolo,null,x);}u.repaint();}catch(IOException e){}
                Risposta[] r=u.ia.cerca(testo);for(int i=0;i<r.length;i++){boolean w=r[i].scheda!=null&&r[i].scheda.startsWith("wiki:");if(solo&&(!w||gia.containsKey(r[i].scheda)))continue;metti(w?I.WIKI:I.MANUALI,r[i].titolo,r[i].testo.replace('\n',' '),r[i]);}vuoto="Nessun risultato. Prova con una parola più semplice.";}
            catch(Throwable e){vuoto=T.u("La ricerca non è riuscita: ",e.toString());}u.repaint();
        }}.start();
    }
    void scegli(Riga r){Apri.risposta(u,(Risposta)r.dato);}
    void premi(int i){u.apri(new Chiedi(testo));}
}
final class Apri {
    static void risposta(Ui u,Risposta r){
        Scheda s=u.man.scheda(r.scheda);if(s!=null)u.apri(new Lettura(s,r.sezione));
        else if(r.scheda!=null&&r.scheda.startsWith("wiki:"))u.apri(new Enciclopedia(r));
    }
}
final class Lettura extends Pagina {
    private final Scheda s;private final int da;private boolean fatta;private final int[] capi;
    Lettura(Scheda x,int k){s=x;da=k;nome=x.di.titolo;capi=new int[x.nomi.length];piede=new String[]{"Salva","Chiedi"};forte=1;}
    void aperta(){
        if(fatta)return;fatta=true;metti(new Blocco(Blocco.TITOLO,s.titolo));if(s.avviso.length()>0)metti(new Blocco(Blocco.AVVISO,s.avviso));
        Percorso[] g=Percorso.tutti();for(int i=0;i<g.length;i++)if(g[i].scheda.equals(s.id)){metti(new Blocco(Blocco.LINK,g[i].icona,"Guidami passo per passo",g[i].titolo,g[i].id));break;}
        for(int i=0;i<s.nomi.length;i++){capi[i]=blocchi.size();metti(new Blocco(Blocco.CAPO,s.nomi[i]));javax.microedition.lcdui.Image f=Manuali.figura(s.figure[i]);if(f!=null){Blocco b=new Blocco(Blocco.FOTO,"");b.dato=f;metti(b);}testo(s.testi[i]);}
        if(s.fonte.length()>0)metti(new Blocco(Blocco.GRIGIO,T.u("Fonte: ",s.fonte)));if(da>0&&da<capi.length)vai(capi[da]);
    }
    void tocca(Blocco b){if(b.dato instanceof String)u.apri(new Guida((String)b.dato));}
    void premi(int i){
        if(i==1){u.apri(new Chiedi(null));return;}
        StringBuffer b=new StringBuffer();for(int k=0;k<s.nomi.length;k++)b.append(s.nomi[k]).append('\n').append(s.testi[k]).append("\n\n");
        Voce v=new Voce(Voce.NOTA);v.titolo=s.titolo;String e=u.mem.salva(v,b.toString());u.avvisa(e!=null?e:"Copiata in Memoria: puoi modificarla e aggiungere appunti.");
    }
}
final class Enciclopedia extends Pagina {
    private final Risposta r;private boolean fatta;
    Enciclopedia(Risposta x){r=x;nome="Wikipedia";piede=new String[]{"Fai una domanda"};}
    void aperta(){
        if(fatta)return;fatta=true;metti(new Blocco(Blocco.TITOLO,r.titolo));metti(new Blocco(Blocco.GRIGIO,"Apro la voce..."));
        new Thread(){public void run(){
            String t=null,f=r.fonte;try{Risposta k=u.ia.apri(r.scheda);if(k!=null){t=k.testo;f=k.fonte;r.titolo=k.titolo;Wikipedia.ricorda(u,r);}}catch(Throwable e){t=T.u(r.testo,"\n\nNon riesco ad aprire il resto: ",e.toString());}
            blocchi.removeElementAt(1);testo(t==null?r.testo:t);if(f!=null)metti(new Blocco(Blocco.GRIGIO,T.u("Fonte: ",f)));u.repaint();
        }}.start();
    }
    void premi(int i){u.apri(new Chiedi(null));}
}
/** Conversazione con l'AI. */
final class Chiedi extends Pagina implements Runnable {
    private String domanda;private Risposta ultima;private volatile boolean pensa;private Blocco bozza;private int inizio;
    Chiedi(String q){nome="Chiedi";domanda=q;}
    void aperta(){
        if(blocchi.size()==0){
            metti(new Blocco(Blocco.TITOLO,"Che cosa ti serve?"));metti(new Blocco(Blocco.GRIGIO,"Rispondo dai manuali, dalle tue note e da Wikipedia, senza rete. Faccio anche conti e conversioni."));
            String[] e={"Come rendo potabile l’acqua?","Cosa faccio se va via la corrente?","Il 15% di 80","A che ora tramonta il sole?","Ricorda che le chiavi sono nel cassetto"};for(int i=0;i<e.length;i++)metti(new Blocco(Blocco.PULSANTE,e[i]));
            if(domanda!=null)invia(domanda);
        }
        piede();
    }
    private void piede(){piede=new String[]{pensa?"Ferma":"Scrivi una domanda"};forte=pensa?-1:0;}
    void chiusa(){u.ia.stop=true;}
    boolean vivo(){
        if(!pensa)return false;String p=u.ia.parziale;if(bozza!=null){String s=p==null||p.length()==0?T.u("Cerco","...".substring(0,(int)(System.currentTimeMillis()/500%4))):p;if(!s.equals(bozza.testo)){bozza.testo=s;rifai();}}return true;
    }
    private void rifai(){int s=scorri;metti(new Blocco(Blocco.GRIGIO,""));blocchi.removeElementAt(blocchi.size()-1);scorri=s;}
    void premi(int i){if(pensa){u.ia.stop=true;return;}final Chiedi k=this;u.apri(new Tastiera("Chiedi o cerca","","Vai",false){void fatto(String s){k.invia(s);}});}
    void tocca(Blocco b){if(pensa)return;if(b.tipo==Blocco.PULSANTE)invia(b.testo);else if(b.dato instanceof Risposta)Apri.risposta(u,(Risposta)b.dato);else if(b.dato instanceof Vista)u.apri((Vista)b.dato);}
    void invia(String s){
        if(ultima==null&&inizio==0)blocchi.removeAllElements();for(int i=blocchi.size()-1;i>=0;i--)if(((Blocco)blocchi.elementAt(i)).tipo==Blocco.PULSANTE)blocchi.removeElementAt(i);
        while(blocchi.size()>60)blocchi.removeElementAt(0);
        domanda=s;inizio=blocchi.size()+1;metti(new Blocco(Blocco.DOMANDA,s));bozza=new Blocco(Blocco.GRIGIO,"Cerco");metti(bozza);pensa=true;u.ia.stop=false;u.ia.parziale="";piede();vai(inizio-1);new Thread(this).start();
    }
    public void run(){
        Risposta r=null;String guasto=null;Object[] pronta=null;
        try{pronta=Subito.prova(u,domanda);if(pronta==null)r=u.ia.chiedi(domanda,ultima,u.mem.note());}catch(OutOfMemoryError e){guasto="Memoria insufficiente. Chiudi le altre app del telefono e riprova.";}catch(Throwable e){guasto=T.u("Qualcosa non ha funzionato: ",e.toString());}
        Blocco b=bozza;bozza=null;blocchi.removeElement(b);
        if(pronta!=null){metti(new Blocco(Blocco.LIME,(String)pronta[0]));if(pronta[1]!=null)testo((String)pronta[1]);if(pronta[2]!=null)metti(new Blocco(Blocco.LINK,((Integer)pronta[4]).intValue(),(String)pronta[3],null,pronta[2]));}
        else if(guasto!=null)metti(new Blocco(Blocco.TESTO,guasto));
        else if(r==null)metti(new Blocco(Blocco.GRIGIO,"Fermato."));
        else{
            ultima=r;String t=r.testo==null?"":r.testo.trim();int p=fine(t);metti(new Blocco(Blocco.LIME,t.substring(0,p)));// piu' schede possibili: i pulsanti vengono prima degli estratti, cosi' si vedono senza scorrere
            int bivio=r.scheda==null&&r.seguiti!=null&&r.seguiti.length>0?t.indexOf("\n\n"):-1;String[] scelte=r.seguiti;
            if(bivio>=p){testo(t.substring(p,bivio).trim());for(int i=0;i<scelte.length;i++)metti(new Blocco(Blocco.PULSANTE,scelte[i]));testo(t.substring(bivio).trim());scelte=null;}
            else if(p<t.length())testo(t.substring(p).trim());
            if(r.generata)metti(new Blocco(Blocco.GRIGIO,"Testo scritto dall'AI: può contenere errori."));
            if(r.scheda!=null){Scheda s=u.man.scheda(r.scheda);metti(new Blocco(Blocco.LINK,s!=null?I.MANUALI:I.WIKI,s!=null?s.titolo:r.titolo,s!=null?T.u("Manuali, ",s.di.titolo):r.fonte,r));}
            else if(r.fonte!=null&&r.fonte.length()>0)metti(new Blocco(Blocco.GRIGIO,T.u("Fonte: ",r.fonte)));
            if(scelte!=null)for(int i=0;i<scelte.length;i++)metti(new Blocco(Blocco.PULSANTE,scelte[i]));
        }
        pensa=false;piede();vai(inizio-1);u.repaint();
    }
    private static int fine(String t){for(int i=0;i<t.length();i++){char c=t.charAt(i);if(c=='\n')return i;if((c=='.'||c=='!'||c=='?')&&i>3&&(i+1==t.length()||t.charAt(i+1)==' '&&i+2<t.length()&&!(t.charAt(i+2)>='a'&&t.charAt(i+2)<='z')&&!(t.charAt(i-1)>='0'&&t.charAt(i-1)<='9'&&i<4)))return i+1;}return t.length();}
}
/** Domande a cui l'app risponde da sola: conti, ora, posizione, sole, luna, promemoria. Risultato: frase, testo, vista, titolo, icona. */
final class Subito {
    private static Object[] r(String a,String b,Vista v,String t,int i){return new Object[]{a,b,v,t,new Integer(i)};}
    private static boolean ha(String s,String x){return s.indexOf(x)>=0;}
    static Object[] prova(Ui u,String d){
        String s=T.piega(d).trim();while(s.length()>0&&"?!.".indexOf(s.charAt(s.length()-1))>=0)s=s.substring(0,s.length()-1).trim();long t=System.currentTimeMillis();
        String[] ric={"ricorda che ","ricordati che ","ricordami che ","ricorda di ","ricordami di ","annota che ","annota ","segna che ","prendi nota che "};
        for(int i=0;i<ric.length;i++)if(s.startsWith(ric[i])&&s.length()>ric[i].length()+2){
            String n=d.trim().substring(ric[i].length()).trim();n=T.u(n.substring(0,1).toUpperCase(),n.substring(1));Voce v=new Voce(Voce.NOTA);v.titolo=n.length()>32?T.u(n.substring(0,30),"..."):n;String e=u.mem.salva(v,n);
            return e!=null?r(e,null,null,null,0):r("Salvato.",T.u("«",n,"» è nella tua Memoria."),new Dettaglio(v),"Apri la nota",I.NOTA);}
        String c=Calc.prova(d);if(c!=null)return r(c,null,null,null,0);
        if(s.equals("che ore sono")||s.equals("che ora e")||s.equals("ora"))return r(T.u("Sono le ",T.ora(t),"."),null,null,null,0);
        if(s.startsWith("che giorno e"))return r(T.u(T.data(t,true),"."),null,null,null,0);
        if(s.startsWith("dove sono")&&s.length()<14||s.startsWith("dove mi trovo")||ha(s,"mie coordinate")||ha(s,"mia posizione")){
            u.gps.serve();return u.gps.nota()?r(T.u(u.gps.coordinate(),"."),T.u("Posizione di ",T.quando(u.gps.tempo).toLowerCase(),u.gps.prec==u.gps.prec?T.u(", precisione ",T.metri(u.gps.prec),"."):"."),new Carta(null),"Apri la mappa",I.MAPPA):r("Non ho ancora la tua posizione.","Apri il GPS all'aperto e aspetta che agganci i satelliti.",new Satelliti(),"Apri il GPS",I.GPS);}
        if((s.startsWith("torna ")||s.startsWith("riportami ")||s.startsWith("portami ")||s.startsWith("dov e ")||s.startsWith("dove ho ")))for(int i=0;i<u.mem.voci.size();i++){Voce v=(Voce)u.mem.voci.elementAt(i);String k=T.piega(v.titolo);if(v.tipo==Voce.LUOGO&&k.length()>1&&ha(T.u(" ",s," "),T.u(" ",k," ")))return r(T.u(v.titolo,u.gps.nota()?T.u(" è a ",T.metri(Mate.distanza(u.gps.lat,u.gps.lon,v.lat,v.lon)),"."):" è fra i tuoi luoghi."),T.u("Salvato ",T.quando(v.data).toLowerCase(),"."),new Ritorno(v),"Portami lì",I.GPS);}
        boolean al=ha(s,"alba")||ha(s,"sorge il sole"),tr=ha(s,"tramont");
        if((al||tr)&&s.length()<50&&(ha(s,"ora")||ha(s,"quando")||s.length()<18)){
            boolean dom=ha(s,"domani");double[] p=Sole.punto(u);long[] g=Cielo.giorno(dom?t+86400000L:t,p[0],p[1],-.833);long x=g[al?0:2];
            if(x>0)return r(T.u(al?"Il sole sorge alle ":"Il sole tramonta alle ",T.ora(x),dom?" di domani.":"."),T.u("Calcolato per ",Sole.nome(u),"."),new Sole(),"Sole e Luna",I.SOLE);}
        if((ha(s,"luna piena")||ha(s,"fase")&&ha(s,"luna")||ha(s,"che luna"))&&s.length()<50){double f=Cielo.luna(t);return r(T.u(Cielo.fase(f),", illuminata al ",T.n(Cielo.illuminata(f)),"%."),T.u("La prossima luna piena è il ",T.data(Cielo.prossima(t,180),false),"."),new Sole(),"Sole e Luna",I.SOLE);}
        return null;
    }
}
