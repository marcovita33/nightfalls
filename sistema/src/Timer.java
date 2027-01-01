/** Al posto di java.util.Timer, che in TeaVM vuole un browser. */
public class Timer {
    private volatile boolean fermo;
    public void schedule(final TimerTask t,final long fra,final long ogni){new Thread(){public void run(){try{Thread.sleep(fra);while(!fermo&&!t.fermo){t.run();if(ogni<=0)return;Thread.sleep(ogni);}}catch(InterruptedException e){}}}.start();}
    public void schedule(TimerTask t,long fra){schedule(t,fra,0);}
    public void cancel(){fermo=true;}
}
abstract class TimerTask implements Runnable{volatile boolean fermo;public abstract void run();public boolean cancel(){fermo=true;return true;}}
