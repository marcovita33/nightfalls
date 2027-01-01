import java.util.*;
import javax.microedition.lcdui.*;

/** Memoria: note, luoghi, file e liste. */
final class Ricordi extends Elenco {
    Ricordi(){nome="Memoria";schede=new String[]{"Tutto","Note","Luoghi","Diario","File"};forte=2;}
    Ricordi(int s){this();scheda=s;}
    private static final int[] TIPI={-1,Voce.NOTA,Voce.LUOGO,Voce.DIARIO,Voce.FILE};
    static int icona(Voce v){return v.tipo==Voce.LUOGO?I.GPS:v.tipo==Voce.FILE?I.FILE:v.tipo==Voce.LISTA?I.LISTA:v.tipo==Voce.DIARIO?(v.sotto.length()>0?I.FOTO:I.DIARIO):I.NOTA;}
    void riempi(){
        piede=new String[]{"Importa","Esporta",scheda==3?"+ Pagina":"+ Nota"};vuoto=scheda==3?"Scrivi cosa succede, aggiungi una foto e la posizione. La data si segna da sola.":"Ancora vuoto. Scrivi una nota, salva un punto dal GPS oppure importa un testo dalla microSD.";
        righe.removeAllElements();for(int i=0;i<u.mem.voci.size();i++){Voce v=(Voce)u.mem.voci.elementAt(i);if(v.tipo!=Voce.SCORTA&&v.tipo!=Voce.APP&&(scheda==0||v.tipo==TIPI[scheda]||scheda==1&&v.tipo==Voce.LISTA))metti(icona(v),v.titolo,v.tipo==Voce.DIARIO?T.u(T.quando(v.data),v.lat==v.lat?", con posizione":""):v.tipo==Voce.LUOGO?T.u(T.quando(v.data),", ",v.sotto):v.sotto.length()==0||v.sotto.equals(v.titolo)?T.quando(v.data):v.sotto,v);}
    }
    static Vista vista(Voce v){return v.tipo==Voce.DIARIO?(Vista)new PaginaDiario(v):v.tipo==Voce.LISTA?(Vista)new Lista(v):v.tipo==Voce.FILE?(Vista)new Testo(v):new Dettaglio(v);}
    void scegli(Riga r){u.apri(vista((Voce)r.dato));}
    void premi(int i){
        if(i==0)u.apri(new Sfoglia(u.disco.scheda));
        else if(i==1){u.avvisa("Salvo sulla microSD...");new Thread(){public void run(){try{u.avvisa(T.u("Salvato in ",u.disco.scrivi("nightfalls-dati.txt",Disco.utf8(u.mem.esporta()))," sulla microSD."));}catch(Throwable e){u.avvisa(T.u("Non salvato: ",e.getMessage()==null?e.toString():e.getMessage(),"."));}}}.start();}
        else if(scheda==3)u.apri(new NuovaPagina());
        else u.apri(new Tastiera("Nuova nota","","Salva",true){void fatto(String s){Voce v=new Voce(Voce.NOTA);String e=Dettaglio.registra(u,v,s);u.avvisa(e!=null?e:"Nota salvata.");u.vista().aperta();}});
    }
}
final class Dettaglio extends Pagina {
    private final Voce v;Dettaglio(Voce x){v=x;nome=x.tipo==Voce.LUOGO?"Luogo":"Nota";piede=new String[]{"Elimina","Modifica"};forte=1;}
    /** La prima riga fa da titolo. */
    static String registra(Ui u,Voce v,String s){
        int p=s.indexOf('\n');String t=p<0?s:s.substring(0,p).trim(),resto=p<0?s:s.substring(p+1).trim();if(t.length()>40){resto=s;t=T.u(t.substring(0,37),"...");}
        v.titolo=t.length()==0?"Nota":t;return u.mem.salva(v,resto);
    }
    void aperta(){
        blocchi.removeAllElements();metti(new Blocco(Blocco.TITOLO,v.titolo));
        if(v.tipo==Voce.LUOGO){
            metti(new Blocco(Blocco.LINK,I.GPS,"Portami lì",u.gps.nota()?T.u("Strada a piedi, ",T.metri(Mate.distanza(u.gps.lat,u.gps.lon,v.lat,v.lon))," in linea d'aria"):"Strada a piedi e svolte",new Cammino(v)));metti(new Blocco(Blocco.LINK,I.GPS,"Freccia","Dritto verso il punto",new Ritorno(v)));metti(new Blocco(Blocco.LINK,I.MAPPA,"Vedi sulla mappa",null,new Carta(v)));
            metti(new Blocco(Blocco.TESTO,T.u(Gps.gradi(v.lat,"N","S"),"\n",Gps.gradi(v.lon,"E","O"))));
        }
        String t=u.mem.testo(v);if(t.length()>0&&!t.equals(v.titolo))testo(t);
        metti(new Blocco(Blocco.LINK,I.TRASMETTI,"Trasmetti","Bluetooth, SMS o Morse",v));
        metti(new Blocco(Blocco.GRIGIO,T.u(T.quando(v.data),v.tipo==Voce.LUOGO&&v.sotto.length()>0?T.u(", ",v.sotto):"")));
    }
    void tocca(Blocco b){if(b.dato==v)u.apri(new Come("nota.txt",da(u,v)));else if(b.dato!=null)u.apri((Vista)b.dato);}
    /** Il testo da mandare a qualcuno: titolo, contenuto e posizione. */
    static String da(Ui u,Voce v){String t=u.mem.testo(v);StringBuffer b=new StringBuffer(v.titolo);if(t.length()>0&&!t.equals(v.titolo))b.append('\n').append(t);if(v.lat==v.lat)b.append("\nPosizione: ").append(T.dec(v.lat,5).replace(',','.')).append(' ').append(T.dec(v.lon,5).replace(',','.'));return b.toString();}
    void premi(int i){
        if(i==0){u.apri(new Conferma("Elimina",T.u("Elimino «",v.titolo,"»? Non si può recuperare."),"Elimina"){void fai(){u.mem.elimina(v);u.indietro();}});return;}
        String t=u.mem.testo(v),h=v.titolo.endsWith("...")?v.titolo.substring(0,v.titolo.length()-3):v.titolo;
        u.apri(new Tastiera("Modifica",t.startsWith(h)?t:t.length()==0?v.titolo:T.u(v.titolo,"\n",t),"Salva",true){void fatto(String s){int p=s.indexOf('\n');String e=v.tipo==Voce.LUOGO&&p<0?luogo(s):registra(u,v,s);if(e!=null)u.avvisa(e);u.vista().aperta();}
            private String luogo(String s){v.titolo=s;return u.mem.salva(v,"");}});
    }
}
/** File di testo importato, a pagine. */
final class Testo extends Pagina {
    private static final int P=3000;private final Voce v;private String t;private int qui;
    Testo(Voce x){v=x;nome=x.titolo;}
    void aperta(){if(t==null){t=u.mem.testo(v);try{qui=Integer.parseInt(u.mem.leggi(T.u("file",T.n(v.id))));}catch(NumberFormatException e){}if(qui>=t.length())qui=0;}mostra();}
    void chiusa(){u.mem.scrivi(T.u("file",T.n(v.id)),T.n(qui));}
    private void mostra(){
        blocchi.removeAllElements();scorri=0;int f=Math.min(t.length(),qui+P);if(f<t.length()){int k=t.lastIndexOf('\n',f);if(k<qui+P/2)k=t.lastIndexOf(' ',f);if(k>qui)f=k+1;}
        metti(new Blocco(Blocco.GRIGIO,T.u(T.n(t.length()==0?100:f*100L/t.length()),"% letto")));testo(t.substring(qui,f));fine=f;piede=new String[]{"Elimina","Cerca","Avanti"};forte=2;
    }
    private int fine;
    void premi(int i){
        if(i==2){if(fine<t.length())qui=fine;else{qui=0;u.avvisa("Fine del testo: riparto dall'inizio.");}mostra();}
        else if(i==1)u.apri(new Tastiera("Cerca nel testo","","Cerca",false){void fatto(String s){trova(s);}});
        else u.apri(new Conferma("Elimina",T.u("Elimino «",v.titolo,"» dal telefono? Il file sulla microSD resta."),"Elimina"){void fai(){u.mem.elimina(v);u.indietro();}});
    }
    private void trova(String s){
        String q=T.piega(s),k=T.piega(t);int p=k.indexOf(q,qui+1);if(p<0)p=k.indexOf(q);if(p<0){u.avvisa("Non c'è nel testo.");return;}
        qui=Math.max(0,t.lastIndexOf('\n',p)+1);if(p-qui>400){qui=t.lastIndexOf(' ',p-100)+1;}mostra();
    }
}
final class Sfoglia extends Elenco {
    private final String dove;private boolean fatto;
    Sfoglia(String d){dove=d;nome="Scegli il file";vuoto="Leggo la microSD...";}
    void riempi(){
        if(fatto)return;fatto=true;new Thread(){public void run(){
            try{Vector v=Disco.elenco(dove);if(dove!=null&&dove.equals(u.disco.scheda))metti(I.CARTELLA,"Altre memorie",null,null);
                for(int i=0;i<v.size();i++){String s=(String)v.elementAt(i),k=s.toLowerCase();if(s.endsWith("/"))metti(I.CARTELLA,s.substring(0,s.length()-1),null,s);else if(k.endsWith(".txt")||k.endsWith(".md")||k.endsWith(".csv"))metti(I.NOTA,s,null,s);}
                vuoto="Qui non ci sono cartelle né file TXT, MD o CSV.";
            }catch(Throwable e){vuoto=T.u("Non posso leggere questa cartella: ",e instanceof SecurityException?"permesso negato":e.toString(),".");}u.repaint();
        }}.start();
    }
    void scegli(Riga r){
        final String s=(String)r.dato;if(s==null){u.apri(new Sfoglia(null));return;}final String url=T.u(dove==null?"file:///":dove,s);if(s.endsWith("/")){u.apri(new Sfoglia(url));return;}
        u.avvisa("Importo...");new Thread(){public void run(){
            String e;try{byte[] b=Disco.leggi(url,400000);String t=Disco.testo(b);if(t.startsWith(App.INIZIO)){int n=Modelli.prendi(u,t);u.avvisa(n==0?"Il file è rovinato: non c'è un'app intera.":n==1?"App aggiunta a «Le mie app».":T.u("Aggiunte ",T.n(n)," app a «Le mie app»."));return;}Voce v=new Voce(Voce.FILE);v.titolo=s;v.sotto=T.u("Importato, ",T.n(b.length/1024+1)," KB");e=u.mem.salva(v,t);}catch(OutOfMemoryError x){e="Il file è troppo grande per la memoria.";}catch(Throwable x){e=T.u("Non importato: ",x.getMessage()==null?x.toString():x.getMessage(),".");}
            u.avvisa(e!=null?e:T.u("Importato: ",s));
        }}.start();
    }
}
/** Elenco delle liste da spuntare. */
final class ListeSalvate extends Elenco {
    private static final String[][] PRONTE={{"Zaino di emergenza","Acqua","Cibo che non si cucina","Torcia e pile","Radio a pile","Kit di primo soccorso","Farmaci abituali","Copie dei documenti","Contanti","Coperta e vestiti caldi","Power bank e cavo","Fischietto","Coltellino"},{"Scorte per 3 giorni","Acqua: 9 litri a testa","Scatolame e apriscatole","Fornelletto e accendino","Pile di ricambio","Candele","Sacchi per l'immondizia","Sapone e disinfettante","Cibo per gli animali"},{"Controlli in casa","So chiudere il gas","So chiudere l'acqua","So usare il quadro elettrico","Rilevatore di CO provato","Numeri utili su carta","Punto di ritrovo deciso","Mobili alti fissati al muro"}};
    ListeSalvate(){nome="Liste";piede=new String[]{"+ Nuova lista"};}
    void riempi(){
        if(u.mem.leggi("liste").length()==0&&!u.mem.errore){for(int i=PRONTE.length-1;i>=0;i--){Voce v=new Voce(Voce.LISTA);v.titolo=PRONTE[i][0];StringBuffer b=new StringBuffer();for(int j=1;j<PRONTE[i].length;j++)b.append(j>1?"\n-":"-").append(PRONTE[i][j]);v.sotto=T.u("0 di ",T.n(PRONTE[i].length-1)," pronti");u.mem.salva(v,b.toString());}u.mem.scrivi("liste","1");}
        righe.removeAllElements();for(int i=0;i<u.mem.voci.size();i++){Voce v=(Voce)u.mem.voci.elementAt(i);if(v.tipo==Voce.LISTA)metti(I.LISTA,v.titolo,v.sotto,v);}
    }
    void scegli(Riga r){u.apri(new Lista((Voce)r.dato));}
    void premi(int i){u.apri(new Tastiera("Nome della lista","","OK",false){void fatto(String s){Voce v=new Voce(Voce.LISTA);v.titolo=s;v.sotto="vuota";String e=u.mem.salva(v,"");if(e!=null)u.avvisa(e);else u.apri(new Lista(v));}});}
}
final class Lista extends Vista {
    private final Voce v;private Vector r;private int scorri;private static final int A=56;
    Lista(Voce x){v=x;}
    void aperta(){if(r!=null)return;r=new Vector();String t=u.mem.testo(v);if(t.length()>0){String[] a=T.dividi(t,'\n');for(int i=0;i<a.length;i++)if(a[i].length()>1)r.addElement(a[i]);}}
    private void salva(){StringBuffer b=new StringBuffer();int n=0;for(int i=0;i<r.size();i++){String s=(String)r.elementAt(i);if(s.charAt(0)=='+')n++;if(i>0)b.append('\n');b.append(s);}v.sotto=r.size()==0?"vuota":T.u(T.n(n)," di ",T.n(r.size())," pronti");String e=u.mem.salva(v,b.toString());if(e!=null)u.avvisa(e);}
    void disegna(Graphics c){
        int y0=Ui.TESTA,y1=u.H-Ui.PIEDE;c.setClip(0,y0,u.W,y1-y0);u.t.scrivi(c,v.sotto,T.LIME,16,y0+8-scorri);
        for(int i=0;i<r.size();i++){String s=(String)r.elementAt(i);boolean f=s.charAt(0)=='+';int y=y0+42+i*A-scorri;c.setColor(f?Ui.LIME:Ui.GRIGIO);c.fillRect(16,y+12,30,30);if(!f){c.setColor(0);c.fillRect(18,y+14,26,26);}else{c.setColor(0);for(int k=0;k<4;k++){c.drawLine(22,y+26+k,28,y+32+k);c.drawLine(28,y+32+k,39,y+18+k);}}
            u.m.scrivi(c,u.m.taglia(s.substring(1),u.W-76),f?T.GRIGIO:T.BIANCO,60,y+10);c.setColor(Ui.BORDO);c.fillRect(0,y+A-1,u.W,1);}
        if(r.size()==0)u.t.scrivi(c,"Aggiungi la prima voce qui sotto.",T.GRIGIO,16,y0+50);
        c.setClip(0,0,u.W,u.H);u.testata(c,v.titolo);u.piede(c,new String[]{"Elimina","+ Aggiungi"},1);
    }
    void trascina(int dx,int dy){scorri=Math.max(0,Math.min(scorri-dy,r.size()*A+50-(u.H-Ui.PIEDE-Ui.TESTA)));}
    private int quale(int y){int i=y-Ui.TESTA-42+scorri;return i<0||y>=u.H-Ui.PIEDE||i/A>=r.size()?-1:i/A;}
    boolean premuto(int x,int y){final int i=quale(y);if(i<0)return false;u.apri(new Conferma("Togli",T.u("Tolgo «",((String)r.elementAt(i)).substring(1),"» dalla lista?"),"Togli"){void fai(){r.removeElementAt(i);salva();}});return true;}
    void tocco(int x,int y){
        int p=u.qualePiede(x,y,2);if(p==0)u.apri(new Conferma("Elimina",T.u("Elimino la lista «",v.titolo,"»?"),"Elimina"){void fai(){u.mem.elimina(v);u.indietro();}});
        else if(p==1)u.apri(new Tastiera("Aggiungi","","OK",false){void fatto(String s){r.addElement(T.u("-",s));salva();}});
        else{int i=quale(y);if(i>=0){String s=(String)r.elementAt(i);r.setElementAt(T.u(s.charAt(0)=='+'?"-":"+",s.substring(1)),i);salva();}}
    }
}
