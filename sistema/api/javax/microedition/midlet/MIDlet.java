package javax.microedition.midlet;
public abstract class MIDlet {
    protected MIDlet(){}
    protected abstract void startApp()throws MIDletStateChangeException;protected abstract void pauseApp();protected abstract void destroyApp(boolean b)throws MIDletStateChangeException;
    public final void notifyDestroyed(){}
    public final String getAppProperty(String k){return System.getProperty(k);}
    public final boolean platformRequest(String u)throws javax.microedition.io.ConnectionNotFoundException{throw new javax.microedition.io.ConnectionNotFoundException(u);}
}
