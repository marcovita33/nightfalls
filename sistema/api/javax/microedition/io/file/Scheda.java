package javax.microedition.io.file;
import java.io.*;
import java.util.*;
import javax.microedition.sistema.*;
import org.teavm.interop.Address;
/** Un file o una cartella della microSD, che Linux monta in /sd. */
public final class Scheda implements FileConnection {
    private String nome;private byte[] z;
    public Scheda(String n)throws IOException{if(!presente())throw new IOException("manca la microSD");for(int p=0;p>=0;){int q=n.indexOf('/',p);if((q<0?n.substring(p):n.substring(p,q)).equals(".."))throw new IOException("nome non valido");p=q<0?-1:q+1;}usa(n);}
    private void usa(String n){while(n.endsWith("/"))n=n.substring(0,n.length()-1);nome=n;z=Nativo.z("/sd/"+n);}
    private Address a(){return Address.ofData(z);}
    public static boolean presente(){return Nativo.cartella(Address.ofData(Nativo.z("/sd/.")))==1;}
    private static void ok(int r,String s)throws IOException{if(r<0)throw new IOException(s);}
    public boolean exists(){return Nativo.cartella(a())>=0;}
    public boolean isDirectory(){return Nativo.cartella(a())==1;}
    public void mkdir()throws IOException{ok(Nativo.crea(a()),"cartella non creata");}
    public void create()throws IOException{if(exists())throw new IOException("esiste gia'");int f=Nativo.apri(a(),1);ok(f,"file non creato");Nativo.chiudi(f);}
    public void delete()throws IOException{ok(Nativo.elimina(a()),"file non eliminato");}
    public void truncate(long n)throws IOException{if(n!=0)throw new IOException("si puo' solo svuotare");int f=Nativo.apri(a(),1);ok(f,"file non svuotato");Nativo.chiudi(f);}
    public long fileSize(){return Nativo.misura(a());}
    public long lastModified(){return 0;}
    public String getName(){return nome.substring(nome.lastIndexOf('/')+1);}
    public void rename(String n)throws IOException{String s=nome.substring(0,nome.lastIndexOf('/')+1)+n;ok(Nativo.rinomina(a(),Address.ofData(Nativo.z("/sd/"+s))),"nome non cambiato");usa(s);}
    public Enumeration list()throws IOException{return list(null,false);}
    public Enumeration list(String filtro,boolean nascosti)throws IOException{
        byte[] b=new byte[65536];int n;while((n=Nativo.elenca(a(),Address.ofData(b),b.length))==-2)b=new byte[b.length*2];ok(n,"la cartella non si legge");
        Vector v=new Vector();for(int i=0,p=0;i<n;i++)if(b[i]==0){v.addElement(new String(b,p,i-p,"UTF-8"));p=i+1;}return v.elements();
    }
    public InputStream openInputStream()throws IOException{return new Flusso("/sd/"+nome);}
    public DataInputStream openDataInputStream()throws IOException{return new DataInputStream(openInputStream());}
    public OutputStream openOutputStream()throws IOException{return new Uscita(Nativo.apri(a(),2));}
    public OutputStream openOutputStream(long da)throws IOException{return new Uscita(Nativo.apri(a(),3));}
    public DataOutputStream openDataOutputStream()throws IOException{return new DataOutputStream(openOutputStream());}
    public void close(){}
}
final class Uscita extends OutputStream {
    private int f;private final byte[] uno=new byte[1];
    Uscita(int x)throws IOException{f=x;if(x<0)throw new IOException("il file non si apre per scrivere");}
    public void write(int c)throws IOException{uno[0]=(byte)c;write(uno,0,1);}
    public void write(byte[] b,int o,int n)throws IOException{if(o<0||n<0||n>b.length-o)throw new IndexOutOfBoundsException();if(f<0)throw new IOException("chiuso");while(n>0){int k=Nativo.scrivi(f,Address.ofData(b).add(o),n);if(k<=0)throw new IOException("scrittura non riuscita");o+=k;n-=k;}}
    public void close(){if(f>=0)Nativo.chiudi(f);f=-1;}
}
