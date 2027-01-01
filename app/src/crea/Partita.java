import java.util.*;
import javax.microedition.lcdui.*;

/** Copertina di un gioco. */
final class Titolo extends Vista {
    final Gioco g;private Image i;private String di="";
    Titolo(Gioco a){g=a;}
    void aperta(){if(!di.equals(g.dis)){di=g.dis;i=Figure.img(di,14,false);}}
    void disegna(Graphics c){
        u.testata(c,g.nome);int y=80;c.drawImage(i,u.W/2,y,Graphics.TOP|Graphics.HCENTER);y+=186;String s=g.inizio.length()>0?g.inizio:T.u(Gioco.SCOPO[g.scopo],".");
        Vector r=u.m.righe(s,u.W-48);for(int k=0;k<r.size()&&k<6;k++)u.m.centro(c,(String)r.elementAt(k),T.BIANCO,24,y+k*33,u.W-48);y+=Math.min(6,r.size())*33+12;
        String l=T.u(g.livelli.size()==1?"1 livello, ":T.u(T.n(g.livelli.size())," livelli, "),g.vite==1?"1 vita":T.u(T.n(g.vite)," vite"));u.t.centro(c,l,T.GRIGIO,16,y,u.W-32);if(g.record>0)u.g.centro(c,T.u("Record ",T.n(g.record)),T.LIME,16,y+34,u.W-32);
        u.piede(c,u.sola()?new String[]{"Gioca"}:new String[]{"Modifica","Gioca"},u.sola()?0:1);
    }
    void tocco(int x,int y){int p=u.qualePiede(x,y,u.sola()?1:2);if(p<0)return;if(p==0&&!u.sola()){u.modifica(g);return;}String s=g.manca(0);if(s!=null)u.avvisa(s);else u.apri(new Partita(g,0));}
}
/** Il gioco in corso: mondo sopra, comandi per un dito solo sotto. */
final class Partita extends Vista implements Runnable {
    private static final int ALTO=Mondo.C*12;
    private final Gioco g;private final int primo;private Mondo w;private volatile Thread corre;private volatile boolean pausa,dito;private boolean segnato;private volatile int fx,fy;private int camx,camy;
    private final int[] note=new int[1];
    Partita(Gioco a,int livello){g=a;primo=livello;nuova();}
    private void nuova(){w=new Mondo(g,primo,System.currentTimeMillis());pausa=false;segnato=false;nuovo=false;}
    boolean testata(){return false;}
    boolean vivo(){u.luce(true);return false;}
    int avviso(){return u.H-160;}
    void aperta(){final Thread t=new Thread(this);corre=t;t.start();new Thread(){public void run(){suona(t);}}.start();}
    void nascosta(){ferma();coperta();} void chiusa(){ferma();u.luce(false);} void coperta(){dito=false;if(w.stato==Mondo.GIOCA)pausa=true;}
    private void ferma(){corre=null;synchronized(note){note.notifyAll();}}
    /** I suoni hanno il loro filo: se il telefono li fa attendere, il gioco non si ferma. */
    private void suona(Thread t){while(corre==t){int s;synchronized(note){while(note[0]==0&&corre==t)try{note.wait();}catch(InterruptedException e){}s=note[0];note[0]=0;}if(s==0)return;
        int[] n={0,84,45,72,60,96,76,88,91},d={0,60,250,120,80,30,40,150,300};u.nota(n[s],d[s]);if(s==Mondo.MALE)u.vibra(120);}}
    public void run(){
        Thread io=Thread.currentThread();long prima=System.currentTimeMillis(),resta=0;
        while(corre==io){
            long t=System.currentTimeMillis();resta+=Math.min(200,Math.max(0,t-prima));prima=t;int giri=0;
            // Il mondo va a 30 passi al secondo anche se il disegno e' piu' lento.
            synchronized(w){while(resta>=33&&giri<6){resta-=33;giri++;if(!pausa&&w.stato==Mondo.GIOCA){w.passo(dito?comando(fx,fy):0,dito&&fuoco(fx,fy));if(w.suono>0&&g.suoni)synchronized(note){note[0]=w.suono;note.notifyAll();}}}if(giri==6)resta=0;}
            if((w.stato==Mondo.VINTO||w.stato==Mondo.PERSO)&&!segnato){segnato=true;if(w.punti>g.record){g.record=w.punti;nuovo=true;if(g.v!=null)g.salva(u);}else nuovo=false;}
            u.repaint();u.serviceRepaints();long p=33-(System.currentTimeMillis()-t);try{Thread.sleep(w.stato!=Mondo.GIOCA||pausa?120:Math.max(4,p));}catch(InterruptedException e){}
        }
    }
    private boolean nuovo;
    // ---- comandi: due righe di tre tasti
    private int tasto(int x,int y){int y0=y0();if(y<y0-6)return -1;return Math.min(2,Math.max(0,x*3/u.W))+(y-y0>=(u.H-y0)/2?3:0);}
    private int y0(){return Math.min(Ui.TESTA+ALTO,u.H-120);}
    private static final int[] LATO={Mondo.SX|Mondo.SU,Mondo.SU,Mondo.DX|Mondo.SU,Mondo.SX,0,Mondo.DX},ALTOPAD={0,Mondo.SU,0,Mondo.SX,Mondo.GIU,Mondo.DX};
    private int comando(int x,int y){int k=tasto(x,y);return k<0?0:g.lato?LATO[k]:ALTOPAD[k];}
    private boolean fuoco(int x,int y){int k=tasto(x,y);return g.spara==1&&(g.lato?k==4:k==0||k==2);}
    void giu(int x,int y){fx=x;fy=y;dito=true;} void trascina(int dx,int dy){fx+=dx;fy+=dy;} void rilascia(){dito=false;}
    void tocco(int x,int y){
        dito=false;
        if(pausa||w.stato==Mondo.PERSO||w.stato==Mondo.VINTO){int p=u.qualePiede(x,y,pausa?3:2);if(p==0)u.indietro();else if(pausa&&p==1)synchronized(w){w.rifai();pausa=false;}else if(pausa&&p==2)pausa=false;else if(p==1)synchronized(w){nuova();}return;}
        if(w.stato==Mondo.PARLA){w.continua();return;}
        if(w.stato==Mondo.LIVELLO){String s=g.manca(w.liv+1);if(s!=null){u.avvisa(s);u.indietro();return;}synchronized(w){w.apri(w.liv+1);}return;}
        if(y<Ui.TESTA&&x<80)pausa=true;
    }
    boolean torna(){if(w.stato==Mondo.GIOCA&&!pausa){pausa=true;return true;}return false;}
    void disegna(Graphics c){
        Mondo w=this.w;int W=u.W,C=Mondo.C,fondo=y0(),alto=fondo-Ui.TESTA;
        synchronized(w){
            c.setClip(0,Ui.TESTA,W,alto);c.setColor(Gioco.SFONDI[g.sfondo]);c.fillRect(0,Ui.TESTA,W,alto);
            camx=w.w*C<=W?-(W-w.w*C)/2:Math.max(0,Math.min(w.w*C-W,w.ex+C/2-W/2));camy=w.h*C<=alto?-(alto-w.h*C)/2:Math.max(0,Math.min(w.h*C-alto,w.ey+C/2-alto/2));
            int ox=-camx,oy=Ui.TESTA-camy,x1=Math.min(w.w-1,(camx+W-1)/C),y1=Math.min(w.h-1,(camy+alto-1)/C);
            for(int y=Math.max(0,camy/C);y<=y1;y++)for(int x=Math.max(0,camx/C);x<=x1;x++){int k=w.m[y*w.w+x];if(k>0)c.drawImage(g.cosa(k-1).immagine(false),ox+x*C,oy+y*C,20);}
            for(int i=0;i<w.n;i++)if(w.vivo[i]&&w.ritardo[i]==0){int x=ox+w.x[i],y=oy+w.y[i];if(x>-C&&x<W&&y>-C&&y<u.H)c.drawImage(g.cosa(w.k[i]).immagine(w.dx[i]<0),x,y,20);}
            if(w.lampo/4%2==0)c.drawImage(g.cosa(0).immagine(w.gx<0),ox+w.ex,oy+w.ey,20);
            c.setColor(Ui.BIANCO);for(int i=0;i<w.bv.length;i++)if(w.bv[i])c.fillRect(ox+w.bx[i]-4,oy+w.by[i]-4,8,8);
            c.setClip(0,0,W,u.H);c.setColor(0);c.fillRect(0,0,W,Ui.TESTA);c.setColor(Ui.BORDO);c.fillRect(0,Ui.TESTA-2,W,2);
            u.icona(c,I.INDIETRO,0,false,14,14);cuore(c,58,20);u.g.scrivi(c,T.n(w.vite),T.BIANCO,90,(Ui.TESTA-u.g.alto)/2);
            String p=T.u(T.n(w.punti)," p");u.g.scrivi(c,p,T.LIME,W-14-u.g.largo(p),(Ui.TESTA-u.g.alto)/2);int s=w.restano();if(s>=0)u.g.centro(c,T.u(T.n(s/60),":",T.due(s%60)),s<10?T.LIME:T.BIANCO,130,(Ui.TESTA-u.g.alto)/2,110);else if(g.livelli.size()>1)u.t.centro(c,T.u("Livello ",T.n(w.liv+1)),T.GRIGIO,130,(Ui.TESTA-u.t.alto)/2,110);
        }
        if(pausa)fascia(c,"Pausa",g.nome,new String[]{"Esci","Rifai","Vai"});
        else if(w.stato==Mondo.PERSO)fascia(c,"Fine",punteggio(),new String[]{"Esci","Riprova"});
        else if(w.stato==Mondo.VINTO)fascia(c,"Hai vinto!",punteggio(),new String[]{"Esci","Ancora"});
        else if(w.stato==Mondo.LIVELLO)fascia(c,T.u("Livello ",T.n(w.liv+1)," finito"),punteggio(),null);
        else if(w.stato==Mondo.PARLA)fascia(c,null,w.messaggio,null);
        else comandi(c,fondo);
    }
    private String punteggio(){return T.u(T.n(w.punti),w.punti==1?" punto":" punti",nuovo?", nuovo record!":g.record>0?T.u(", record ",T.n(g.record)):"");}
    private void fascia(Graphics c,String t,String s,String[] b){
        Vector r=u.m.righe(s,u.W-64);int n=Math.min(9,r.size()),h=n*33+(t!=null?46:0)+36+(b==null?22:0),y=Ui.TESTA+(ALTO-h)/2;u.riquadro(c,Ui.LIME,12,y,u.W-24,h);y+=16;if(t!=null){u.g.centro(c,t,T.LIME,20,y,u.W-40);y+=46;}
        for(int i=0;i<n;i++)u.m.centro(c,(String)r.elementAt(i),T.BIANCO,28,y+i*33,u.W-56);if(b!=null){c.setColor(0);c.fillRect(0,y0(),u.W,u.H-y0());u.piede(c,b,b.length-1);}else{u.t.centro(c,"Tocca per continuare",T.GRIGIO,20,y+n*33,u.W-40);c.setColor(0);c.fillRect(0,y0(),u.W,u.H-y0());}
    }
    static void cuore(Graphics c,int x,int y){c.setColor(Ui.ROSSO);c.fillArc(x,y,14,14,0,360);c.fillArc(x+12,y,14,14,0,360);c.fillTriangle(x+1,y+10,x+25,y+10,x+13,y+23);}
    private void comandi(Graphics c,int y){
        c.setColor(0);c.fillRect(0,y,u.W,u.H-y);int w=u.W/3,h=(u.H-y)/2,k=dito?tasto(fx,fy):-1;
        for(int i=0;i<6;i++){int d=g.lato?LATO[i]:ALTOPAD[i];boolean f=g.spara==1&&(g.lato?i==4:i==0||i==2);if(d==0&&!f)continue;boolean q=k==i;int a=i%3*w,b=y+i/3*h;u.smusso(c,q?Ui.LIME:f?0x4A2016:0x2A3216,a+3,b+3,w-6,h-6);int m=a+w/2,n=b+h/2;
            c.setColor(q?0:f?Ui.ROSSO:Ui.LIME);if(f){c.fillArc(m-13,n-13,26,26,0,360);continue;}
            if(d==Mondo.SU)c.fillTriangle(m-20,n+13,m+20,n+13,m,n-15);else if(d==Mondo.GIU)c.fillTriangle(m-20,n-13,m+20,n-13,m,n+15);else if(d==Mondo.SX)c.fillTriangle(m+13,n-20,m+13,n+20,m-15,n);else if(d==Mondo.DX)c.fillTriangle(m-13,n-20,m-13,n+20,m+15,n);
            else if((d&Mondo.SX)!=0)c.fillTriangle(m-15,n-15,m+15,n-15,m-15,n+15);else c.fillTriangle(m+15,n-15,m-15,n-15,m+15,n+15);}
    }
}
