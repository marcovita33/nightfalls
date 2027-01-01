import java.util.*;
import javax.microedition.lcdui.*;
import javax.microedition.media.Manager;

/** Lo schermo: tiene la pila delle viste, il tocco e i pezzi grafici comuni. Lo usano Nightfalls e le app create sul telefono (app/miniapp). */
abstract class Telaio extends Canvas {
    static final int NERO=0,LIME=0xB9FF00,BORDO=0x3C4A12,FONDO=0x161B0D,GRIGIO=0xA3AB8F,BIANCO=0xF1F3E8,ROSSO=0xFF5A3C;
    static final int TESTA=60,PIEDE=80;
    final Display display;
    T t,m,g,num;Image logo;final Image[][] icone=new Image[3][2];String guasto;
    Memoria mem;Disco disco;
    int W=360,H=640;
    private final Stack pila=new Stack();
    private int sx,sy,ux,uy;private boolean mosso,lungo;private long quando;private Timer orologio;
    private String avviso="";private long finoA;
    Telaio(Display d){display=d;setFullScreenMode(true);W=getWidth();H=getHeight();}
    void caratteri(boolean grandi)throws java.io.IOException{
        t=new T("testo");m=new T("medio");g=new T("titolo");num=new T("numeri");
        for(int i=0;i<3;i++)for(int j=0;j<(grandi?2:1);j++)icone[i][j]=Image.createImage(T.u("/icone",T.n(i),T.u(j==0?"p":"g",".png")));
    }
    void avvia(){orologio=new Timer();orologio.schedule(new Battito(this),500,500);}
    /** Controlli propri dell'app, due volte al secondo. */
    void controlla(){}
    abstract String nomeApp();
    /** true dentro un'app installata da sola, false in Nightfalls. */
    abstract boolean sola();
    abstract void modifica(Gioco g);
    abstract void righeApp(Elenco e,App a);abstract void scegliApp(App a,char k);
    void battito(){
        if(!mosso&&!lungo&&quando>0&&System.currentTimeMillis()-quando>650){lungo=true;Vista v=vista();if(v!=null&&v.premuto(ux,uy)){repaint();}else lungo=false;}
        controlla();
        Vista v=vista();if(v!=null&&v.vivo())repaint();
        if(finoA>0&&System.currentTimeMillis()>finoA){finoA=0;repaint();}
    }
    // ---- navigazione
    Vista vista(){return pila.empty()?null:(Vista)pila.peek();}
    void apri(Vista v){Vista p=vista();if(p!=null)p.nascosta();v.u=(Ui)this;pila.push(v);v.aperta();repaint();}
    void indietro(){
        if(pila.size()<=1||vista().torna())return;
        ((Vista)pila.pop()).chiusa();vista().aperta();repaint();
    }
    void sostituisci(Vista v){((Vista)pila.pop()).chiusa();v.u=(Ui)this;pila.push(v);v.aperta();repaint();}
    void inizio(){while(pila.size()>1)((Vista)pila.pop()).chiusa();vista().aperta();repaint();}
    /** Chiude la vista in cima, anche se la freccia serve ad altro. */
    void chiudi(String s){((Vista)pila.pop()).chiusa();vista().aperta();if(s!=null)avvisa(s);repaint();}
    boolean grande(){return mem.leggi("grande").equals("1");}
    void avvisa(String s){avviso=s;finoA=System.currentTimeMillis()+3500;repaint();}
    void bip(){try{AlertType.CONFIRMATION.playSound(display);}catch(Throwable e){}}
    void nota(int n,int ms){try{Manager.playTone(n,ms,100);}catch(Throwable e){}}
    void vibra(int ms){try{display.vibrate(ms);}catch(Throwable e){}}
    /** Tiene accesa la luce, se il telefono ha l'interfaccia Nokia. */
    void luce(boolean si){try{((Luci)Class.forName("LuciNokia").newInstance()).accendi(si);}catch(Throwable e){}}
    // ---- tocco
    protected void pointerPressed(int x,int y){sx=ux=x;sy=uy=y;mosso=lungo=false;quando=System.currentTimeMillis();Vista v=vista();if(v!=null)v.giu(x,y);}
    protected void pointerDragged(int x,int y){
        if(!mosso&&Math.abs(x-sx)<14&&Math.abs(y-sy)<14)return;
        Vista v=vista();if(v==null||lungo)return;
        mosso=true;v.trascina(x-ux,y-uy);ux=x;uy=y;repaint();
    }
    protected void pointerReleased(int x,int y){
        Vista v=vista();quando=0;if(v==null||lungo){repaint();return;}
        if(mosso)v.rilascia();else{finoA=0;if(y<TESTA&&v.testata()&&x<70)indietro();else if(y<TESTA&&v.testata()&&x>W-64&&pila.size()>2)inizio();else v.tocco(sx,sy);}
        repaint();
    }
    protected void keyPressed(int k){
        Vista v=vista();if(v==null)return;int a=0;try{a=getGameAction(k);}catch(IllegalArgumentException e){}
        if(k==-7||k==-11)indietro();else if(a==UP)v.trascina(0,120);else if(a==DOWN)v.trascina(0,-120);
        repaint();
    }
    protected void sizeChanged(int w,int h){W=w;H=h;repaint();}
    protected void hideNotify(){quando=0;Vista v=vista();if(v!=null)v.coperta();}
    // ---- disegno
    protected void paint(Graphics c){
        W=getWidth();H=getHeight();c.setColor(NERO);c.fillRect(0,0,W,H);
        Vista v=vista();
        if(guasto!=null||v==null){c.setColor(0xffffff);c.drawString(T.u(nomeApp()," non parte."),8,40,20);c.drawString(guasto==null?"":guasto,8,70,20);return;}
        try{v.disegna(c);}catch(Throwable e){c.setClip(0,0,W,H);c.setColor(0xffffff);c.drawString(e.toString(),8,90,20);}
        c.setClip(0,0,W,H);
        if(finoA>0){
            Vector r=t.righe(avviso,W-56);int h=r.size()*28+20,y=v.avviso()-h-8;smusso(c,LIME,12,y,W-24,h);
            for(int i=0;i<r.size();i++)t.scrivi(c,(String)r.elementAt(i),T.NERO,28,y+10+i*28);
        }
    }
    void smusso(Graphics c,int col,int x,int y,int w,int h){
        int s=10;c.setColor(col);c.fillRect(x+s,y,w-2*s,h);c.fillRect(x,y+s,w,h-2*s);
        c.fillTriangle(x+s,y,x,y+s,x+s,y+s);c.fillTriangle(x+w-s,y,x+w,y+s,x+w-s,y+s);
        c.fillTriangle(x+s,y+h,x,y+h-s,x+s,y+h-s);c.fillTriangle(x+w-s,y+h,x+w,y+h-s,x+w-s,y+h-s);
    }
    void riquadro(Graphics c,int bordo,int x,int y,int w,int h){smusso(c,bordo,x,y,w,h);smusso(c,NERO,x+2,y+2,w-4,h-4);}
    void g2(Graphics c,String s,int x,int y,int max){m.scrivi(c,m.taglia(s,max),T.BIANCO,x,y);}
    void icona(Graphics c,int n,int col,boolean grande,int x,int y){int d=grande?54:30;c.drawRegion(icone[col][grande?1:0],n*d,0,d,d,0,x,y,20);}
    void testata(Graphics c,String s){
        c.setColor(NERO);c.fillRect(0,0,W,TESTA);icona(c,I.INDIETRO,0,false,14,14);
        boolean casa=pila.size()>2;g.scrivi(c,g.taglia(s,W-(casa?124:76)),T.BIANCO,58,(TESTA-g.alto)/2);
        if(casa)icona(c,I.CASA,1,false,W-44,14);
        c.setColor(LIME);c.fillRect(0,TESTA-2,W,2);
    }
    /** Pulsanti in basso. forte: indice di quello lime. */
    void piede(Graphics c,String[] s,int forte){
        c.setColor(NERO);c.fillRect(0,H-PIEDE,W,PIEDE);
        int n=s.length,w=(W-16)/n;
        for(int i=0;i<n;i++){boolean f=i==forte;smusso(c,f?LIME:BORDO,12+i*w,H-69,w-8,57);g.centro(c,s[i],f?T.NERO:T.BIANCO,14+i*w,H-69+(57-g.alto)/2,w-12);}
    }
    int qualePiede(int x,int y,int n){if(y<H-PIEDE+4)return -1;int i=(x-8)*n/(W-16);return i<0?0:i>=n?n-1:i;}
}
final class Battito extends TimerTask{final Telaio u;Battito(Telaio x){u=x;}public void run(){try{u.battito();}catch(Throwable e){}}}
interface Luci{void accendi(boolean si);}
/** Numeri delle icone nella striscia icone*.png. */
final class I {
    static final int GPS=0,MEMORIA=1,MANUALI=2,STRUMENTI=3,INDIETRO=4,AVANTI=5,CASA=6,CERCA=7,CROCE=8,ACQUA=9,LUCE=10,RADIO=11,MAPPA=12,TEL=13,WIKI=14,
        CALC=15,CONV=16,TORCIA=17,SOS=18,SOLE=19,TEMPO=20,LISTA=21,NOTA=22,FILE=23,PIU=24,IA=25,CARTELLA=26,FARMACIA=27,SCATOLA=28,FOTO=29,DIARIO=30,BATTERIA=31,TRASMETTI=32;
    static final String[] NOMI={"gps","mem","man","tool","back","next","home","cerca","cross","acqua","luce","radio","map","tel","wiki"};
    static int da(String s){for(int i=0;i<NOMI.length;i++)if(NOMI[i].equals(s))return i;return MANUALI;}
}
abstract class Vista {
    Ui u;
    void aperta(){} void nascosta(){} void chiusa(){}
    /** Il telefono ha messo qualcos'altro davanti all'app. */
    void coperta(){}
    boolean testata(){return true;} boolean vivo(){return false;}
    abstract void disegna(Graphics c);
    void giu(int x,int y){} void tocco(int x,int y){} void trascina(int dx,int dy){} void rilascia(){}
    boolean premuto(int x,int y){return false;}
    /** true se la freccia indietro e' servita dentro la vista. */
    boolean torna(){return false;}
    /** Dove finiscono in basso gli avvisi. */
    int avviso(){return u.H-Ui.PIEDE;}
}
