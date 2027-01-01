import java.io.*;
import java.util.*;
import javax.microedition.io.Connector;
import javax.microedition.io.file.FileConnection;
import javax.microedition.lcdui.*;

/** I file delle strade sulla microSD, al massimo due aperti. */
final class Fogli implements Tessere {
    private final String cartella;private final Vector aperti=new Vector();private final Hashtable assenti=new Hashtable();boolean manca=true;
    Fogli(String r){cartella=r;}
    static Archivio apri(String url,String nome)throws IOException{
        FileConnection f=Disco.apri(url,Connector.READ);boolean ok=false;try{if(!f.exists())return null;Archivio a=new Archivio(nome,f);ok=true;return a;}finally{if(!ok)Disco.chiudi(f);}
    }
    public byte[] tessera(int x,int y)throws IOException{
        String n=T.u(T.u("P_",T.n(x>>6)),"_",T.n(y>>6));if(assenti.containsKey(n))return null;
        for(int i=0;i<aperti.size();i++){Archivio a=(Archivio)aperti.elementAt(i);if(a.nome.equals(n)){aperti.removeElementAt(i);aperti.addElement(a);return a.tessera(x,y);}}
        Archivio a=apri(T.u(cartella,"mappe/",T.u(n,".nfm")),n);if(a==null){assenti.put(n,"");return null;}
        if(aperti.size()>1){((Archivio)aperti.elementAt(0)).chiudi();aperti.removeElementAt(0);}manca=false;aperti.addElement(a);return a.tessera(x,y);
    }
    void chiudi(){for(int i=0;i<aperti.size();i++)((Archivio)aperti.elementAt(i)).chiudi();aperti.removeAllElements();}
}
final class Posto{String nome;int x,y;double lontano;}
/** Che cosa cercare intorno. */
final class Mete extends Elenco {
    static final String LETTERE="WSHFRAPVTBZC";
    static final String[] NOMI={"Acqua potabile","Sorgenti","Ospedali","Farmacie","Rifugi e bivacchi","Alimentari","Polizia e carabinieri","Vigili del fuoco","Ferramenta ed edilizia","Benzina","Veterinari","Campeggi"},
        SOTTO={"Fontanelle e punti d'acqua","Da bollire prima di bere","Anche se forse sono chiusi","Farmaci e medicazioni","In montagna","Supermercati e negozi","Caserme e questure","Caserme","Attrezzi, corde, teli, legna","Anche negozi e acqua","Farmaci e medicazioni","Acqua e servizi"},
        UNO={"Fontanella","Sorgente","Ospedale","Farmacia","Rifugio","Alimentari","Polizia","Vigili del fuoco","Ferramenta","Benzina","Veterinario","Campeggio"};
    static final int[] ICONE={I.ACQUA,I.ACQUA,I.CROCE,I.FARMACIA,I.CASA,I.SCATOLA,I.TEL,I.SOS,I.STRUMENTI,I.TORCIA,I.CROCE,I.SOLE};
    Mete(){nome="Portami lì";}
    void riempi(){righe.removeAllElements();metti(I.MEMORIA,"I miei luoghi","Quelli salvati con «+ Salva qui»",null);for(int i=0;i<NOMI.length;i++)metti(ICONE[i],NOMI[i],SOTTO[i],new Integer(i));}
    void scegli(Riga r){u.apri(r.dato==null?(Vista)new Ricordi(2):new Posti(((Integer)r.dato).intValue()));}
}
/** I posti piu' vicini in linea d'aria. La strada vera si calcola quando se ne sceglie uno. */
final class Posti extends Elenco {
    private final int k;private volatile boolean cerca,fatto;private double la,lo;
    Posti(int i){k=i;nome=Mete.NOMI[i];piede=new String[]{"Dal centro della mappa"};}
    Posti(char c){this(Mete.LETTERE.indexOf(c));}
    boolean vivo(){if(fatto||cerca)return false;u.gps.serve();if(u.gps.nota()){parti(u.gps.lat,u.gps.lon);return true;}return true;}
    void riempi(){if(!fatto&&!cerca)vuoto="Cerco la tua posizione con il GPS. All'aperto fa prima. Se sai dove sei, sposta la mappa lì e tocca qui sotto.";}
    void premi(int i){if(!cerca)parti(Mate.lat(u.mappa.cy),Mate.lon(u.mappa.cx));}
    private void parti(double a,double o){
        cerca=true;la=a;lo=o;vuoto="Cerco sulla microSD...";righe.removeAllElements();
        new Thread(){public void run(){
            try{Vector v=trova(u,Mete.LETTERE.charAt(k),Mate.mx(lo),Mate.my(la),20);
                for(int i=0;i<v.size();i++){Posto p=(Posto)v.elementAt(i);Voce x=new Voce(Voce.LUOGO);x.lat=Mate.lat(p.y);x.lon=Mate.lon(p.x);x.titolo=p.nome.length()>0?p.nome:Mete.UNO[k];Riga r=new Riga(Mete.ICONE[k],x.titolo,T.u("verso ",Mate.vento(Mate.rotta(la,lo,x.lat,x.lon))),x);r.destra=T.metri(Mate.distanza(la,lo,x.lat,x.lon));righe.addElement(r);}
                vuoto="Non ne conosco entro un centinaio di chilometri.";piede=new String[]{"Cerca di nuovo da qui"};
            }catch(Throwable e){vuoto=e.getMessage()!=null&&e.getMessage().equals("manca")?"Manca il file dei posti sulla microSD. Serve il pacchetto Nightfalls-strade, da copiare nella cartella Nightfalls.":T.u("Non riesco a leggere: ",e.toString());}
            fatto=true;cerca=false;u.repaint();
        }}.start();
    }
    void scegli(Riga r){u.apri(new Cammino((Voce)r.dato));}
    /** Allarga il quadrato finche' ne ha abbastanza e niente di piu' vicino puo' stare fuori. */
    static Vector trova(Ui u,char c,int x,int y,int quanti)throws IOException{
        if(u.disco.radice==null)throw new IOException("manca");Archivio a=Fogli.apri(T.u(u.disco.radice,"mappe/V_",T.u(String.valueOf(c),".nfm")),"V");if(a==null)throw new IOException("manca");
        try{return trova(a,x,y,quanti);}finally{a.chiudi();}
    }
    static Vector trova(Archivio a,int x,int y,int quanti)throws IOException{
        final int L=1<<20;int tx=x>>20,ty=y>>20;Vector v=new Vector();
        for(int r=0;r<5;r++){
            for(int j=ty-r;j<=ty+r;j++)for(int i=tx-r;i<=tx+r;i++){
                if(Math.max(Math.abs(i-tx),Math.abs(j-ty))!=r)continue;byte[] b=a.tessera(i,j);if(b==null)continue;DataInputStream d=new DataInputStream(new ByteArrayInputStream(b));
                int n=0,s=0,z;do{z=d.readByte();n|=(z&127)<<s;s+=7;}while(z<0);
                while(n-->0){long q=(long)d.readUnsignedByte()<<32|d.readInt()&0xFFFFFFFFL;Posto p=new Posto();p.x=(i<<20)+(int)(q>>20);p.y=(j<<20)+(int)(q&0xFFFFF);p.nome=d.readUTF();double e=p.x-x,f=p.y-y;p.lontano=Math.sqrt(e*e+f*f);
                    int h=v.size();if(h>=quanti&&((Posto)v.elementAt(h-1)).lontano<=p.lontano)continue;while(h>0&&((Posto)v.elementAt(h-1)).lontano>p.lontano)h--;v.insertElementAt(p,h);if(v.size()>quanti)v.setSize(quanti);}
            }
            int fx=x&L-1,fy=y&L-1;double orlo=r*(double)L+Math.min(Math.min(fx,L-fx),Math.min(fy,L-fy));if(v.size()>=quanti&&((Posto)v.elementAt(quanti-1)).lontano<=orlo||r>1&&v.size()>0&&((Posto)v.elementAt(0)).lontano<=orlo&&v.size()>=6)break;
        }
        return v;
    }
}
/** La mappa con la strada a piedi fino alla meta e la prossima svolta. */
final class Cammino extends Carta {
    private volatile Tragitto via;private volatile Rete rete;private String stato="";private boolean arrivato;private int lontani;private long letto;private double detta=-1;
    Cammino(Voce v){super(v);}
    void aperta(){if(via==null&&rete==null&&stato.length()==0&&u.gps.nota()){parti();}else u.mappa.chiedi();}
    void chiusa(){super.chiusa();Rete r=rete;if(r!=null)r.ferma=true;}
    private void parti(){u.mappa.zoom=Math.max(16,u.mappa.zoom);centra();calcola();}
    private void calcola(){
        if(rete!=null)return;final double la=u.gps.lat,lo=u.gps.lon;
        if(u.disco.radice==null){stato="Non trovo la microSD: segui la linea.";return;}
        if(Mate.distanza(la,lo,meta.lat,meta.lon)>30000){stato="È a più di 30 km: segui la linea tratteggiata.";return;}
        final Fogli f=new Fogli(u.disco.radice);final Rete r=rete=new Rete(f);stato="";
        new Thread(){public void run(){
            try{String e=r.trova(Mate.mx(lo),Mate.my(la),Mate.mx(meta.lon),Mate.my(meta.lat),115);if(!r.ferma){if(e==null){Tragitto t=new Tragitto(r);via=t;detta=-1;stato="";}else stato=f.manca?"Mancano le strade sulla microSD: serve il pacchetto Nightfalls-strade.":T.u(e," Segui la linea.");}}
            catch(OutOfMemoryError e){stato="Memoria finita: la meta è troppo lontana. Segui la linea.";}
            catch(Throwable e){stato=T.u("Strada non calcolata: ",e.toString());}
            finally{f.chiudi();rete=null;u.repaint();}
        }}.start();
    }
    boolean vivo(){
        Gps g=u.gps;if(via==null&&rete==null&&stato.length()==0&&g.nota())parti();
        if(via!=null&&g.nota()&&g.tempo!=letto){
            letto=g.tempo;Tragitto t=via;t.segui(Mate.mx(g.lon),Mate.my(g.lat));double p=g.prec==g.prec?g.prec:20;
            if(!arrivato&&t.totale()-t.fatti<Math.max(12,Math.min(25,p))&&t.fuori<40){arrivato=true;u.vibra(700);u.nota(88,500);u.avvisa(T.u("Sei arrivato: ",meta.titolo,"."));}
            Object[] s=t.prossima();double d=((Double)s[0]).doubleValue(),dove=t.fatti+d;
            if(!arrivato&&d<30&&Math.abs(dove-detta)>8){detta=dove;u.vibra(300);u.nota(84,200);}
            if(g.valida()&&t.fuori>40+p){if(++lontani>4&&rete==null){lontani=0;u.avvisa("Sei fuori strada: ricalcolo da qui.");calcola();}}else lontani=0;
        }
        return super.vivo();
    }
    void strada(Graphics c){
        Tragitto t=via;if(t==null)return;Mappa m=u.mappa;int W=u.W,H=u.H;c.setColor(Ui.LIME);int a=m.sx(t.px[0]),b=m.sy(t.py[0]);
        for(int i=1;i<t.px.length;i++){
            int d=m.sx(t.px[i]),e=m.sy(t.py[i]);if(d==a&&e==b&&i<t.px.length-1)continue;
            if(Math.max(a,d)>-4&&Math.min(a,d)<W+4&&Math.max(b,e)>0&&Math.min(b,e)<H){boolean piana=Math.abs(d-a)>Math.abs(e-b);for(int k=-2;k<3;k++)c.drawLine(piana?a:a+k,piana?b+k:b,piana?d:d+k,piana?e+k:e);}
            a=d;b=e;
        }
    }
    boolean tratteggio(){return via==null;}
    private void freccia(Graphics c,int v,int x,int y){
        c.setColor(Ui.LIME);
        if(v==9){c.fillArc(x-16,y-16,32,32,0,360);c.setColor(0);c.fillArc(x-7,y-7,14,14,0,360);return;}
        if(v==4){for(int i=0;i<4;i++)c.fillRect(x-18+i*9,y+10-i*9,9,8+i*9);return;}
        if(v==3){c.fillRect(x-12,y-14,24,7);c.fillRect(x+6,y-14,7,30);c.fillRect(x-13,y-14,7,16);c.fillTriangle(x-21,y+2,x+2,y+2,x-10,y+17);return;}
        int s=v<0?-1:1;
        if(v==1||v==-1){for(int i=-3;i<4;i++)c.drawLine(x-s*8+i,y+18,x+s*6+i,y-6);c.fillTriangle(x-s*8,y-8,x+s*18,y-1,x+s*13,y-22);return;}
        c.fillRect(x-s*12-3,y-6,7,24);c.fillRect(s>0?x-15:x-6,y-6,21,7);c.fillTriangle(x+s*6,y-17,x+s*6,y+12,x+s*21,y-2);
    }
    boolean cartello(Graphics c){
        int W=u.W;Tragitto t=via;c.setColor(0);
        if(t==null||rete!=null){
            Rete r=rete;String s=r!=null?r.visti>0?T.u("Cerco la strada: ",T.n(r.visti)," incroci"):"Leggo le strade...":stato.length()>0?stato:"Cerco la tua posizione...";
            Vector v=u.m.righe(s,W-28);if(u.gps.nota()&&r==null)v.addElement(T.u(T.metri(Mate.distanza(u.gps.lat,u.gps.lon,meta.lat,meta.lon))," in linea d'aria"));
            c.fillRect(0,Ui.TESTA,W,v.size()*33+12);for(int i=0;i<v.size();i++)u.m.scrivi(c,(String)v.elementAt(i),i==0?T.BIANCO:T.LIME,14,Ui.TESTA+5+i*33);return true;
        }
        Object[] s=t.prossima();double d=((Double)s[0]).doubleValue(),resta=Math.max(0,t.totale()-t.fatti);int v=((Integer)s[2]).intValue();boolean fine=v==9;
        c.fillRect(0,Ui.TESTA,W,88);freccia(c,v,34,Ui.TESTA+42);
        String q=fine?(d<20?"Sei arrivato":T.u("Dritto per ",T.metri(d))):d<12?T.u("Ora ",(String)s[1]):T.u("Fra ",T.metri(d));u.g2(c,q,70,Ui.TESTA+4,W-80);
        u.t.scrivi(c,u.t.taglia(fine?meta.titolo:d<12?meta.titolo:(String)s[1],W-80),T.LIME,70,Ui.TESTA+34);
        u.t.scrivi(c,T.u(T.metri(resta),", ",Tragitto.durata(resta)),T.GRIGIO,70,Ui.TESTA+58);
        return true;
    }
    String titolo(){return meta.titolo;}
    String[] pulsanti(){return new String[]{"Freccia","Svolte","Centra"};}
    void premi(int p){
        if(p==0)u.apri(new Ritorno(meta));else if(p==2){centra();if(stato.length()>0){stato="";}}
        else if(via==null)u.avvisa("Non c'è ancora una strada.");else{final Tragitto t=via;u.apri(new Pagina(){{nome="Svolte";}
            void aperta(){if(blocchi.size()>0)return;metti(new Blocco(Blocco.TITOLO,meta.titolo));metti(new Blocco(Blocco.GRIGIO,T.u(T.metri(t.totale()),", circa ",Tragitto.durata(t.totale()))));double p=0;
                for(int i=0;i<t.svolte.size();i++){Object[] s=(Object[])t.svolte.elementAt(i);double m=((Double)s[0]).doubleValue();Blocco b=new Blocco(Blocco.PASSO,T.u("Dopo ",T.metri(m-p),", ",(String)s[1]));b.numero=T.n(i+1);metti(b);p=m;}
                metti(new Blocco(Blocco.AVVISO,"La strada viene dalle mappe: può passare da proprietà private, ponti caduti o sentieri difficili. Decidi tu."));}});}
    }
}
