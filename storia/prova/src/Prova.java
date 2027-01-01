import javax.microedition.lcdui.Display;
import javax.microedition.midlet.MIDlet;

/** App di prova: misura che cosa regge il telefono prima di costruire Nightfalls. */
public final class Prova extends MIDlet {
    Schermo ui;
    protected void startApp(){
        Display d=Display.getDisplay(this);
        if(ui==null)ui=new Schermo(this,d);
        d.setCurrent(ui);
    }
    protected void pauseApp(){}
    protected void destroyApp(boolean b){if(ui!=null)ui.gps.stop();}
    void esci(){destroyApp(true);notifyDestroyed();}
}
