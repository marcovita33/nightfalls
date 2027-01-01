package javax.microedition.media;
import javax.microedition.sistema.Nativo;
public final class Manager {
    public static void playTone(int n,int ms,int volume)throws MediaException{Nativo.nota(n,ms);}
    public static Player createPlayer(String u)throws java.io.IOException,MediaException{throw new MediaException("non c'e' in Nightfalls OS");}
}
