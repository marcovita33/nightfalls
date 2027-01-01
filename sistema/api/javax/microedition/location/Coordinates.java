package javax.microedition.location;
public class Coordinates{private final double a,o;private final float q;public Coordinates(double x,double y,float z){a=x;o=y;q=z;}public double getLatitude(){return a;}public double getLongitude(){return o;}public float getAltitude(){return q;}}
