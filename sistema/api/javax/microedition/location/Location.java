package javax.microedition.location;
public class Location {
    public static final int MTA_ASSISTED=0x40000;QualifiedCoordinates q;float vel=Float.NaN,rotta=Float.NaN;long quando;String nmea;
    public int getLocationMethod(){return 0;} public boolean isValid(){return q!=null;} public QualifiedCoordinates getQualifiedCoordinates(){return q;}
    public float getSpeed(){return vel;} public float getCourse(){return rotta;} public long getTimestamp(){return quando;} public String getExtraInfo(String t){return t.endsWith("nmea")?nmea:null;}
}
