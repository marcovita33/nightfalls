package javax.microedition.sistema;
import java.io.*;
import org.teavm.interop.Address;
public final class Flusso extends InputStream {
    private int f;private int resto;private final byte[] blocco=new byte[4096];private int qui,fine;
    public Flusso(String nome)throws IOException{byte[] n=Nativo.z(nome);resto=Nativo.misura(Address.ofData(n));f=resto<0?-1:Nativo.apri(Address.ofData(n),0);if(f<0)throw new IOException("il file non si apre: "+nome);}
    private boolean riempi()throws IOException{if(f<0)throw new IOException("chiuso");qui=0;fine=Nativo.leggi(f,Address.ofData(blocco),blocco.length);if(fine<0){fine=0;throw new IOException("lettura non riuscita");}return fine>0;}
    public int read()throws IOException{if(qui>=fine&&!riempi())return -1;resto--;return blocco[qui++]&255;}
    public int read(byte[] b,int o,int n)throws IOException{
        if(o<0||n<0||n>b.length-o)throw new IndexOutOfBoundsException();if(n==0)return 0;
        if(qui>=fine){
            if(n>=blocco.length){if(f<0)throw new IOException("chiuso");int k=Nativo.leggi(f,Address.ofData(b).add(o),n);if(k<0)throw new IOException("lettura non riuscita");resto-=k;return k==0?-1:k;}
            if(!riempi())return -1;
        }
        int k=Math.min(n,fine-qui);System.arraycopy(blocco,qui,b,o,k);qui+=k;resto-=k;return k;
    }
    public long skip(long n)throws IOException{
        if(n<=0||resto<=0)return 0;int k=(int)Math.min(n,resto),a=Math.min(k,fine-qui);qui+=a;if(k>a){if(f<0)throw new IOException("chiuso");Nativo.salta(f,k-a);}resto-=k;return k;
    }
    public int available(){return Math.max(0,resto);}
    public void close(){if(f>=0)Nativo.chiudi(f);f=-1;}
}
