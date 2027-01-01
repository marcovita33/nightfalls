import javax.microedition.lcdui.Display;
import javax.microedition.midlet.MIDlet;

public final class Nightfalls extends MIDlet {
    Ui ui;
    protected void startApp(){
        Display d=Display.getDisplay(this);
        if(ui==null)ui=new Ui(this,d);
        d.setCurrent(ui);
    }
    protected void pauseApp(){if(ui!=null)ui.gps.pausa();}
    protected void destroyApp(boolean b){if(ui!=null){ui.gps.viaggio.conserva(ui.mem,true);ui.gps.ferma();Radio.spegni();ui.luce(false);}}
    void esci(){destroyApp(true);notifyDestroyed();}
}
