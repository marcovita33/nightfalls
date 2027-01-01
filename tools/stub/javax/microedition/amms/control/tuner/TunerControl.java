package javax.microedition.amms.control.tuner;
import javax.microedition.media.*;
public interface TunerControl extends Control {
    int MONO=1,STEREO=2,AUTO=3;String MODULATION_FM="fm";
    int getMinFreq(String m);int getMaxFreq(String m);int setFrequency(int f,String m);int getFrequency();int seek(int f,String m,boolean su)throws MediaException;
    boolean getSquelch();void setSquelch(boolean s)throws MediaException;int getSignalStrength()throws MediaException;void setStereoMode(int m);
}
