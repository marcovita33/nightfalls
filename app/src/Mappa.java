import java.io.*;
import java.util.*;
import javax.microedition.io.Connector;
import javax.microedition.io.file.FileConnection;
import javax.microedition.lcdui.*;

/** Legge i file NFM1 e i nomi dei luoghi. Il formato e' descritto in tools/mappe/crea.py. */
final class Archivio {
    final String nome;int liv,x0,y0,col,rig;int[] pos;private FileConnection f;private DataInputStream d;private int qui;byte[] tutto;
    Archivio(String n,FileConnection c)throws IOException{nome=n;f=c;inizio();testa();}
    Archivio(byte[] b)throws IOException{nome="0";tutto=b;d=new DataInputStream(new ByteArrayInputStream(b));testa();}
    private void inizio()throws IOException{if(d!=null)d.close();d=f.openDataInputStream();qui=0;}
    private void testa()throws IOException{
        if(d.readInt()!=0x4E464D31)throw new IOException("mappa rovinata");
        liv=d.readUnsignedByte();x0=d.readUnsignedShort();y0=d.readUnsignedShort();col=d.readUnsignedShort();rig=d.readUnsignedShort();
        byte[] b=new byte[(col*rig+1)*4];d.readFully(b);qui=13+b.length;pos=new int[col*rig+1];
        for(int i=0,p=0;i<pos.length;i++,p+=4)pos[i]=(b[p]&255)<<24|(b[p+1]&255)<<16|(b[p+2]&255)<<8|b[p+3]&255;
    }
    byte[] tessera(int x,int y)throws IOException{
        x-=x0;y-=y0;if(x<0||y<0||x>=col||y>=rig)return null;int i=y*col+x,n=pos[i+1]-pos[i];if(n<=0)return null;
        byte[] b=new byte[n];if(tutto!=null){System.arraycopy(tutto,pos[i],b,0,n);return b;}
        if(pos[i]<qui)inizio();salta(d,pos[i]-qui);d.readFully(b);qui=pos[i]+n;return b;
    }
    static void salta(InputStream s,long n)throws IOException{while(n>0){long k=s.skip(n);if(k<=0){if(s.read()<0)throw new EOFException();k=1;}n-=k;}}
    void chiudi(){try{if(d!=null)d.close();}catch(IOException e){}Disco.chiudi(f);}
}
final class Luogo{String nome,provincia;int x,y,peso;}
/** Disegna la mappa in un'immagine piu' grande dello schermo, in un thread a parte. */
final class Mappa implements Runnable {
    static final int M=60,MIN=6,MAX=18;
    final Ui ui;
    /** Centro, in unita' della mappa, e ingrandimento. */
    int cx,cy,zoom=6;String avviso="";boolean lavora;
    private Image davanti,dietro;private int dx,dy,dz=-1,ex,ey,ez=-1;
    private volatile int chiesta,fatta;private boolean partito;
    private Archivio base;private final Vector aperti=new Vector();private final Vector cache=new Vector();private int pieni;
    private Hashtable blocchi;private boolean assente;
    Mappa(Ui u)throws IOException{
        ui=u;cx=Mate.mx(12.4823);cy=Mate.my(41.8955);
        try{String[] s=T.dividi(u.mem.leggi("mappa"),' ');if(s.length==3){cx=Integer.parseInt(s[0]);cy=Integer.parseInt(s[1]);zoom=Integer.parseInt(s[2]);}}catch(NumberFormatException e){}
    }
    String stato(){
        if(ui.disco.radice==null)return "Solo l'Italia in grande: manca la cartella Nightfalls sulla microSD";
        FileConnection c=null;try{c=Disco.apri(T.u(ui.disco.radice,"mappe/luoghi.dat"),Connector.READ);return c.exists()?"Strade e luoghi dalla microSD":"Solo l'Italia in grande: manca Nightfalls/mappe";}catch(Throwable e){return T.u("Non leggibili: ",e.toString());}finally{try{if(c!=null)c.close();}catch(IOException e){}}
    }
    void ricorda(){ui.mem.scrivi("mappa",T.u(T.u(T.n(cx)," ",T.n(cy))," ",T.n(zoom)));}
    void vai(double lat,double lon,int z){cx=Mate.mx(lon);cy=Mate.my(lat);zoom=assente?Math.min(z,11):z;chiedi();}
    void ingrandisci(int k){int z=zoom+k;if(z<MIN||z>(assente?11:MAX))return;zoom=z;chiedi();}
    void sposta(int px,int py){cx-=px<<22-zoom;cy-=py<<22-zoom;cx=Math.max(552000000,Math.min(cx,594000000));cy=Math.max(365000000,Math.min(cy,425000000));}
    synchronized void chiedi(){chiesta++;if(!partito){partito=true;new Thread(this).start();}notifyAll();}
    int sx(int x){return ui.W/2+(x-cx>>22-zoom);}
    int sy(int y){return (Ui.TESTA+ui.H)/2+(y-cy>>22-zoom);}
    void disegna(Graphics c){
        c.setColor(SFONDO);c.fillRect(0,Ui.TESTA,ui.W,ui.H);
        synchronized(this){
            if(davanti!=null&&dz==zoom)c.drawImage(davanti,sx(dx),sy(dy),Graphics.HCENTER|Graphics.VCENTER);
            else if(dietro!=null&&ez==zoom)c.drawImage(dietro,sx(ex),sy(ey),Graphics.HCENTER|Graphics.VCENTER);
        }
    }
    public void run(){
        while(true){
            int mia;synchronized(this){while(chiesta==fatta)try{wait();}catch(InterruptedException e){}mia=chiesta;}
            lavora=true;ui.repaint();
            try{if(rendi(mia))synchronized(this){Image i=davanti;davanti=dietro;dietro=i;dx=ex;dy=ey;dz=ez;ez=-1;}}
            catch(OutOfMemoryError e){cache.removeAllElements();pieni=0;avviso="Memoria insufficiente per questa zona: ingrandisci.";}
            catch(Throwable e){avviso=T.u("Mappa: ",e.toString());}
            fatta=mia;lavora=chiesta!=fatta;ui.repaint();
        }
    }
    // ---- file
    private boolean esiste(String n)throws IOException{
        if(blocchi==null){
            Hashtable h=new Hashtable();DataInputStream d=new DataInputStream(getClass().getResourceAsStream("/blocchi.dat"));
            try{int k=d.readUnsignedShort();while(k-->0){int l=d.readUnsignedByte(),x=d.readUnsignedShort(),y=d.readUnsignedShort();h.put(nome(l,x,y),"");}}finally{d.close();}blocchi=h;
        }
        return blocchi.containsKey(n);
    }
    private static String nome(int l,int x,int y){return T.u(T.u(T.n(l),"_",T.n(x)),"_",T.n(y));}
    private byte[] leggi(int l,int x,int y)throws IOException{
        String k=nome(l,x,y);
        for(int i=0;i<cache.size();i++){Object[] o=(Object[])cache.elementAt(i);if(o[0].equals(k)){cache.removeElementAt(i);cache.addElement(o);return (byte[])o[1];}}
        Archivio a=l==0?base:apri(nome(l,l==1?x>>3:x>>4,l==1?y>>3:y>>4));
        if(a==null)return null;byte[] b=a.tessera(x,y);if(b==null||l==0)return b;
        cache.addElement(new Object[]{k,b});pieni+=b.length;
        while(pieni>1500000&&cache.size()>1){pieni-=((byte[])((Object[])cache.elementAt(0))[1]).length;cache.removeElementAt(0);}
        return b;
    }
    private Archivio apri(String n)throws IOException{
        if(assente||!esiste(n))return null;
        for(int i=0;i<aperti.size();i++){Archivio a=(Archivio)aperti.elementAt(i);if(a.nome.equals(n)){aperti.removeElementAt(i);aperti.addElement(a);return a;}}
        if(ui.disco.radice==null){manca();avviso="Mappa generale. Per le strade serve la cartella Nightfalls sulla microSD.";return null;}
        FileConnection f=null;
        try{
            f=Disco.apri(T.u(T.u(ui.disco.radice,"mappe/"),n,".nfm"),Connector.READ);
            if(!f.exists()){Disco.chiudi(f);manca();avviso="Mappa generale. Per le strade copia la cartella Nightfalls sulla microSD.";return null;}
            Archivio a=new Archivio(n,f);aperti.addElement(a);if(aperti.size()>6){((Archivio)aperti.elementAt(0)).chiudi();aperti.removeElementAt(0);}
            avviso="";return a;
        }catch(SecurityException e){Disco.chiudi(f);manca();avviso="Permesso negato: resta la mappa generale. Tocca qui per riprovare.";return null;}
    }
    /** Senza microSD i dettagli non ci sono: ingrandire oltre mostrerebbe il vuoto. */
    private void manca(){assente=true;if(zoom>11){zoom=11;chiedi();}}
    void riprova(){assente=false;avviso="";synchronized(this){davanti=null;dz=-1;}chiedi();}
    Vector luoghi(String testo)throws IOException{
        String q=T.piega(testo).trim();Vector r=new Vector();if(q.length()<2)return r;
        if(ui.disco.radice==null)throw new IOException("non trovo la microSD");
        FileConnection f=null;DataInputStream d=null;
        try{
            f=Disco.apri(T.u(ui.disco.radice,"mappe/luoghi.dat"),Connector.READ);if(!f.exists())throw new IOException("manca la cartella Nightfalls/mappe sulla microSD");
            d=f.openDataInputStream();if(d.readInt()!=0x4E464C31)throw new IOException("elenco dei luoghi rovinato");
            int n=d.readInt(),b=d.readUnsignedShort(),qui=0,inizio=-1,ultima=0;boolean oltre=false;
            for(int i=0;i<b;i++){String k=d.readUTF();int p=d.readInt();if(i==0)qui=p;if(!oltre){if(k.compareTo(q.length()>24?q.substring(0,24):q)<0){inizio=p;ultima=i;}else{oltre=true;if(inizio<0){inizio=p;ultima=i;}}}}
            Archivio.salta(d,inizio-qui);
            for(int i=ultima*64;i<n&&r.size()<400;i++){
                Luogo l=new Luogo();l.nome=d.readUTF();l.provincia=d.readUTF();l.x=d.readInt();l.y=d.readInt();l.peso=d.readUnsignedByte();
                String k=T.piega(l.nome);if(k.startsWith(q)){if(k.equals(q))l.peso+=40;r.addElement(l);}else if(k.compareTo(q)>0)break;
            }
        }finally{if(d!=null)d.close();Disco.chiudi(f);}
        T.ordina(r,new Confronto(){public boolean prima(Object a,Object b){return ((Luogo)a).peso>((Luogo)b).peso;}});return r;
    }
    // ---- disegno
    static final int SFONDO=0x0B0E06;
    private static final int[] AREE={0,0x14303A,0x141F0B,0x1A290D,0x1D3F4C,0x191C13};
    private static final int[] SPESSO={1,1,2,0,0,0,1,1,1,1,1,1,2,2,3,4,5,6,7};
    private static final int[] TINTA={0x24505F,0x24505F,0x2C6274,0,0,0,0x7C7F74,0x8A7A4A,0x8A7A4A,0x4F7F6A,0x6B5E36,0x37431F,0x6B8038,0x5E7630,0x7D9E2A,0x92BE17,0xA8E000,0xB9FF00,0xB9FF00};
    private static final int[] DA={14,12,7,0,0,0,10,16,14,15,14,15,15,13,11,9,8,7,5};
    private static final int[] FATTORE={3,3,3,3,4,4,5,6,8,11,16,26,40};
    private byte[] b;private int p;
    private int[] px=new int[512],py=new int[512];private int[][] righe=new int[0][];private int[] quante=new int[0];
    private Vector scritte;
    private int vi(){int r=0,s=0,c;do{c=b[p++];r|=(c&127)<<s;s+=7;}while(c<0);return r;}
    private int zz(){int v=vi();return v>>>1^-(v&1);}
    private boolean rendi(int mia)throws IOException{
        if(base==null){
            InputStream s=getClass().getResourceAsStream("/0.nfm");ByteArrayOutputStream o=new ByteArrayOutputStream(160000);byte[] t=new byte[4096];int n;
            try{while((n=s.read(t))>0)o.write(t,0,n);}finally{s.close();}base=new Archivio(o.toByteArray());
        }
        int W=ui.W+2*M,H=ui.H-Ui.TESTA+2*M;
        synchronized(this){if(dietro==null||dietro.getWidth()!=W||dietro.getHeight()!=H)dietro=Image.createImage(W,H);ex=cx;ey=cy;ez=zoom;}
        int z=ez,sh=22-z,ox=ex-(W/2<<sh),oy=ey-(H/2<<sh);Graphics g=dietro.getGraphics();g.setClip(0,0,W,H);g.setColor(SFONDO);g.fillRect(0,0,W,H);
        if(righe.length<H){righe=new int[H][8];quante=new int[H];}
        scritte=new Vector();int l=z<=8?0:z<=12?1:2;
        if(l>0){if(!strato(g,l,z,sh,ox,oy,W,H,mia))return false;}
        if(l==0||assente)if(!strato(g,0,z,sh,ox,oy,W,H,mia))return false;
        g.setClip(0,0,W,H);nomi(g,z,W,H);return chiesta==mia;
    }
    private boolean strato(Graphics g,int l,int z,int sh,int ox,int oy,int W,int H,int mia)throws IOException{
        int t=l==0?23:l==1?20:17,x0=ox>>t,y0=oy>>t,x1=ox+(W<<sh)>>t,y1=oy+(H<<sh)>>t;
        for(int y=y0;y<=y1;y++)for(int x=x0;x<=x1;x++){
            if(chiesta!=mia)return false;
            b=leggi(l,x,y);if(b==null)continue;if(assente&&l>0)return true;
            tessera(g,z,t-12,sh,(x<<t)-ox,(y<<t)-oy,t,W,H);ui.repaint();
        }
        return true;
    }
    private void tessera(Graphics g,int z,int su,int sh,int tx,int ty,int t,int W,int H){
        p=0;String[] nomi=new String[vi()+1];int[] dove=new int[nomi.length];
        for(int i=1;i<nomi.length;i++){int n=vi();dove[i]=p;p+=n;}
        int ax=Math.max(0,tx>>sh),ay=Math.max(0,ty>>sh),bx=Math.min(W,(tx+(1<<t))>>sh),by=Math.min(H,(ty+(1<<t))>>sh),n=vi();
        for(int e=0;e<n;e++){
            int k=b[p++]&255,nome=vi(),q=vi(),x=0,y=0;
            boolean vedi=k<10||k>=30||z>=DA[k-10];
            if(q>px.length){px=new int[q+256];py=new int[q+256];}
            int nx=99999,ny=99999,mx=-99999,my=-99999;
            for(int i=0;i<q;i++){x+=zz();y+=zz();int a=(x<<su)+tx>>sh,c=(y<<su)+ty>>sh;px[i]=a;py[i]=c;if(a<nx)nx=a;if(a>mx)mx=a;if(c<ny)ny=c;if(c>my)my=c;}
            if(!vedi||mx<-20||my<-20||nx>W+20||ny>H+20)continue;
            if(k<10){if(k<AREE.length){g.setClip(ax,ay,bx-ax,by-ay);area(g,AREE[k],q,ax,ay,bx,by);}}
            else if(k<30){
                g.setClip(0,0,W,H);int w=Math.max(1,SPESSO[k-10]*FATTORE[z-6]/10);if(k>=17&&k<=20)w=Math.min(w,3);if(z<11&&k<27&&w>2)w=2;
                g.setColor(TINTA[k-10]);
                if(k>=17&&k<=20&&z>=14)g.setStrokeStyle(Graphics.DOTTED);
                int migl=0,sx=0,sy=0;
                for(int i=1;i<q;i++){
                    int a=px[i-1],c=py[i-1],a2=px[i],c2=py[i];
                    if(Math.max(a,a2)<-20||Math.min(a,a2)>W+20||Math.max(c,c2)<-20||Math.min(c,c2)>H+20)continue;
                    linea(g,a,c,a2,c2,w);int lu=Math.abs(a2-a)+Math.abs(c2-c),u=(a+a2)/2,v=(c+c2)/2;if(lu>migl&&u>0&&v>0&&u<W&&v<H){migl=lu;sx=u;sy=v;}
                }
                g.setStrokeStyle(Graphics.SOLID);
                int min=k==12?12:k==28||k==27||k==26||k==25?14:k==24?15:16;
                if(nome>0&&z>=min&&migl>0&&(k<16||k>16))scritta(nomi,dove,nome,sx,sy,k*4+Math.min(3,migl/40),k);
            }else{
                if(k>=34&&k<37&&z<(k==36?12:15))continue;if(k==31&&z<8||k==32&&z<11||k==33&&z<13)continue;
                scritta(nomi,dove,nome,px[0],py[0],k==37?400:k>=34?(z>=16?120:90)+k:300-k*5,k);
            }
        }
    }
    private void scritta(String[] nomi,int[] dove,int i,int x,int y,int peso,int k){
        if(scritte.size()>700)return;
        if(i>0&&nomi[i]==null)nomi[i]=nome(dove[i]);
        scritte.addElement(new Object[]{i>0?nomi[i]:"",new int[]{x,y,peso,k}});
    }
    /** La lunghezza sta nel byte prima del nome: i nomi non superano 80 byte. */
    private String nome(int s){int n=b[s-1]&127;byte[] c=new byte[n];System.arraycopy(b,s,c,0,n);return Disco.testo(c);}
    private void linea(Graphics g,int a,int c,int a2,int c2,int w){
        if(w<=1){g.drawLine(a,c,a2,c2);return;}
        int dx=a2-a,dy=c2-c;
        if(w<5){int h=w/2;boolean o=Math.abs(dx)>Math.abs(dy);for(int k=-h;k<w-h;k++)if(o)g.drawLine(a,c+k,a2,c2+k);else g.drawLine(a+k,c,a2+k,c2);return;}
        double l=Math.sqrt((double)dx*dx+(double)dy*dy);if(l<1)return;int nx=(int)(-dy*w/(2*l)),ny=(int)(dx*w/(2*l));
        g.fillTriangle(a+nx,c+ny,a-nx,c-ny,a2+nx,c2+ny);g.fillTriangle(a-nx,c-ny,a2+nx,c2+ny,a2-nx,c2-ny);
        g.fillArc(a2-w/2,c2-w/2,w,w,0,360);g.fillArc(a-w/2,c-w/2,w,w,0,360);
    }
    /** Riempie un poligono riga per riga: MIDP sa fare solo triangoli. */
    private void area(Graphics g,int col,int n,int ax,int ay,int bx,int by){
        for(int y=ay;y<by;y++)quante[y]=0;
        for(int i=0,j=n-1;i<n;j=i++){
            int xa=px[j],ya=py[j],xb=px[i],yb=py[i];if(ya==yb)continue;if(ya>yb){int t=xa;xa=xb;xb=t;t=ya;ya=yb;yb=t;}
            int y=Math.max(ya,ay),f=Math.min(yb,by);if(y>=f)continue;
            long passo=((long)(xb-xa)<<16)/(yb-ya),x=((long)xa<<16)+passo*(y-ya)+32768;
            for(;y<f;y++,x+=passo){int q=quante[y];int[] r=righe[y];if(q==r.length){int[] s=new int[q*2];System.arraycopy(r,0,s,0,q);righe[y]=r=s;}int v=(int)(x>>16),k=q;while(k>0&&r[k-1]>v){r[k]=r[k-1];k--;}r[k]=v;quante[y]=q+1;}
        }
        g.setColor(col);
        for(int y=ay;y<by;y++){int[] r=righe[y];for(int i=0;i+1<quante[y];i+=2){int a=Math.max(ax,r[i]),z=Math.min(bx,r[i+1]);if(z>a)g.fillRect(a,y,z-a,1);}}
    }
    private void nomi(Graphics g,int z,int W,int H){
        T.ordina(scritte,new Confronto(){public boolean prima(Object a,Object b){return ((int[])((Object[])a)[1])[2]>((int[])((Object[])b)[1])[2];}});
        Vector occ=new Vector();Hashtable gia=new Hashtable();int messi=0;
        for(int i=0;i<scritte.size()&&messi<60;i++){
            Object[] o=(Object[])scritte.elementAt(i);String s=(String)o[0];int[] v=(int[])o[1];int k=v[3],x=v[0],y=v[1];
            boolean ser=k>=34&&k<37,strada=k<30;T f=k==30||k==37||k==31&&z>=10?ui.m:ui.t;
            if(ser&&(z<17||s.length()==0))s="";else if(s.length()==0||(!ser&&gia.containsKey(s)))continue;
            s=f.taglia(s,220);int w=f.largo(s),h=f.alto-4,a=x-w/2-3,c=ser?y-10:y-h/2;if(ser){a=x-11;w=w>0?w+26:16;}
            if(a<2||c<2||a+w+6>W-2||c+h>H-2)continue;boolean urta=false;
            for(int j=0;j<occ.size()&&!urta;j++){int[] q=(int[])occ.elementAt(j);urta=a<q[2]&&a+w+6>q[0]&&c<q[3]&&c+h>q[1];}
            if(urta)continue;occ.addElement(new int[]{a,c,a+w+6,c+h});gia.put(s,s);messi++;
            if(ser){segno(g,k,x,y);if(s.length()>0)ombra(g,f,s,T.GRIGIO,x+13,y-f.alto/2);}
            else ombra(g,f,s,strada?(k<16?T.GRIGIO:T.BIANCO):k<=31||k==37?T.BIANCO:T.GRIGIO,a+3,c-2);
        }
    }
    private static void ombra(Graphics g,T f,String s,int col,int x,int y){f.scrivi(g,s,T.NERO,x-1,y-1);f.scrivi(g,s,T.NERO,x+1,y+1);f.scrivi(g,s,T.NERO,x+1,y-1);f.scrivi(g,s,T.NERO,x-1,y+1);f.scrivi(g,s,col,x,y);}
    static void segno(Graphics g,int k,int x,int y){
        g.setColor(0);g.fillRect(x-10,y-10,20,20);
        if(k==34){g.setColor(0x58C7E8);g.fillArc(x-6,y-3,12,12,0,360);g.fillTriangle(x-5,y+1,x+5,y+1,x,y-9);}
        else{g.setColor(k==36?0xFF5A3C:0x49D17D);g.fillRect(x-8,y-8,16,16);g.setColor(0xffffff);g.fillRect(x-2,y-6,4,12);g.fillRect(x-6,y-2,12,4);}
    }
}
