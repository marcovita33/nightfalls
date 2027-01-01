import java.util.*;
import javax.microedition.lcdui.Image;

/** Un oggetto del gioco: come appare, come si muove e che cosa succede quando l'eroe lo tocca. */
final class Cosa {
    static final int FERMO=0,LATI=1,SUGIU=2,CASO=3,INSEGUE=4,CADE=5;
    static final int LIBERO=0,MURO=1,SPINGI=2,PORTA=3;
    static final int NIENTE=0,PRENDI=1,MALE=2,VITA=3,USCITA=4,MOLLA=5,POSTO=6;
    static final String[] MUOVE={"Sta fermo","Avanti e indietro","Su e giù","A caso","Insegue l'eroe","Cade dall'alto"};
    static final String[] BLOCCA={"No, ci si passa","Sì, come un muro","Si può spingere","Si apre con una chiave"};
    static final String[] TOCCO={"Niente","Si prende","Toglie una vita","Dà una vita","Finisce il livello","Fa saltare in alto","È il posto per una cassa"};
    static final String[] VELOCE={"Lento","Normale","Veloce"};
    String nome="",dis=Figure.VUOTA,dice="",serve="";int muove,veloce=1,blocca,tocco,punti;boolean colpibile;
    Image img,gir;
    Image immagine(boolean gira){if(img==null){img=Figure.img(dis,Figure.GIOCO,false);gir=Figure.img(dis,Figure.GIOCO,true);}return gira?gir:img;}
    void disegna(String s){dis=s;img=gir=null;}
    boolean mobile(){return muove!=FERMO||blocca==SPINGI;}
    String[] scrivi(){return new String[]{"oggetto",nome,dis,T.n(muove),T.n(veloce),T.n(blocca),T.n(tocco),T.n(punti),colpibile?"1":"0",serve,dice};}
    private static int fra(String[] a,int i,int d,int max){int v=App.intero(a,i,d);return v<0||v>max?d:v;}
    static Cosa leggi(String[] a){
        Cosa c=new Cosa();c.nome=App.pezzo(a,1);c.dis=Figure.buona(App.pezzo(a,2));c.muove=fra(a,3,0,5);c.veloce=fra(a,4,1,2);c.blocca=fra(a,5,0,3);c.tocco=fra(a,6,0,6);c.punti=fra(a,7,0,9999);c.colpibile=App.pezzo(a,8).equals("1");c.serve=App.pezzo(a,9);c.dice=App.pezzo(a,10);return c;
    }
    /** Una riga che dice che cosa fa. */
    String spiega(){
        StringBuffer b=new StringBuffer();if(tocco==PRENDI)b.append(punti>0?T.u("Si prende, ",T.n(punti),punti==1?" punto":" punti"):"Si prende");else if(tocco!=NIENTE)b.append(TOCCO[tocco]);
        if(blocca!=LIBERO){if(b.length()>0)b.append(", ");b.append(blocca==MURO?"blocca il passo":blocca==SPINGI?"si spinge":"si apre con una chiave");}
        if(muove!=FERMO){if(b.length()>0)b.append(", ");b.append(MUOVE[muove].toLowerCase());}
        if(dice.length()>0){if(b.length()>0)b.append(", ");b.append("parla");}
        if(b.length()==0)return "Solo da vedere";b.setCharAt(0,Character.toUpperCase(b.charAt(0)));return b.toString();
    }
}
final class Livello {
    int w=10,h=12;byte[] m=new byte[120];
    Livello(){} Livello(int a,int b){w=a;h=b;m=new byte[a*b];}
    /** Cambia misura tenendo fermo l'angolo in basso a sinistra. */
    void misura(int a,int b){byte[] n=new byte[a*b];for(int y=0;y<Math.min(h,b);y++)for(int x=0;x<Math.min(w,a);x++)n[(b-1-y)*a+x]=m[(h-1-y)*w+x];w=a;h=b;m=n;}
    int dove(int k){for(int i=0;i<m.length;i++)if(m[i]==k)return i;return -1;}
}
/** Gioco a caselle. La casella 0 e' vuota, la n contiene l'oggetto n-1; l'oggetto 0 e' l'eroe. */
final class Gioco extends App {
    static final int MAXCOSE=24,MAXLIVELLI=20;
    static final int TUTTO=0,ESCI=1,COLPISCI=2,RESISTI=3,PUNTI=4,CASSE=5;
    static final String[] SCOPO={"Prendi tutto","Arriva all'uscita","Elimina tutti i nemici","Resisti per un certo tempo","Fai un certo numero di punti","Spingi le casse al loro posto"};
    static final String[] SPARA={"No","Davanti a sé","Da solo, verso l'alto"},SALTO={"Basso, 1 casella","Medio, 2 caselle","Alto, 3 caselle"};
    boolean lato,suoni=true;int vite=3,tempo,scopo=TUTTO,quanti=30,spara,salto=1,record,sfondo;String inizio="";
    final Vector cose=new Vector(),livelli=new Vector();
    String tipo(){return "gioco";}
    Cosa cosa(int i){return (Cosa)cose.elementAt(i);} Livello livello(int i){return (Livello)livelli.elementAt(i);}
    int indice(String s){for(int i=0;i<cose.size();i++)if(cosa(i).nome.equals(s))return i;return -1;}
    void corpo(StringBuffer b,boolean dati){
        riga(b,new String[]{"regole",lato?"1":"0",T.n(vite),T.n(tempo),T.n(scopo),T.n(quanti),T.n(spara),T.n(salto),suoni?"1":"0",T.n(sfondo),inizio});if(dati&&record>0)riga(b,new String[]{"record",T.n(record)});
        for(int i=0;i<cose.size();i++)riga(b,cosa(i).scrivi());
        for(int i=0;i<livelli.size();i++){Livello l=livello(i);String[] a=new String[l.h+3];a[0]="livello";a[1]=T.n(l.w);a[2]=T.n(l.h);for(int y=0;y<l.h;y++){StringBuffer r=new StringBuffer();for(int x=0;x<l.w;x++){int k=l.m[y*l.w+x];r.append(k==0?'.':(char)('A'+k-1));}a[y+3]=r.toString();}riga(b,a);}
    }
    void leggi(String[] a){
        if(a[0].equals("regole")){lato=pezzo(a,1).equals("1");vite=Math.max(1,Math.min(99,intero(a,2,3)));tempo=Math.max(0,intero(a,3,0));scopo=Math.max(0,Math.min(5,intero(a,4,0)));quanti=Math.max(1,intero(a,5,30));spara=Math.max(0,Math.min(2,intero(a,6,0)));salto=Math.max(0,Math.min(2,intero(a,7,1)));suoni=!pezzo(a,8).equals("0");sfondo=Math.max(0,Math.min(SFONDI.length-1,intero(a,9,0)));inizio=pezzo(a,10);}
        else if(a[0].equals("record"))record=intero(a,1,0);
        else if(a[0].equals("oggetto")){if(cose.size()<MAXCOSE)cose.addElement(Cosa.leggi(a));}
        else if(a[0].equals("livello")&&livelli.size()<MAXLIVELLI){
            int w=Math.max(10,Math.min(40,intero(a,1,10))),h=Math.max(12,Math.min(24,intero(a,2,12)));Livello l=new Livello(w,h);
            for(int y=0;y<h;y++){String r=pezzo(a,y+3);for(int x=0;x<w&&x<r.length();x++){int k=r.charAt(x)-'A'+1;l.m[y*w+x]=(byte)(k>0&&k<=MAXCOSE?k:0);}}livelli.addElement(l);
        }
    }
    static final int[] SFONDI={0x000000,0x0B1026,0x3E7FB8,0x14260F,0x2A1A10,0x5A4A2A,0x1E1430};
    static final String[] NOMISFONDI={"Nero","Notte","Cielo","Bosco","Terra","Sabbia","Viola"};
    void fine(){
        if(cose.size()==0){Cosa e=new Cosa();e.nome="Eroe";cose.addElement(e);}if(livelli.size()==0)livelli.addElement(new Livello());
        for(int i=0;i<livelli.size();i++){Livello l=livello(i);boolean eroe=false;for(int j=0;j<l.m.length;j++){if(l.m[j]>cose.size())l.m[j]=0;if(l.m[j]==1){if(eroe)l.m[j]=0;eroe=true;}}}
    }
    /** Toglie un oggetto dal gioco e da tutti i livelli. */
    void togli(int c){cose.removeElementAt(c);for(int i=0;i<livelli.size();i++){byte[] m=livello(i).m;for(int j=0;j<m.length;j++)if(m[j]==c+1)m[j]=0;else if(m[j]>c+1)m[j]--;}}
    /** Che cosa manca perche' il livello si possa giocare, oppure null. */
    String manca(int i){
        Livello l=livello(i);if(l.dove(1)<0)return T.u("Metti l'eroe nel livello ",T.n(i+1),": senza non si gioca.");boolean prende=false,esce=false,nemici=false,punti=false;int posti=0,casse=0;
        for(int j=0;j<l.m.length;j++)if(l.m[j]>1){Cosa c=cosa(l.m[j]-1);if(c.tocco==Cosa.PRENDI&&c.muove!=Cosa.CADE)prende=true;if(c.tocco==Cosa.USCITA)esce=true;if(c.colpibile&&c.muove!=Cosa.CADE)nemici=true;if(c.punti>0)punti=true;if(c.tocco==Cosa.POSTO)posti++;if(c.blocca==Cosa.SPINGI)casse++;}
        String s=T.u("Nel livello ",T.n(i+1)," ");
        if(scopo==TUTTO&&!prende&&!esce)return T.u(s,"non c'è niente da prendere né un'uscita.");if(scopo==ESCI&&!esce)return T.u(s,"manca un oggetto che finisce il livello, come la bandiera.");
        if(scopo==COLPISCI&&!nemici)return T.u(s,"non ci sono nemici da eliminare.");if(scopo==PUNTI&&!punti)return T.u(s,"nessun oggetto dà punti.");if(scopo==CASSE&&(posti==0||casse<posti))return T.u(s,posti==0?"manca il posto dove spingere le casse.":"ci sono meno casse che posti.");return null;
    }
}
