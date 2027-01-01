import java.io.*;
import java.util.*;
import javax.microedition.lcdui.*;

interface Camera{void apri(Canvas c,int x,int y,int w,int h)throws Exception;byte[] scatta()throws Exception;void chiudi();}

/** Foto del diario. Quelle scattate qui stanno in Nightfalls/foto, quelle scelte restano dove sono. */
final class Foto {
    static final int MAX=4000000;
    static String url(Ui u,String s){return s.startsWith("file:")?s:u.disco.radice==null?null:T.u(u.disco.radice,s);}
    static Image carica(Ui u,String s,int w)throws IOException{
        String k=url(u,s);if(k==null)throw new IOException("non trovo la microSD");return mostra(Disco.leggi(k,MAX),w);
    }
    /** Larga al massimo w. Se la foto intera non entra in memoria usa la miniatura che la fotocamera mette nel file. */
    static Image mostra(byte[] b,int w)throws IOException{
        try{return riduci(Image.createImage(b,0,b.length),w);}catch(Throwable e){}
        int[] m=miniatura(b);if(m==null)throw new IOException("la foto è troppo grande o rovinata");
        try{return riduci(Image.createImage(b,m[0],m[1]),w);}catch(Throwable e){throw new IOException("la foto è troppo grande o rovinata");}
    }
    static int[] miniatura(byte[] b){
        int fine=Math.min(b.length-2,65536);
        for(int i=2;i<fine;i++)if((b[i]&255)==0xFF&&(b[i+1]&255)==0xD8&&(b[i+2]&255)==0xFF)
            for(int j=i+3;j<b.length-1&&j<i+65536;j++)if((b[j]&255)==0xFF&&(b[j+1]&255)==0xD9)return new int[]{i,j+2-i};
        return null;
    }
    private static Image riduci(Image a,int w){
        int W=a.getWidth(),H=a.getHeight(),h=H*w/W;if(h>w*4/3){h=w*4/3;w=W*h/H;}if(W<=w&&H<=h)return a;
        int[] riga=new int[W],o=new int[w*h];
        for(int y=0;y<h;y++){a.getRGB(riga,0,W,0,y*H/h,W,1);for(int x=0;x<w;x++)o[y*w+x]=riga[x*W/w];}
        return Image.createRGBImage(o,w,h,false);
    }
    /** Salva la foto e restituisce come ritrovarla. */
    static String scrivi(Ui u,byte[] b)throws IOException{
        String n=T.u(T.n(System.currentTimeMillis()),(b[0]&255)==0x89?".png":".jpg");
        if(u.disco.radice!=null)try{String s=T.u("foto/",n);u.disco.scrivi(s,b);return s;}catch(IOException e){}
        String d=null;try{d=System.getProperty("fileconn.dir.photos");}catch(Throwable e){}
        if(d==null||!d.startsWith("file:"))throw new IOException("non trovo la microSD");
        d=T.u(d,d.endsWith("/")?"nightfalls-":"/nightfalls-",n);Disco.scriviIn(d,b);return d;
    }
    static boolean nostra(String s){return s.startsWith("foto/")||s.indexOf("/nightfalls-")>0;}
    static String errore(Throwable e){return e instanceof SecurityException?"permesso negato":e instanceof OutOfMemoryError?"memoria insufficiente":e.getMessage()==null?e.toString():e.getMessage();}
}
/** Mirino e scatto. */
abstract class Scatto extends Vista {
    private Camera k;private boolean chiusa,occupata=true;private String stato="Apro la fotocamera...";
    abstract void fatta(byte[] b);
    void aperta(){
        new Thread(){public void run(){
            Camera c=null;try{c=(Camera)Class.forName("Fotocamera").newInstance();c.apri(u,0,Ui.TESTA+4,u.W,u.H-Ui.TESTA-Ui.PIEDE-8);
                synchronized(Scatto.this){if(!chiusa){k=c;occupata=false;stato="";}}
                if(k==null)c.chiudi();
            }catch(Throwable e){if(c!=null)c.chiudi();stato=T.u("La fotocamera non si apre da qui: ",e instanceof SecurityException?"permesso negato":"il telefono non la offre alle app",". Fai la foto con la fotocamera del telefono, poi torna e usa «Scegli una foto».");}
            u.repaint();
        }}.start();
    }
    synchronized void chiusa(){chiusa=true;if(k!=null&&!occupata){k.chiudi();k=null;}}
    void disegna(Graphics c){u.testata(c,"Foto");Vector v=u.t.righe(stato,u.W-40);for(int i=0;i<v.size();i++)u.t.scrivi(c,(String)v.elementAt(i),T.BIANCO,20,90+i*30);u.piede(c,new String[]{k==null?"Indietro":"Scatta"},k==null?-1:0);}
    void tocco(int x,int y){
        if(y<u.H-Ui.PIEDE&&k==null)return;if(k==null){u.indietro();return;}
        synchronized(this){if(occupata)return;occupata=true;}
        new Thread(){public void run(){
            byte[] b=null;String e=null;try{b=k.scatta();}catch(Throwable x){e=T.u("Foto non riuscita: ",Foto.errore(x),".");}
            boolean via;synchronized(Scatto.this){occupata=false;via=chiusa;if(b!=null||via){k.chiudi();k=null;}}
            if(via)return;if(b!=null){fatta(b);u.indietro();}else u.avvisa(e);
        }}.start();
    }
}
/** Voce di diario in preparazione. */
final class NuovaPagina extends Pagina {
    private String testo="",scelta;private byte[] foto;private Image vista;private boolean dove=true,fine;private Blocco luogo;
    NuovaPagina(){nome="Nuova pagina";piede=new String[]{"Annulla","Salva"};forte=1;}
    boolean vivo(){if(!dove)return false;u.gps.serve();luogo.sotto=stato();return true;}
    private boolean recente(){return u.gps.nota()&&System.currentTimeMillis()-u.gps.tempo<600000;}
    private String stato(){return !dove?"Esclusa. Tocca per metterla":recente()?T.u("Trovata, precisione ",T.metri(u.gps.prec)):u.gps.errore!=null?"GPS non disponibile":"La cerco, puoi già salvare";}
    void aperta(){
        blocchi.removeAllElements();
        metti(new Blocco(Blocco.LINK,I.NOTA,testo.length()==0?"Scrivi":"Modifica il testo",null,"t"));if(testo.length()>0)testo(testo);
        if(vista!=null){Blocco b=new Blocco(Blocco.FOTO,"");b.dato=vista;metti(b);}
        metti(new Blocco(Blocco.LINK,I.FOTO,vista==null?"Scatta una foto":"Rifai la foto",null,"f"));metti(new Blocco(Blocco.LINK,I.CARTELLA,"Scegli una foto","Dalla galleria o microSD","s"));
        luogo=new Blocco(Blocco.LINK,I.GPS,"Posizione",stato(),"p");metti(luogo);
    }
    private void prendi(byte[] b,String url){
        try{Image i=Foto.mostra(b,u.W-32);foto=url==null?b:null;scelta=url;vista=i;}
        catch(IOException e){
            // La foto appena scattata si conserva anche se qui non si riesce a mostrarla.
            if(url==null){foto=b;scelta=null;vista=null;u.avvisa("Foto presa, ma troppo grande da mostrare qui.");}else u.avvisa(T.u("Non la apro: ",e.getMessage(),"."));
        }
    }
    void tocca(Blocco b){
        if(b.dato==null||!(b.dato instanceof String))return;char k=((String)b.dato).charAt(0);
        if(k=='t')u.apri(new Tastiera("Diario",testo,"OK",true){void fatto(String s){NuovaPagina.this.testo=s;u.vista().aperta();}});
        else if(k=='f')u.apri(new Scatto(){void fatta(byte[] x){prendi(x,null);}});
        else if(k=='s')u.apri(new Galleria(null){void fatta(byte[] x,String url){prendi(x,url);}});
        else{dove=!dove;luogo.sotto=stato();}
    }
    private boolean piena(){return testo.length()>0||foto!=null||scelta!=null;}
    void premi(int i){if(i==1&&!piena()){u.avvisa("Scrivi qualcosa o aggiungi una foto.");return;}if(i==0&&piena()){u.apri(new Conferma("Annulla","Butto questa pagina senza salvarla?","Butta"){void fai(){fine=true;u.indietro();}});return;}if(i==0)fine=true;u.indietro();}
    /** Anche uscendo con la freccia quello che c'è si salva. */
    void chiusa(){
        if(fine||!piena())return;fine=true;final Voce v=new Voce(Voce.DIARIO);if(dove&&recente()){v.lat=u.gps.lat;v.lon=u.gps.lon;v.prec=(float)u.gps.prec;}
        u.avvisa("Salvo...");
        new Thread(){public void run(){
            String male=null;if(scelta!=null)v.sotto=scelta;else if(foto!=null)try{v.sotto=Foto.scrivi(u,foto);}catch(Throwable e){male=Foto.errore(e);}
            String e;if(testo.length()==0){v.titolo="Foto";e=male!=null?T.u("Foto non salvata: ",male,"."):u.mem.salva(v,"");}else e=Dettaglio.registra(u,v,testo);
            u.avvisa(e!=null?e:male!=null?T.u("Testo salvato, foto no: ",male,"."):"Pagina salvata.");Vista q=u.vista();if(q instanceof Ricordi)q.aperta();u.repaint();
        }}.start();
    }
}
final class PaginaDiario extends Pagina {
    private final Voce v;private Image vista;private boolean cercata;private Blocco foto;
    PaginaDiario(Voce x){v=x;nome="Diario";piede=new String[]{"Elimina","Modifica"};forte=1;}
    void aperta(){
        blocchi.removeAllElements();metti(new Blocco(Blocco.LIME,T.u(T.data(v.data,true),", ",T.ora(v.data))));String t=u.mem.testo(v);
        if(!v.titolo.equals("Foto")||t.length()>0)metti(new Blocco(Blocco.TITOLO,v.titolo));if(t.length()>0&&!t.equals(v.titolo))testo(t);
        if(v.sotto.length()>0){foto=vista!=null?new Blocco(Blocco.FOTO,""):new Blocco(Blocco.GRIGIO,"Apro la foto...");foto.dato=vista;metti(foto);if(!cercata){cercata=true;cerca();}}
        if(v.lat==v.lat){
            metti(new Blocco(Blocco.LINK,I.GPS,"Portami lì",u.gps.nota()?T.metri(Mate.distanza(u.gps.lat,u.gps.lon,v.lat,v.lon)):"Freccia e distanza",new Ritorno(v)));metti(new Blocco(Blocco.LINK,I.MAPPA,"Vedi sulla mappa",null,new Carta(v)));
            metti(new Blocco(Blocco.GRIGIO,T.u(Gps.gradi(v.lat,"N","S"),"\n",Gps.gradi(v.lon,"E","O"),v.prec==v.prec?T.u("\nprecisione ",T.metri(v.prec)):"")));
        }
        metti(new Blocco(Blocco.LINK,I.TRASMETTI,"Trasmetti","Testo, posizione o foto",v));
    }
    private void manda(){
        if(!v.sotto.startsWith("foto/")&&!v.sotto.startsWith("file:")){u.apri(new Come("diario.txt",Dettaglio.da(u,v)));return;}
        u.apri(new Elenco(){{nome="Trasmetti";}void riempi(){righe.removeAllElements();metti(I.NOTA,"Testo e posizione","Bluetooth, SMS o Morse","t");metti(I.FOTO,"Foto","Bluetooth","f");}
            void scegli(Riga r){if(r.dato.equals("t")){u.apri(new Come("diario.txt",Dettaglio.da(u,v)));return;}new Thread(){public void run(){try{String k=Foto.url(u,v.sotto);byte[] b=Disco.leggi(k,Foto.MAX);u.apri(new Vicini(k.substring(k.lastIndexOf('/')+1),k.toLowerCase().endsWith("png")?"image/png":"image/jpeg",b));}catch(Throwable e){u.avvisa(T.u("Non apro la foto: ",Foto.errore(e),"."));}}}.start();}});
    }
    private void cerca(){
        new Thread(){public void run(){
            try{vista=Foto.carica(u,v.sotto,u.W-32);foto.tipo=Blocco.FOTO;foto.testo="";foto.dato=vista;}catch(Throwable e){foto.testo=T.u("Non apro la foto: ",Foto.errore(e),".");}
            ridisponi();u.repaint();
        }}.start();
    }
    void tocca(Blocco b){if(b.dato==v)manda();else if(b.dato instanceof Vista)u.apri((Vista)b.dato);}
    void premi(int i){
        final boolean nostra=Foto.nostra(v.sotto);
        if(i==0){u.apri(new Conferma("Elimina",nostra?"Elimino questa pagina e la sua foto? Non si può recuperare.":"Elimino questa pagina? Non si può recuperare.","Elimina"){void fai(){
            final String k=nostra?Foto.url(u,v.sotto):null;u.mem.elimina(v);u.indietro();if(k!=null)new Thread(){public void run(){Disco.elimina(k);}}.start();}});return;}
        String t=u.mem.testo(v),h=v.titolo.endsWith("...")?v.titolo.substring(0,v.titolo.length()-3):v.titolo;
        u.apri(new Tastiera("Modifica",v.titolo.equals("Foto")&&t.length()==0?"":t.startsWith(h)?t:T.u(v.titolo,"\n",t),"Salva",true){void fatto(String s){String e=Dettaglio.registra(u,v,s);if(e!=null)u.avvisa(e);u.vista().aperta();}});
    }
}
/** Sceglie una foto gia' fatta. */
abstract class Galleria extends Elenco {
    private final String dove;private boolean fatto;
    Galleria(String d){dove=d;nome="Scegli una foto";vuoto="Leggo...";}
    abstract void fatta(byte[] b,String url);
    void riempi(){
        if(fatto)return;fatto=true;
        if(dove==null){
            String[] k={"fileconn.dir.photos","fileconn.dir.memorycard.photos"},n={"Foto del telefono","Foto sulla microSD"};
            for(int i=0;i<2;i++){String s=null;try{s=System.getProperty(k[i]);}catch(Throwable e){}if(s!=null&&s.startsWith("file:"))metti(I.CARTELLA,n[i],null,s.endsWith("/")?s:T.u(s,"/"));}
        }
        new Thread(){public void run(){
            try{Vector v=Disco.elenco(dove),f=new Vector();
                for(int i=0;i<v.size();i++){String s=(String)v.elementAt(i),k=s.toLowerCase(),p=T.u(dove==null?"file:///":dove,s);if(s.endsWith("/"))metti(I.CARTELLA,s.substring(0,s.length()-1),null,p);else if(k.endsWith(".jpg")||k.endsWith(".jpeg")||k.endsWith(".png"))f.addElement(new Riga(I.FOTO,s,null,p));}
                // I nomi delle foto seguono la data: le ultime vanno in cima.
                for(int i=f.size()-1;i>=0;i--)righe.addElement(f.elementAt(i));
                vuoto="Qui non ci sono cartelle né foto.";
            }catch(Throwable e){vuoto=T.u("Non posso leggere questa cartella: ",Foto.errore(e),".");}u.repaint();
        }}.start();
    }
    void scegli(Riga r){
        final String s=(String)r.dato;final Galleria su=this;
        if(s.endsWith("/")){u.apri(new Galleria(s){void fatta(byte[] b,String url){su.fatta(b,url);su.u.indietro();}});return;}
        u.avvisa("Apro la foto...");new Thread(){public void run(){
            byte[] b;try{b=Disco.leggi(s,Foto.MAX);}catch(Throwable e){u.avvisa(T.u("Non la apro: ",Foto.errore(e),"."));return;}
            if(u.vista()!=su)return;fatta(b,s);u.indietro();
        }}.start();
    }
}
