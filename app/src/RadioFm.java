import javax.microedition.amms.control.tuner.*;
import javax.microedition.media.*;
import javax.microedition.media.control.VolumeControl;

/** Separata, come LuciNokia: molti telefoni non offrono il sintonizzatore a Java. Le frequenze sono in centinaia di Hz. */
public final class RadioFm implements Sintonia {
    private static final String FM="fm";private Player p;private TunerControl t;private RDSControl r;
    public void apri()throws Exception{
        p=Manager.createPlayer("capture://radio");p.realize();t=(TunerControl)p.getControl("javax.microedition.amms.control.tuner.TunerControl");
        if(t==null){chiudi();throw new MediaException("manca il sintonizzatore");}
        try{r=(RDSControl)p.getControl("javax.microedition.amms.control.tuner.RDSControl");}catch(Exception e){}
        try{t.setSquelch(true);}catch(Exception e){}p.start();
    }
    public int minima(){int f=t.getMinFreq(FM);return f>0?f:875000;} public int massima(){int f=t.getMaxFreq(FM);return f>0?f:1080000;}
    public int cerca(int da)throws Exception{return t.seek(da,FM,true);}
    public int vai(int f){return t.setFrequency(f,FM);}
    public int segnale(){try{return t.getSignalStrength();}catch(Exception e){return -1;}}
    public String nome(){try{String s=r==null?null:r.getPS();return s==null?"":s.trim();}catch(Exception e){return "";}}
    public boolean volume(int p){VolumeControl v=(VolumeControl)this.p.getControl("VolumeControl");if(v==null)return false;v.setLevel(p);return true;}
    public void chiudi(){try{if(p!=null)p.close();}catch(Exception e){}p=null;}
}
