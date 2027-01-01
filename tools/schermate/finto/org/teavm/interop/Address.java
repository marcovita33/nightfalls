package org.teavm.interop;
/** Sul PC un «puntatore» e' un vettore Java con una posizione. */
public final class Address {
    public final Object dati; public final int da;
    private Address(Object d, int i) { dati = d; da = i; }
    public static Address ofData(byte[] b) { return new Address(b, 0); }
    public static Address ofData(int[] b) { return new Address(b, 0); }
    public Address add(int n) { return new Address(dati, da + n); }
}
