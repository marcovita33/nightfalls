package javax.microedition.io;
import java.io.*;
public class Connector {
    public static final int READ=1,WRITE=2,READ_WRITE=3;
    public static Connection open(String u)throws IOException{return open(u,READ_WRITE);}
    public static Connection open(String u,int modo)throws IOException{
        if(!u.startsWith("file:///E:/"))throw new ConnectionNotFoundException(u);
        return new javax.microedition.io.file.Scheda(u.substring(11));
    }
}
