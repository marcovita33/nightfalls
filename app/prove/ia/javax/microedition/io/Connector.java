package javax.microedition.io;
import java.io.*;import java.lang.reflect.*;import javax.microedition.io.file.FileConnection;
/** Finta microSD per le prove su PC: apre i file veri. */
public class Connector {
    public static final int READ=1,WRITE=2,READ_WRITE=3;public static int aperti,attesa=Integer.getInteger("attesa",0).intValue();
    public static Connection open(String u,int m)throws IOException{
        final File f=new File(u.substring(7));aperti++;try{Thread.sleep(attesa);}catch(InterruptedException e){}if(!f.exists())throw new IOException("manca "+f);
        return (Connection)Proxy.newProxyInstance(Connector.class.getClassLoader(),new Class[]{FileConnection.class},new InvocationHandler(){public Object invoke(Object p,Method k,Object[] a)throws Throwable{
            if(k.getName().equals("openDataInputStream"))return new DataInputStream(new FileInputStream(f));if(k.getName().equals("exists"))return Boolean.valueOf(f.exists());return null;}});
    }
}
