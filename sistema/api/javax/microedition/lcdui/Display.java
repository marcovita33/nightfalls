package javax.microedition.lcdui;
import java.util.Vector;
import javax.microedition.sistema.Nativo;
import org.teavm.interop.Address;
/** Lo schermo, il tocco e i tasti: un solo giro che disegna quando serve. */
public class Display {
    /** I tasti che Nightfalls non conosce: arrivano al sistema. */
    public interface Tasti{boolean giu(int k);boolean su(int k);}
    static int W=Nativo.largo(),H=Nativo.alto();static final Display unico=new Display();static volatile boolean sporco=true;public static Tasti tasti;
    private Canvas ora;private final Vector dopo=new Vector();
    public static Display getDisplay(javax.microedition.midlet.MIDlet m){return unico;}
    public Displayable getCurrent(){return ora;}
    public void setCurrent(Displayable d){if(!(d instanceof Canvas)||d==ora)return;if(ora!=null)ora.hideNotify();ora=(Canvas)d;ora.showNotify();sporco=true;}
    public boolean vibrate(int ms){return false;}
    public boolean flashBacklight(int ms){return false;}
    public void callSerially(Runnable r){synchronized(dopo){dopo.addElement(r);}}
    /** Non torna mai. */
    public static void gira()throws InterruptedException{
        Image i=Image.createImage(W,H);Graphics g=i.getGraphics();int[] e=new int[3];
        while(true){
            Canvas c=unico.ora;int n=0;
            while(n++<64&&Nativo.evento(Address.ofData(e))!=0){
                int k=e[0],x=e[1],y=e[2];
                try{
                    if(k==1)c.pointerPressed(x,y);else if(k==2)c.pointerDragged(x,y);else if(k==3)c.pointerReleased(x,y);
                    else if(k==4){if(tasti==null||!tasti.giu(x))c.keyPressed(x);}else if(k==5){if(tasti==null||!tasti.su(x))c.keyReleased(x);}
                }catch(Throwable t){Nativo.registra("evento: "+t);t.printStackTrace();}
            }
            while(true){Runnable r;synchronized(unico.dopo){if(unico.dopo.isEmpty())break;r=(Runnable)unico.dopo.elementAt(0);unico.dopo.removeElementAt(0);}try{r.run();}catch(Throwable t){Nativo.registra("dopo: "+t);}}
            if(sporco&&c!=null){
                sporco=false;g.daCapo();try{c.paint(g);}catch(Throwable t){Nativo.registra("disegno: "+t);t.printStackTrace();}
                Nativo.mostra(Address.ofData(i.p),W,H);
            }
            Thread.sleep(n>1?4:15);
        }
    }
}
