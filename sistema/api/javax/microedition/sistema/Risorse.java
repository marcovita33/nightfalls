package javax.microedition.sistema;
import java.io.*;
/** I file che sul Nokia con Symbian stanno nel JAR: qui sono in /dati. */
public final class Risorse {
    public static InputStream apri(String n){try{return new Flusso(n.startsWith("/")?"/dati"+n:"/dati/"+n);}catch(IOException e){return null;}}
    public static byte[] tutto(String n)throws IOException{
        InputStream f=apri(n);if(f==null)throw new IOException("manca "+n);
        try{byte[] b=new byte[f.available()];int k=0,r;while(k<b.length&&(r=f.read(b,k,b.length-k))>0)k+=r;return b;}finally{f.close();}
    }
}
