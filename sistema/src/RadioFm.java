/** Posto per il sintonizzatore: finche' manca il suo comando nel nucleo, dice che non c'e'. */
public final class RadioFm implements Sintonia {
    public void apri()throws Exception{throw new java.io.IOException("la radio non ha ancora un comando in Nightfalls OS");}
    public int minima(){return 875000;} public int massima(){return 1080000;} public int cerca(int da){return 0;} public int vai(int f){return 0;} public int segnale(){return 0;}
    public String nome(){return "";} public boolean volume(int p){return false;} public void chiudi(){}
}
