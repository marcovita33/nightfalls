package javax.microedition.io.file;
import java.util.*;
public class FileSystemRegistry{public static Enumeration listRoots(){Vector v=new Vector();if(Scheda.presente())v.addElement("E:/");return v.elements();}}
