import java.util.Vector;
import javax.microedition.lcdui.*;

/** Tutta l'interfaccia è disegnata qui: nessuna schermata usa il tema del telefono. */
final class Schermo extends Canvas implements Runnable {
    static final int NERO=0,LIME=0xB9FF00,BORDO=0x3C4A12,FONDO=0x11150A,GRIGIO=0xA3AB8F;
    static final int INIZIO=0,LAVORO=1,GPS=2,ESITO=3;
    final Prova app;final Display display;
    final Vector[] righe=new Vector[3];
    final Misure misure;final Satelliti gps;
    Testo t,g;Image logo;String guasto;
    int vista=INIZIO,lavoro;String stato="",avviso="";
    int W,H;volatile boolean fuoriGps;
    Schermo(Prova a,Display d){
        app=a;display=d;misure=new Misure(this);gps=new Satelliti(this);
        setFullScreenMode(true);
        try{t=new Testo("testo");g=new Testo("titolo");logo=Image.createImage("/logo.png");}
        catch(Throwable e){guasto=e.toString();}
    }
    void stato(String s){stato=s;repaint();}
    int fluidita(){
        long t0=System.currentTimeMillis(),x;int n=0;
        do{repaint();serviceRepaints();n++;x=System.currentTimeMillis()-t0;}while(x<1200);
        return (int)(n*1000L/x);
    }
    void avvia(int k){if(vista==LAVORO)return;lavoro=k;vista=LAVORO;stato="Preparazione";repaint();new Thread(this).start();}
    public void run(){
        int k=lavoro;
        try{
            if(k==0)misure.telefono();
            else if(k==1)misure.microsd();
            else if(k==2){
                gps.avvia();fuoriGps=false;vista=GPS;repaint();
                while(vista==GPS&&!fuoriGps){repaint();try{Thread.sleep(1000);}catch(InterruptedException e){}}
                righe[2]=gps.rapporto();gps.stop();vista=INIZIO;repaint();return;
            }else if(k==3){avviso=misure.salva(testo());vista=ESITO;repaint();return;}
        }catch(Throwable e){Vector v=new Vector();v.addElement(e.toString());if(k<3)righe[k]=v;}
        vista=INIZIO;repaint();
    }
    String testo(){
        StringBuffer s=new StringBuffer("Nightfalls Prova 0.1\r\n");
        for(int i=0;i<3;i++)if(righe[i]!=null)for(int j=0;j<righe[i].size();j++)s.append((String)righe[i].elementAt(j)).append("\r\n");
        return s.toString();
    }
    void smusso(Graphics c,int col,int x,int y,int w,int h){
        int s=10;c.setColor(col);c.fillRect(x+s,y,w-2*s,h);c.fillRect(x,y+s,s,h-2*s);c.fillRect(x+w-s,y+s,s,h-2*s);
        c.fillTriangle(x+s,y,x,y+s,x+s,y+s);c.fillTriangle(x+w-s,y,x+w,y+s,x+w-s,y+s);
        c.fillTriangle(x+s,y+h,x,y+h-s,x+s,y+h-s);c.fillTriangle(x+w-s,y+h,x+w,y+h-s,x+w-s,y+h-s);
    }
    void centro(Graphics c,Testo f,String s,int col,int x,int y,int w){f.scrivi(c,s,col,x+(w-f.largo(s))/2,y);}
    void pulsante(Graphics c,String s,boolean forte,int x,int w){
        smusso(c,forte?LIME:BORDO,x,H-70,w,58);centro(c,g,s,forte?Testo.NERO:Testo.BIANCO,x,H-70+(58-g.alto)/2,w);
    }
    int passo(){return 92;}
    int primo(){return 212;}
    protected void sizeChanged(int w,int h){repaint();}
    protected void paint(Graphics c){
        W=getWidth();H=getHeight();c.setColor(NERO);c.fillRect(0,0,W,H);
        if(guasto!=null){c.setColor(0xffffff);c.drawString(guasto,4,40,Graphics.TOP|Graphics.LEFT);return;}
        if(vista==INIZIO)inizio(c);else if(vista==LAVORO)lavoro(c);else if(vista==GPS)gps(c);else esito(c);
    }
    void inizio(Graphics c){
        c.drawImage(logo,W/2,16,Graphics.TOP|Graphics.HCENTER);
        t.blocco(c,"App di prova. Tocca le tre prove nell'ordine, poi apri i risultati.",Testo.GRIGIO,16,102,W-32,26);
        String[] a={"1. Telefono","2. microSD","3. Satelliti"},b={"Circa 15 secondi","Usa un file temporaneo di 2 MB","All'aperto, per 5 minuti"};
        for(int i=0;i<3;i++){
            int y=primo()+i*passo();boolean ok=righe[i]!=null;
            smusso(c,ok?LIME:BORDO,12,y,W-24,82);smusso(c,NERO,14,y+2,W-28,78);
            g.scrivi(c,a[i],Testo.BIANCO,30,y+10);t.scrivi(c,b[i],Testo.GRIGIO,30,y+44);
            if(ok)t.scrivi(c,"Fatto",Testo.LIME,W-32-t.largo("Fatto"),y+16);
        }
        pulsante(c,"Esci",false,12,100);pulsante(c,"Vedi risultati",true,120,W-132);
    }
    void lavoro(Graphics c){
        c.drawImage(logo,W/2,150,Graphics.TOP|Graphics.HCENTER);
        centro(c,g,stato,Testo.LIME,0,270,W);
        t.blocco(c,lavoro==1||lavoro==3?"Se il Nokia chiede il permesso, consenti e conta quante volte lo chiede.":"Non toccare il telefono.",Testo.BIANCO,24,325,W-48,28);
    }
    static int radice(int v){int r=0;while((r+1)*(r+1)<=v)r++;return r;}
    void gps(Graphics c){
        g.scrivi(c,"Satelliti",Testo.BIANCO,16,14);String s=Testo.u(Testo.n(gps.secondi())," s");
        g.scrivi(c,s,Testo.LIME,W-16-g.largo(s),14);c.setColor(LIME);c.fillRect(0,56,W,2);
        if(gps.errore!=null){t.blocco(c,gps.errore,Testo.BIANCO,16,90,W-32,28);pulsante(c,"Chiudi",true,12,W-24);return;}
        Vector v=gps.visti;int cx=W/2,cy=182,r=106;
        c.setColor(BORDO);c.drawArc(cx-r,cy-r,2*r,2*r,0,360);c.drawArc(cx-r/2,cy-r/2,r,r,0,360);c.drawLine(cx-r,cy,cx+r,cy);c.drawLine(cx,cy-r,cx,cy+r);
        centro(c,t,"N",Testo.BIANCO,cx-20,cy-r-2,40);
        for(int i=0;i<v.size();i++){
            int[] k=(int[])v.elementAt(i);if(k[1]<0||k[2]<0)continue;
            double a=Math.toRadians(k[2]);int d=(90-k[1])*r/90,x=cx+(int)(Math.sin(a)*d),y=cy-(int)(Math.cos(a)*d);
            boolean forte=k[3]>0;c.setColor(forte?LIME:BORDO);c.fillArc(x-14,y-14,28,28,0,360);
            centro(c,t,Testo.n(k[0]%1000),forte?Testo.NERO:Testo.BIANCO,x-14,y-t.alto/2,28);
        }
        int n=Math.min(12,v.size()),base=390;
        for(int i=0;i<n;i++){
            int[] k=(int[])v.elementAt(i);int lw=(W-32)/n,h=Math.max(3,Math.min(60,Math.max(0,k[3])*60/50));
            c.setColor(k[3]>0?LIME:BORDO);c.fillRect(16+i*lw,base-h,Math.min(lw-4,34),h);
            centro(c,t,Testo.n(k[0]%1000),Testo.BIANCO,16+i*lw,base+2,Math.min(lw-4,34));
        }
        if(n==0)t.blocco(c,gps.conNmea?"Dati ricevuti, nessun satellite per ora.":"Il telefono non ha ancora dato la lista dei satelliti.",Testo.GRIGIO,16,322,W-32,26);
        int y=428;
        t.scrivi(c,new StringBuffer("Visti ").append(v.size()).append("   Usati ").append(gps.usati<0?"?":Testo.n(gps.usati)).append("   Letture ").append(gps.letture).toString(),Testo.BIANCO,16,y);
        t.scrivi(c,gps.valide>0?new StringBuffer("Posizione trovata, precisione ").append(Float.isNaN(gps.precisione)?"ignota":Testo.u(Testo.n((long)gps.precisione)," m")).toString():"Posizione non ancora trovata",gps.valide>0?Testo.LIME:Testo.GRIGIO,16,y+28);
        t.blocco(c,"Resta fermo all'aperto. Premi Fine quando trova la posizione o dopo 5 minuti.",Testo.GRIGIO,16,y+58,W-32,24);
        pulsante(c,"Fine",true,12,W-24);
    }
    void esito(Graphics c){
        g.scrivi(c,"Risultati",Testo.BIANCO,16,10);c.setColor(LIME);c.fillRect(0,48,W,2);int y=56;boolean vuoto=true;
        for(int i=0;i<3;i++)if(righe[i]!=null){vuoto=false;for(int j=0;j<righe[i].size();j++)y=t.blocco(c,(String)righe[i].elementAt(j),(j==0)?Testo.LIME:Testo.BIANCO,12,y,W-24,24);y+=6;}
        if(vuoto)t.blocco(c,"Fai prima almeno una prova.",Testo.GRIGIO,16,80,W-32,28);
        if(avviso.length()>0){c.setColor(FONDO);c.fillRect(0,H-134,W,134);t.blocco(c,avviso,Testo.LIME,12,H-130,W-24,25);}
        pulsante(c,"Indietro",false,12,130);pulsante(c,"Salva TXT",true,150,W-162);
    }
    protected void pointerReleased(int x,int y){
        boolean giu=y>=H-76;
        if(vista==INIZIO){
            if(giu){if(x<116)app.esci();else{avviso="";vista=ESITO;repaint();}return;}
            int k=y-primo();if(k>=0&&k/passo()<3)avvia(k/passo());
        }else if(vista==GPS){if(giu)fuoriGps=true;}
        else if(vista==ESITO&&giu){if(x<146){vista=INIZIO;repaint();}else avvia(3);}
    }
}
