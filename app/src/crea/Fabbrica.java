import java.io.*;
import java.util.*;
import javax.microedition.io.Connector;
import javax.microedition.io.file.FileConnection;

/** Scrive un JAR installabile: il programma comune (mini.dat, preparato da tools/jar/mini.py) piu' manifesto, icona e contenuto dell'app. */
final class Fabbrica {
    private static int[] tavola;
    static int crc(byte[] b){
        if(tavola==null){int[] t=new int[256];for(int i=0;i<256;i++){int c=i;for(int j=0;j<8;j++)c=(c&1)!=0?0xEDB88320^c>>>1:c>>>1;t[i]=c;}tavola=t;}
        int c=-1;for(int i=0;i<b.length;i++)c=tavola[(c^b[i])&255]^c>>>8;return ~c;
    }
    private static void due(OutputStream o,int v)throws IOException{o.write(v);o.write(v>>>8);}
    private static void quattro(OutputStream o,int v)throws IOException{due(o,v);due(o,v>>>16);}
    private static void grande(OutputStream o,int v)throws IOException{o.write(v>>>24);o.write(v>>>16);o.write(v>>>8);o.write(v);}
    private static void pezzo(OutputStream o,String t,byte[] d)throws IOException{byte[] b=new byte[d.length+4];for(int i=0;i<4;i++)b[i]=(byte)t.charAt(i);System.arraycopy(d,0,b,4,d.length);grande(o,d.length);o.write(b);grande(o,crc(b));}
    /** PNG 48x48 a tavolozza, senza compressione: basta per un'icona e non serve altro codice. */
    static byte[] png(String dis)throws IOException{
        int k=4,n=Figure.L*k;ByteArrayOutputStream o=new ByteArrayOutputStream(),r=new ByteArrayOutputStream();
        for(int y=0;y<n;y++){r.write(0);for(int x=0;x<n;x++){int c=Figure.colore(dis.charAt(y/k*Figure.L+x/k));r.write(c<0?16:c);}}
        byte[] d=r.toByteArray();r.reset();r.write(0x78);r.write(1);r.write(1);due(r,d.length);due(r,~d.length);r.write(d);int a=1,b=0;for(int i=0;i<d.length;i++){a=(a+(d[i]&255))%65521;b=(b+a)%65521;}grande(r,b<<16|a);
        byte[] z=r.toByteArray();r.reset();grande(r,n);grande(r,n);r.write(8);r.write(3);r.write(0);r.write(0);r.write(0);byte[] testa=r.toByteArray();
        r.reset();for(int i=0;i<16;i++){int c=Figure.COLORI[i];r.write(c>>16);r.write(c>>8);r.write(c);}r.write(0);r.write(0);r.write(0);byte[] col=r.toByteArray(),tr=new byte[17];for(int i=0;i<16;i++)tr[i]=(byte)255;
        int[] f={0x89,'P','N','G',13,10,26,10};for(int i=0;i<8;i++)o.write(f[i]);pezzo(o,"IHDR",testa);pezzo(o,"PLTE",col);pezzo(o,"tRNS",tr);pezzo(o,"IDAT",z);pezzo(o,"IEND",new byte[0]);return o.toByteArray();
    }
    /** Le righe di un manifesto non superano 72 byte: le altre continuano dopo uno spazio. */
    private static void riga(ByteArrayOutputStream o,String s)throws IOException{int n=0;for(int i=0;i<s.length();i++){byte[] b=Disco.utf8(s.substring(i,i+1));if(n+b.length>70){o.write(13);o.write(10);o.write(' ');n=1;}o.write(b);n+=b.length;}o.write(13);o.write(10);}
    static byte[] manifesto(String nome,String versione)throws IOException{
        ByteArrayOutputStream o=new ByteArrayOutputStream();String n=nome.replace(',',' ').replace('\n',' ').trim();
        String[] r={"Manifest-Version: 1.0",T.u("MIDlet-Name: ",n),T.u("MIDlet-1: ",n,",/icona.png,MiaApp"),"MIDlet-Icon: /icona.png","MIDlet-Vendor: Creata con Nightfalls",T.u("MIDlet-Version: ",versione),"MicroEdition-Configuration: CLDC-1.1","MicroEdition-Profile: MIDP-2.0","Nokia-MIDlet-On-Screen-Keypad: no","Nokia-MIDlet-App-Orientation: portrait","MIDlet-Permissions-Opt: javax.microedition.io.Connector.file.read, javax.microedition.io.Connector.file.write",""};
        for(int i=0;i<r.length;i++)riga(o,r[i]);return o.toByteArray();
    }
    private static final class Voci{int n;final ByteArrayOutputStream fine=new ByteArrayOutputStream();int dove;}
    private static void testa(OutputStream o,Voci v,String nome,int modo,int crc,int c,int u)throws IOException{
        byte[] n=Disco.utf8(nome);
        for(int g=0;g<2;g++){OutputStream q=g==0?o:v.fine;quattro(q,g==0?0x04034b50:0x02014b50);if(g==1)due(q,20);due(q,20);due(q,0x800);due(q,modo);due(q,0);due(q,0x5D99);quattro(q,crc);quattro(q,c);quattro(q,u);due(q,n.length);due(q,0);if(g==1){due(q,0);due(q,0);due(q,0);quattro(q,0);quattro(q,v.dove);}q.write(n);}
        v.dove+=30+n.length+c;v.n++;
    }
    private static void metti(OutputStream o,Voci v,String nome,byte[] b)throws IOException{testa(o,v,nome,0,crc(b),b.length,b.length);o.write(b);}
    static void scrivi(OutputStream o,InputStream mini,String nome,String versione,String dis,byte[] app)throws IOException{
        Voci v=new Voci();metti(o,v,"META-INF/MANIFEST.MF",manifesto(nome,versione));metti(o,v,"icona.png",png(dis));metti(o,v,"app.txt",app);
        DataInputStream d=new DataInputStream(mini);int n=d.readUnsignedShort();byte[] b=new byte[4096];
        while(n-->0){String s=d.readUTF();int modo=d.readUnsignedByte(),crc=d.readInt(),c=d.readInt(),u=d.readInt();testa(o,v,s,modo,crc,c,u);while(c>0){int k=Math.min(c,b.length);d.readFully(b,0,k);o.write(b,0,k);c-=k;}}
        byte[] f=v.fine.toByteArray();o.write(f);quattro(o,0x06054b50);due(o,0);due(o,0);due(o,v.n);due(o,v.n);quattro(o,f.length);quattro(o,v.dove);due(o,0);o.flush();
    }
    /** Il testo da mettere dentro: l'app e, se e' un gestionale, quelle a cui e' collegata. */
    static String contenuto(Ui u,App a,boolean dati){
        StringBuffer b=new StringBuffer(a.scrivi(dati));Vector fatti=new Vector(),da=new Vector();fatti.addElement(a.nome);da.addElement(a);
        while(da.size()>0){Object x=da.elementAt(0);da.removeElementAt(0);if(!(x instanceof Raccolta))continue;Raccolta r=(Raccolta)x;for(int i=0;i<r.campi.size();i++){Campo k=r.campo(i);if(k.tipo!=Campo.LEGATO||fatti.contains(k.extra))continue;fatti.addElement(k.extra);App y=App.cerca(u,k.extra);if(y!=null){b.append(y.scrivi(dati));da.addElement(y);}}}
        return b.toString();
    }
    /** Crea il file e dice dove l'ha messo. */
    static String crea(Ui u,App a,boolean dati)throws IOException{
        if(u.disco.radice==null)throw new IOException("non trovo la microSD");String k=T.u("fab.",a.nome);int n=App.intero(new String[]{u.mem.leggi(k)},0,0)+1;byte[] t=Disco.utf8(contenuto(u,a,dati));
        String[] c={"","app/"};for(int i=0;i<2;i++){FileConnection f=Disco.apri(T.u(u.disco.radice,c[i]),Connector.READ_WRITE);try{if(!f.exists())f.mkdir();}finally{Disco.chiudi(f);}}
        String nome=T.u("app/",App.file(a.nome),".jar"),url=T.u(u.disco.radice,nome);InputStream m=a.getClass().getResourceAsStream("/mini.dat");if(m==null)throw new IOException("in questa versione manca il programma comune");
        FileConnection f=null;OutputStream o=null;
        try{f=Disco.apri(url,Connector.READ_WRITE);if(f.exists())f.truncate(0);else f.create();o=f.openOutputStream();scrivi(o,m,a.nome,T.u("1.0.",T.n(n)),a.dis,t);}
        finally{try{m.close();}catch(IOException e){}if(o!=null)o.close();Disco.chiudi(f);}
        u.mem.scrivi(k,T.n(n));return nome;
    }
}
/** «Mettila nel menu del Nokia». */
final class Installa extends Pagina {
    private final App a;private boolean lavoro;private String fatto;
    Installa(App x){a=x;nome="Nel menu del Nokia";}
    void aperta(){
        blocchi.removeAllElements();metti(new Blocco(Blocco.TITOLO,a.nome));
        if(fatto==null){testo("Preparo un file da installare. Dopo, l'app ha il suo nome e la sua icona nel menu del telefono e si apre senza passare da Nightfalls.");if(a instanceof Raccolta)testo("I dati dell'app installata restano suoi: quello che scrivi là non compare qui, e viceversa.");piede=new String[]{lavoro?"Lo preparo...":"Crea il file"};}
        else{metti(new Blocco(Blocco.LIME,"Il file è pronto."));testo(T.u("1. Tocca «Installala». Se il telefono non fa niente, passa al punto 2.\n2. Apri Gestione file, poi la scheda di memoria, la cartella Nightfalls e la cartella app.\n3. Tocca ",fatto.substring(4)," e conferma l'installazione."));metti(new Blocco(Blocco.GRIGIO,"Il telefono avvisa che l'app non è certificata: è normale, l'hai fatta tu. Se la cambi e rifai il file, installala sopra a quella vecchia: i dati restano."));piede=new String[]{"Installala"};}
        ridisponi();
    }
    void premi(int i){
        if(lavoro)return;if(fatto!=null){installa();return;}if(a instanceof Gioco){Gioco g=(Gioco)a;for(int l=0;l<g.livelli.size();l++){String s=g.manca(l);if(s!=null){u.avvisa(s);return;}}}
        Comuni.conDati(u,a,new Ricevi(){public void ricevi(final int d,String e){lavoro=true;aperta();new Thread(){public void run(){String s=null;try{s=Fabbrica.crea(u,a,d==1);}catch(Throwable x){u.avvisa(T.u("Non riesco a creare il file: ",App.errore(x),"."));}fatto=s;lavoro=false;aperta();u.repaint();}}.start();}});
    }
    private void installa(){try{if(u.app.platformRequest(T.u(u.disco.radice,fatto)))u.avvisa("Chiudi Nightfalls: l'installazione parte subito dopo.");}catch(Throwable e){u.avvisa("Il telefono non lo permette da qui: apri il file da Gestione file.");}}
}
