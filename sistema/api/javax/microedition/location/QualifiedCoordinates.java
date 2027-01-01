package javax.microedition.location;
public class QualifiedCoordinates extends Coordinates{private final float e;QualifiedCoordinates(double a,double o,float q,float r){super(a,o,q);e=r;}public float getHorizontalAccuracy(){return e;}}
