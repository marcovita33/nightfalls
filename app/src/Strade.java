import java.io.*;
import java.util.*;

/** Da dove si leggono le tessere delle strade: dalla microSD, o da una cartella nelle prove. */
interface Tessere{byte[] tessera(int x,int y)throws IOException;}
/** Un punto della rete: tratto, segmento, quanto e' lontano dal punto vero e quanta strada c'e' dall'inizio del tratto. */
final class Presa{int tratto,segmento,x,y,lungo;double lontano;}
/**
 * Percorso a piedi sulle strade di Nightfalls/mappe/P_*.nfm (formato in tools/mappe/percorsi.py).
 * Le tessere si leggono man mano che la ricerca le raggiunge. Unita': il mondo misura 2^26, circa 0,44 m in Italia.
 */
final class Rete {
    static final int MAX=70000;
    /** Quanto pesa un metro, in centesimi: scale, sentiero, ciclabile, sterrata, servizio, pedonale, strada, poi le strade trafficate. */
    private static final int[] PESO={120,100,100,105,110,100,100,110,130,160,300};
    private final Tessere da;private final Hashtable lette=new Hashtable();private final Vector dati=new Vector();
    private int[] nx=new int[4096],ny=new int[4096],testa=new int[4096],costo=new int[4096],arrivo=new int[4096],tab=new int[16384];private byte[] chiuso=new byte[4096];int nodi;
    private int[] a=new int[4096],b=new int[4096],lun=new int[4096],pos=new int[4096],ex=new int[4096],ey=new int[4096],foglio=new int[4096],dopo=new int[8192];private byte[] tipo=new byte[4096];int tratti;
    private final Hashtable vietati=new Hashtable();
    volatile boolean ferma;volatile int visti;
    /** Il risultato, in unita' da 2^30 come la mappa. */
    int[] px,py;boolean[] bivio;byte[] fondo;double metri;
    Rete(Tessere t){da=t;for(int i=0;i<tab.length;i++)tab[i]=-1;}
    private static int[] piu(int[] v,int n){int[] o=new int[n];System.arraycopy(v,0,o,0,v.length);return o;}
    private static byte[] piu(byte[] v,int n){byte[] o=new byte[n];System.arraycopy(v,0,o,0,v.length);return o;}
    // ---- la rete
    private int nodo(int x,int y){
        int m=tab.length-1,h=(x*0x9E3779B1^y*0x85EBCA6B);h=(h^h>>>15)&m;while(tab[h]>=0){int n=tab[h];if(nx[n]==x&&ny[n]==y)return n;h=h+1&m;}
        if(nodi==nx.length){int n=nodi*2;nx=piu(nx,n);ny=piu(ny,n);testa=piu(testa,n);costo=piu(costo,n);arrivo=piu(arrivo,n);chiuso=piu(chiuso,n);}
        int n=nodi++;nx[n]=x;ny[n]=y;testa[n]=-1;costo[n]=Integer.MAX_VALUE;tab[h]=n;
        if(nodi*2>tab.length){int[] t=new int[tab.length*2];for(int i=0;i<t.length;i++)t[i]=-1;m=t.length-1;for(int i=0;i<nodi;i++){h=(nx[i]*0x9E3779B1^ny[i]*0x85EBCA6B);h=(h^h>>>15)&m;while(t[h]>=0)h=h+1&m;t[h]=i;}tab=t;}
        return n;
    }
    // Lettore dei numeri a lunghezza variabile.
    private byte[] q;private int k;
    private int vi(){int v=0,s=0,c;do{c=q[k++];v|=(c&127)<<s;s+=7;}while(c<0);return v;}
    private int zz(){int v=vi();return v>>>1^-(v&1);}
    private void leggi(int tx,int ty)throws IOException{
        Long c=new Long((long)tx<<16|ty);if(lette.containsKey(c))return;lette.put(c,"");byte[] d=da.tessera(tx,ty);if(d==null)return;
        int f=dati.size();dati.addElement(d);q=d;k=0;int n=vi(),x=0,y=0,X=tx<<12,Y=ty<<12;
        for(int i=0;i<n;i++){
            if(tratti==a.length){int z=tratti*2;a=piu(a,z);b=piu(b,z);lun=piu(lun,z);pos=piu(pos,z);ex=piu(ex,z);ey=piu(ey,z);foglio=piu(foglio,z);dopo=piu(dopo,z*2);tipo=piu(tipo,z);}
            int e=tratti++;foglio[e]=f;tipo[e]=q[k++];pos[e]=k;ex[e]=X+x;ey[e]=Y+y;int m=vi();x+=zz();y+=zz();int na=nodo(X+x,Y+y);double l=0;
            for(int j=1;j<m;j++){int dx=zz(),dy=zz();x+=dx;y+=dy;l+=Math.sqrt((double)dx*dx+(double)dy*dy);}
            int nb=nodo(X+x,Y+y);a[e]=na;b[e]=nb;lun[e]=Math.max(1,(int)(l+.5));dopo[2*e]=testa[na];testa[na]=2*e;dopo[2*e+1]=testa[nb];testa[nb]=2*e+1;
        }
    }
    /** Un nodo sul bordo appartiene anche alla tessera accanto. */
    private void intorno(int n)throws IOException{
        int x=nx[n],y=ny[n],tx=x>>12,ty=y>>12;boolean s=(x&4095)==0,t=(y&4095)==0;leggi(tx,ty);if(s)leggi(tx-1,ty);if(t)leggi(tx,ty-1);if(s&&t)leggi(tx-1,ty-1);
    }
    /** I punti di un tratto: x0,y0,x1,y1... */
    private int[] punti(int e){q=(byte[])dati.elementAt(foglio[e]);k=pos[e];int m=vi(),x=ex[e],y=ey[e];int[] o=new int[2*m];for(int i=0;i<m;i++){x+=zz();y+=zz();o[2*i]=x;o[2*i+1]=y;}return o;}
    private int pesa(int e,int l){return (int)((long)l*PESO[tipo[e]-17]/100);}
    // ---- aggancio alla strada piu' vicina
    private Presa vicino(int x,int y)throws IOException{
        int tx=x>>12,ty=y>>12;leggi(tx,ty);Presa p=cerca(x,y);int fx=x&4095,fy=y&4095,orlo=Math.min(Math.min(fx,4096-fx),Math.min(fy,4096-fy));
        if(p==null||p.lontano>orlo){for(int i=-1;i<2;i++)for(int j=-1;j<2;j++)leggi(tx+i,ty+j);p=cerca(x,y);}
        return p;
    }
    private Presa cerca(int x,int y){
        Presa p=null;double min=1e18;
        for(int e=0;e<tratti;e++){
            // Una strada a scorrimento veloce si prende solo se non c'e' altro vicino.
            if(vietati.containsKey(new Integer(e)))continue;double pena=tipo[e]==27?400:tipo[e]==26?20:0;
            int[] v=punti(e);double fatto=0;
            for(int i=2;i<v.length;i+=2){
                double ax=v[i-2],ay=v[i-1],dx=v[i]-ax,dy=v[i+1]-ay,l=dx*dx+dy*dy,t=l==0?0:Math.max(0,Math.min(1,((x-ax)*dx+(y-ay)*dy)/l)),ox=ax+t*dx,oy=ay+t*dy,d=Math.sqrt((x-ox)*(x-ox)+(y-oy)*(y-oy));l=Math.sqrt(l);
                if(d+pena<min){min=d+pena;if(p==null)p=new Presa();p.tratto=e;p.segmento=i/2-1;p.x=(int)(ox+.5);p.y=(int)(oy+.5);p.lungo=Math.min(lun[e],(int)(fatto+t*l+.5));p.lontano=d;}
                fatto+=l;
            }
        }
        return p;
    }
    /** true se da qui si raggiungono pochi incroci, cioe' un cortile o un pezzo staccato; allora quei tratti si scartano. */
    private boolean isola(Presa p,Presa altra)throws IOException{
        Hashtable v=new Hashtable();Vector f=new Vector(),t=new Vector();Integer n=new Integer(a[p.tratto]);v.put(n,n);f.addElement(n);n=new Integer(b[p.tratto]);if(!v.containsKey(n)){v.put(n,n);f.addElement(n);}
        for(int i=0;i<f.size();i++){
            if(f.size()>250)return false;int o=((Integer)f.elementAt(i)).intValue();intorno(o);
            for(int s=testa[o];s>=0;s=dopo[s]){int e=s>>1;if(altra!=null&&e==altra.tratto)return false;t.addElement(new Integer(e));n=new Integer((s&1)==0?b[e]:a[e]);if(!v.containsKey(n)){v.put(n,n);f.addElement(n);}}
        }
        for(int i=0;i<t.size();i++)vietati.put(t.elementAt(i),"");return true;
    }
    // ---- ricerca
    private int[] mf=new int[1024],mn=new int[1024];private int m;
    private void metti(int f,int n){if(m==mf.length){mf=piu(mf,m*2);mn=piu(mn,m*2);}int i=m++;while(i>0){int p=i-1>>1;if(mf[p]<=f)break;mf[i]=mf[p];mn[i]=mn[p];i=p;}mf[i]=f;mn[i]=n;}
    private void togli(){int f=mf[--m],n=mn[m],i=0;while(true){int c=2*i+1;if(c>=m)break;if(c+1<m&&mf[c+1]<mf[c])c++;if(mf[c]>=f)break;mf[i]=mf[c];mn[i]=mn[c];i=c;}mf[i]=f;mn[i]=n;}
    /** Percorso fra due punti in unita' da 2^30. Restituisce null se trovato, altrimenti il motivo. fretta: 100 il migliore, di piu' e' piu' veloce. */
    String trova(int X0,int Y0,int X1,int Y1,int fretta)throws IOException{
        int x0=X0>>4,y0=Y0>>4,x1=X1>>4,y1=Y1>>4;Presa s=null,t=null;
        for(int i=0;i<8;i++){s=vicino(x0,y0);if(s==null)return "Qui intorno non ci sono strade sulla mappa.";t=vicino(x1,y1);if(t==null)return "Vicino alla meta non ci sono strade sulla mappa.";
            if(s.tratto==t.tratto)break;boolean u=isola(s,t),v=isola(t,s);if(!u&&!v)break;}
        if(ferma)return "";
        if(s.tratto==t.tratto){int[] v=punti(s.tratto);inizio();punto(X0,Y0,false,tipo[s.tratto]);punto(s.x<<4,s.y<<4,false,tipo[s.tratto]);int i=s.segmento,z=t.segmento;
            if(s.lungo<=t.lungo)for(int j=i+1;j<=z;j++)punto(v[2*j]<<4,v[2*j+1]<<4,false,tipo[s.tratto]);else for(int j=i;j>z;j--)punto(v[2*j]<<4,v[2*j+1]<<4,false,tipo[s.tratto]);
            punto(t.x<<4,t.y<<4,false,tipo[s.tratto]);punto(X1,Y1,false,tipo[s.tratto]);finisci();return null;}
        for(int i=0;i<nodi;i++){costo[i]=Integer.MAX_VALUE;chiuso[i]=0;}m=0;visti=0;
        apri(a[s.tratto],pesa(s.tratto,s.lungo),2*s.tratto+1,t,fretta);apri(b[s.tratto],pesa(s.tratto,lun[s.tratto]-s.lungo),2*s.tratto,t,fretta);
        int meglio=Integer.MAX_VALUE,ultimo=-1,ga=a[t.tratto],gb=b[t.tratto];
        while(m>0&&mf[0]<meglio){
            int n=mn[0];togli();if(chiuso[n]!=0)continue;chiuso[n]=1;if(ferma)return "";if(++visti>MAX||nodi>MAX*2)return "Non trovo una strada a piedi ragionevole: forse c'è acqua in mezzo.";
            if(n==ga&&costo[n]+pesa(t.tratto,t.lungo)<meglio){meglio=costo[n]+pesa(t.tratto,t.lungo);ultimo=n;}
            if(n==gb&&costo[n]+pesa(t.tratto,lun[t.tratto]-t.lungo)<meglio){meglio=costo[n]+pesa(t.tratto,lun[t.tratto]-t.lungo);ultimo=n;}
            intorno(n);
            for(int c=testa[n];c>=0;c=dopo[c]){int e=c>>1,o=(c&1)==0?b[e]:a[e];if(chiuso[o]==0)apri(o,costo[n]+pesa(e,lun[e]),c,t,fretta);}
        }
        if(ultimo<0)return "Non trovo una strada a piedi che arrivi lì.";
        // Indietro dalla meta alla partenza, poi in avanti per disegnare.
        Vector v=new Vector();int n=ultimo;while(true){int c=arrivo[n],e=c>>1;if(e==s.tratto&&(costo[n]==pesa(e,(c&1)==0?lun[e]-s.lungo:s.lungo)))break;v.addElement(new Integer(c));n=(c&1)==0?a[e]:b[e];}
        inizio();byte h=tipo[s.tratto];punto(X0,Y0,false,h);punto(s.x<<4,s.y<<4,false,h);int[] w=punti(s.tratto);
        if((arrivo[n]&1)==0)for(int j=s.segmento+1;j<w.length/2;j++)punto(w[2*j]<<4,w[2*j+1]<<4,j==w.length/2-1&&grado(n)>2,h);else for(int j=s.segmento;j>=0;j--)punto(w[2*j]<<4,w[2*j+1]<<4,j==0&&grado(n)>2,h);
        for(int i=v.size()-1;i>=0;i--){int c=((Integer)v.elementAt(i)).intValue(),e=c>>1,z=(c&1)==0?b[e]:a[e];w=punti(e);int l=w.length/2;boolean g=grado(z)>2;for(int j=1;j<l;j++){int r=(c&1)==0?j:l-1-j;punto(w[2*r]<<4,w[2*r+1]<<4,j==l-1&&g,tipo[e]);}}
        w=punti(t.tratto);h=tipo[t.tratto];if(ultimo==ga&&(ultimo!=gb||costo[ultimo]+pesa(t.tratto,t.lungo)==meglio))for(int j=1;j<=t.segmento;j++)punto(w[2*j]<<4,w[2*j+1]<<4,false,h);else for(int j=w.length/2-2;j>t.segmento;j--)punto(w[2*j]<<4,w[2*j+1]<<4,false,h);
        punto(t.x<<4,t.y<<4,false,h);punto(X1,Y1,false,h);finisci();return null;
    }
    private void apri(int n,int c,int via,Presa t,int fretta){
        if(c>=costo[n])return;costo[n]=c;arrivo[n]=via;double dx=nx[n]-t.x,dy=ny[n]-t.y;metti(c+(int)(Math.sqrt(dx*dx+dy*dy)*fretta/100),n);
    }
    private int grado(int n){int g=0;for(int c=testa[n];c>=0;c=dopo[c])g++;return g;}
    private int quanti;
    private void inizio(){quanti=0;px=new int[256];py=new int[256];bivio=new boolean[256];fondo=new byte[256];}
    private void punto(int x,int y,boolean g,int f){
        if(quanti>0&&px[quanti-1]==x&&py[quanti-1]==y){bivio[quanti-1]|=g;return;}
        if(quanti==px.length){int n=quanti*2;px=piu(px,n);py=piu(py,n);fondo=piu(fondo,n);boolean[] o=new boolean[n];System.arraycopy(bivio,0,o,0,quanti);bivio=o;}
        px[quanti]=x;py[quanti]=y;bivio[quanti]=g;fondo[quanti++]=(byte)f;
    }
    private void finisci(){int[] x=new int[quanti],y=new int[quanti];System.arraycopy(px,0,x,0,quanti);System.arraycopy(py,0,y,0,quanti);px=x;py=y;}
}
/** Una strada trovata, con le svolte e il punto a cui si e' arrivati. */
final class Tragitto {
    final int[] px,py;final double[] fin;final double scala;/** Svolte: metri dall'inizio e cosa fare. */final Vector svolte=new Vector();
    double fatti,fuori;private int qui;
    Tragitto(Rete r){
        px=r.px;py=r.py;scala=40075016.7*Math.cos(Math.toRadians(Mate.lat(py[0])))/Mate.MONDO;fin=new double[px.length];
        for(int i=1;i<px.length;i++)fin[i]=fin[i-1]+lungo(i-1,i);
        double ultima=-99;boolean scale=false;
        for(int i=1;i<px.length-1;i++){
            boolean s=r.fondo[i+1]==17;if(s&&!scale)svolta(fin[i],"prendi le scale",4);scale=s;if(!r.bivio[i])continue;
            double d=verso(i,1)-verso(i,-1);while(d>180)d-=360;while(d<-180)d+=360;double q=Math.abs(d);if(q<35||fin[i]-ultima<9)continue;ultima=fin[i];
            String l=d>0?"destra":"sinistra";svolta(fin[i],q>150?"torna indietro":T.u(q<65?"tieni la ":"gira a ",l),q>150?3:d>0?(q<65?1:2):(q<65?-1:-2));
        }
        svolta(totale(),"sei arrivato",9);
    }
    private void svolta(double m,String s,int v){svolte.addElement(new Object[]{new Double(m),s,new Integer(v)});}
    double totale(){return fin[fin.length-1];}
    private double lungo(int i,int j){double x=px[j]-px[i],y=py[j]-py[i];return Math.sqrt(x*x+y*y)*scala;}
    /** Direzione in gradi guardando 12 metri avanti (1) o venendo da 12 metri indietro (-1): i vertici fitti non ingannano. */
    private double verso(int i,int k){int j=i;while(j+k>=0&&j+k<px.length&&Math.abs(fin[j]-fin[i])<12)j+=k;double x=k>0?px[j]-px[i]:px[i]-px[j],y=k>0?py[j]-py[i]:py[i]-py[j];double g=Math.toDegrees(Mate.atan2(x,-y));return g<0?g+360:g;}
    /** Aggiorna i metri fatti e la distanza dalla strada. Guarda prima vicino a dove si era, poi dappertutto. */
    void segui(int x,int y){
        double min=1e18;int m=qui;double f=fatti;
        for(int giro=0;giro<2&&min*scala>40;giro++)for(int i=giro==0?Math.max(0,qui-6):0,z=giro==0?Math.min(px.length-1,qui+40):px.length-1;i<z;i++){
            double ax=px[i],ay=py[i],dx=px[i+1]-ax,dy=py[i+1]-ay,l=dx*dx+dy*dy,t=l==0?0:Math.max(0,Math.min(1,((x-ax)*dx+(y-ay)*dy)/l)),ex=x-ax-t*dx,ey=y-ay-t*dy,d=Math.sqrt(ex*ex+ey*ey);
            if(d<min-1){min=d;m=i;f=fin[i]+t*(fin[i+1]-fin[i]);}
        }
        qui=m;fatti=f;fuori=min*scala;
    }
    /** La prossima svolta: {metri che mancano, testo, verso}. */
    Object[] prossima(){for(int i=0;i<svolte.size();i++){Object[] s=(Object[])svolte.elementAt(i);double d=((Double)s[0]).doubleValue()-fatti;if(d>-4||i==svolte.size()-1)return new Object[]{new Double(Math.max(0,d)),s[1],s[2]};}return null;}
    static String durata(double m){int k=(int)(m/67+.5);return k<1?"1 minuto":k<60?T.u(T.n(k),k==1?" minuto":" minuti"):T.u(T.u(T.n(k/60)," h "),T.n(k%60)," min");}
}
