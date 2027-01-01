import java.io.*;
import java.util.*;
import javax.microedition.lcdui.*;

/** Titoli dell'enciclopedia in ordine alfabetico, divisi in blocchi nel JAR. Le voci nel telefono sono le prime della numerazione. */
final class Titoli {
    private static String[] primi;private static int[] lettere;
    private static DataInputStream apri(String n)throws IOException{InputStream i=new Titoli().getClass().getResourceAsStream(n);if(i==null)throw new IOException("manca l'elenco delle voci");return new DataInputStream(i);}
    private static void prepara()throws IOException{
        if(primi!=null)return;DataInputStream d=apri("/titoli");
        try{int[] l=new int[27];String[] p=new String[d.readUnsignedShort()];for(int i=0;i<27;i++)l[i]=d.readUnsignedShort();for(int i=0;i<p.length;i++)p[i]=d.readUTF();lettere=l;primi=p;}finally{d.close();}
    }
    static int quanti()throws IOException{prepara();return primi.length;}
    /** Blocco in cui comincia una lettera; 0 sta per numeri e simboli. */
    static int lettera(int k)throws IOException{prepara();return lettere[k];}
    /** Come sono ordinati i titoli: minuscole, senza accenti ne' segni. */
    static String chiave(String s){
        String p=T.piega(s);StringBuffer b=new StringBuffer(p.length());for(int i=0;i<p.length();i++){char c=p.charAt(i);if(c>='a'&&c<='z'||c>='0'&&c<='9')b.append(c);else if(b.length()>0&&b.charAt(b.length()-1)!=' ')b.append(' ');}return b.toString().trim();
    }
    static int blocco(String chiave)throws IOException{prepara();int a=0,b=primi.length-1;while(a<b){int m=(a+b+1)/2;if(primi[m].compareTo(chiave)<=0)a=m;else b=m-1;}return a;}
    /** Le voci di un blocco con numero minore di max: {titolo, numero}. */
    static Vector leggi(int k,int max)throws IOException{
        DataInputStream d=apri(T.u("/titoli",T.n(k)));Vector v=new Vector();
        try{int n=d.readUnsignedShort();for(int i=0;i<n;i++){int x=d.readUnsignedByte()<<16|d.readUnsignedShort();String s=d.readUTF();if(x<max)v.addElement(new Object[]{s,new Integer(x)});}}finally{d.close();}
        return v;
    }
    /** Titoli che cominciano cosi', al massimo n. */
    static Vector prefisso(String s,int max,int n)throws IOException{
        String c=chiave(s);Vector r=new Vector();if(c.length()<2)return r;
        // Un blocco puo' finire proprio fra titoli uguali: si parte da quello prima.
        for(int k=Math.max(0,blocco(c)-1);k<quanti()&&r.size()<n;k++){if(k>0&&primi[k].compareTo(c)>0&&!primi[k].startsWith(c))break;Vector v=leggi(k,max);for(int i=0;i<v.size()&&r.size()<n;i++)if(chiave((String)((Object[])v.elementAt(i))[0]).startsWith(c))r.addElement(v.elementAt(i));}
        return r;
    }
    static Risposta voce(Object[] o){Risposta r=new Risposta();r.titolo=(String)o[0];r.testo="";r.fonte="Wikipedia";r.scheda=T.u("wiki:",o[1].toString());return r;}
}
/** Ingresso dell'enciclopedia. */
final class Wikipedia extends Pagina {
    static int voci;private static String guasto;private static boolean occupato;
    Wikipedia(){nome="Enciclopedia Wikipedia";piede=new String[]{"Cerca una voce"};}
    static boolean scheda(){return voci>12000;}
    static void conta(final Ui u,final Runnable poi){
        if(occupato)return;occupato=true;new Thread(){public void run(){try{for(int i=0;i<20&&u.disco.radice==null&&!u.disco.cercata;i++)Thread.sleep(200);u.ia.prepara();voci=u.ia.pacco().voci;guasto=null;}catch(Throwable e){guasto=e.toString();}occupato=false;if(poi!=null)poi.run();}}.start();
    }
    void aperta(){mostra();conta(u,new Runnable(){public void run(){if(u.vista()==Wikipedia.this)mostra();u.repaint();}});}
    synchronized void mostra(){
        Vector b=new Vector();
        if(voci==0)b.addElement(new Blocco(Blocco.GRIGIO,guasto==null?"Apro l'enciclopedia...":T.u("Non si apre: ",guasto)));
        else if(scheda())b.addElement(new Blocco(Blocco.LIME,T.u(migliaia(voci)," voci di Wikipedia, dalla microSD")));
        else{b.addElement(new Blocco(Blocco.LIME,T.u(migliaia(voci)," voci brevi, dal telefono")));b.addElement(new Blocco(Blocco.AVVISO,T.u("Le 80.000 voci più lunghe non ci sono: ",u.disco.scheda==null?"non trovo la microSD.":"sulla microSD manca la cartella Nightfalls/ia. Estrai Nightfalls-microSD-AI.zip nella microSD.")));}
        b.addElement(new Blocco(Blocco.LINK,I.CERCA,"Cerca","Un titolo o un argomento","c"));b.addElement(new Blocco(Blocco.LINK,I.WIKI,"Sfoglia dalla A alla Z",null,"a"));b.addElement(new Blocco(Blocco.LINK,I.CARTELLA,"Argomenti","Voci scelte per tema","t"));b.addElement(new Blocco(Blocco.LINK,I.IA,"Una voce a caso",null,"r"));
        String[] h=T.dividi(u.mem.leggi("wiki"),'\n');if(h[0].length()>0){b.addElement(new Blocco(Blocco.CAPO,"Aperte da poco"));for(int i=0;i<h.length;i++){int p=h[i].indexOf(' ');Blocco x=new Blocco(Blocco.PULSANTE,h[i].substring(p+1));x.dato=Titoli.voce(new Object[]{h[i].substring(p+1),h[i].substring(0,p)});b.addElement(x);}}
        blocchi.removeAllElements();for(int i=0;i<b.size();i++)metti((Blocco)b.elementAt(i));
    }
    static String migliaia(int n){return n<1000?T.n(n):T.u(T.n(n/1000),".",T.u(n%1000<100?"0":"",T.due(n%1000)));}
    static void ricorda(Ui u,Risposta r){
        if(r.scheda==null||!r.scheda.startsWith("wiki:"))return;String q=T.u(r.scheda.substring(5)," ",r.titolo);String[] h=T.dividi(u.mem.leggi("wiki"),'\n');StringBuffer b=new StringBuffer(q);int n=1;
        for(int i=0;i<h.length&&n<8;i++)if(h[i].length()>0&&!h[i].equals(q)){b.append('\n').append(h[i]);n++;}u.mem.scrivi("wiki",b.toString());
    }
    static void cerca(final Ui u){u.apri(new Tastiera("Cerca nell'enciclopedia","","Cerca",false){void fatto(String s){this.u.apri(new Trovati(s,true));}});}
    void premi(int i){cerca(u);}
    void tocca(Blocco b){
        if(b.dato instanceof Risposta){u.apri(new Enciclopedia((Risposta)b.dato));return;}if(b.dato==null)return;char k=((String)b.dato).charAt(0);
        if(k=='c')cerca(u);else if(k=='a')u.apri(new Lettere());else if(k=='t')u.apri(new Argomenti(null));
        else if(voci>0){
            try{Vector v=new Vector();Random r=new Random();for(int i=0;i<30&&v.size()==0;i++)v=Titoli.leggi((r.nextInt()>>>1)%Titoli.quanti(),voci);u.apri(new Enciclopedia(Titoli.voce((Object[])v.elementAt((r.nextInt()>>>1)%v.size()))));}catch(Throwable e){u.avvisa("Non riesco a scegliere una voce.");}
        }
    }
}
final class Lettere extends Tasti {
    Lettere(){tasti=new String[][]{{"A","B","C","D"},{"E","F","G","H"},{"I","J","K","L"},{"M","N","O","P"},{"Q","R","S","T"},{"U","V","W","X"},{"Y","Z","0-9"}};}
    int cima(){return 72;}
    void disegna(Graphics c){u.testata(c,"Dalla A alla Z");griglia(c);}
    void batti(String s){try{char c=s.charAt(0);u.apri(new Sfogliate(Titoli.lettera(c=='0'?0:c-'A'+1)));}catch(Throwable e){u.avvisa("Manca l'elenco delle voci.");}}
}
/** Una pagina dell'elenco alfabetico. */
final class Sfogliate extends Elenco {
    private int k;private boolean fatto;
    Sfogliate(int b){k=b;piede=new String[]{"Prima","Vai a...","Dopo"};forte=2;}
    int alta(){return 56;}
    void riempi(){if(fatto)return;fatto=true;mostra(1);}
    /** Con le sole voci del telefono un blocco puo' restare vuoto: si passa al successivo. */
    private void mostra(int verso){
        try{Vector v=new Vector();int n=Titoli.quanti(),da=k;while(k>=0&&k<n&&(v=Titoli.leggi(k,Math.max(12000,Wikipedia.voci))).size()==0)k+=verso;if(v.size()==0){k=da;u.avvisa(verso>0?"L'elenco finisce qui.":"L'elenco comincia qui.");return;}
            Vector r=new Vector();for(int i=0;i<v.size();i++){Object[] o=(Object[])v.elementAt(i);r.addElement(new Riga(-1,(String)o[0],null,o));}righe=r;scorri=0;nome=(String)((Object[])v.elementAt(0))[0];
        }catch(Throwable e){vuoto="Non riesco a leggere l'elenco delle voci.";}
    }
    void scegli(Riga r){u.apri(new Enciclopedia(Titoli.voce((Object[])r.dato)));}
    void premi(int i){
        if(i==1){u.apri(new Tastiera("Vai a","","Vai",false){void fatto(String s){try{String c=Titoli.chiave(s);k=Titoli.blocco(c);mostra(1);for(int j=0;j<righe.size();j++)if(Titoli.chiave(((Riga)righe.elementAt(j)).titolo).compareTo(c)>=0){scorri=j*alta();limita();break;}}catch(Throwable e){}}});return;}
        k+=i==0?-1:1;mostra(i==0?-1:1);
    }
}
/** Voci scelte per tema, da /argomenti. */
final class Argomenti extends Elenco {
    private final Vector voci;
    Argomenti(Vector v){voci=v;nome="Argomenti";}
    void riempi(){
        if(righe.size()>0)return;
        if(voci!=null){for(int i=0;i<voci.size();i++){Object[] o=(Object[])voci.elementAt(i);metti(I.WIKI,(String)o[0],null,o);}return;}
        try{DataInputStream d=new DataInputStream(getClass().getResourceAsStream("/argomenti"));try{int n=d.readUnsignedByte();while(n-->0){String t=d.readUTF();int m=d.readUnsignedByte();Vector v=new Vector();while(m-->0){int x=d.readInt();v.addElement(new Object[]{d.readUTF(),new Integer(x)});}StringBuffer b=new StringBuffer();for(int i=0;i<v.size()&&b.length()<50;i++){if(i>0)b.append(", ");b.append((String)((Object[])v.elementAt(i))[0]);}metti(I.CARTELLA,t,b.toString(),v);}}finally{d.close();}}catch(Throwable e){vuoto="Mancano gli argomenti.";}
    }
    void scegli(Riga r){if(r.dato instanceof Vector){Argomenti a=new Argomenti((Vector)r.dato);a.nome=r.titolo;u.apri(a);}else u.apri(new Enciclopedia(Titoli.voce((Object[])r.dato)));}
}
