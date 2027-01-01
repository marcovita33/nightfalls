package javax.microedition.io.file;
import java.io.*;import java.util.Enumeration;
public interface FileConnection extends javax.microedition.io.StreamConnection {
    boolean exists();boolean isDirectory();void mkdir()throws IOException;void create()throws IOException;void delete()throws IOException;void truncate(long n)throws IOException;
    long fileSize()throws IOException;long lastModified();Enumeration list()throws IOException;Enumeration list(String filtro,boolean nascosti)throws IOException;String getName();void rename(String n)throws IOException;
    OutputStream openOutputStream(long da)throws IOException;
}
