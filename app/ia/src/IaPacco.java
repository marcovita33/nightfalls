import java.io.*;
import java.util.*;
import javax.microedition.io.Connector;
import javax.microedition.io.file.FileConnection;
/** L'enciclopedia: 10.000 voci brevi nel JAR, oppure 80.000 lunghe sulla microSD, con lo stesso formato. */
final class IaPacco {
    /** Quante aperture hanno aspettato la conferma di chi usa il telefono. */
    int attese;
    private final String base;final int voci;private final int fT,fP;private final int[] primo;private final byte[] filtro;private final int bit,celle;private final byte[] centri;
    IaPacco(String cartella)throws IOException{
        base=cartella;DataInputStream d=apri("m");
        try{
            if(d.readInt()!=0x4E464132)throw new IOException("pacco dell'AI di un'altra versione");
            voci=d.readInt();fT=d.readUnsignedShort();fP=d.readUnsignedShort();primo=new int[d.readUnsignedShort()];Ia.interi(d,primo);
            filtro=new byte[d.readInt()];bit=filtro.length*8;d.readFully(filtro);celle=d.readUnsignedShort();centri=new byte[celle*128];d.readFully(centri);
        }finally{d.close();}
    }
    private DataInputStream apri(String n)throws IOException{
        if(base==null)return Ia.risorsa(new StringBuffer("iaw").append(n).toString());
        long t=System.currentTimeMillis();FileConnection f=null;
        try{f=(FileConnection)Connector.open(new StringBuffer(base).append(n).append(".nfa").toString(),Connector.READ);DataInputStream d=f.openDataInputStream();
            // un'attesa lunga e' una richiesta di permesso: una va bene, una per ogni file no
            if(System.currentTimeMillis()-t>1200&&++attese>1){d.close();throw new IOException("permessi");}return d;
        }catch(SecurityException e){throw new IOException("permesso negato");}finally{if(f!=null)f.close();}
    }
    private boolean forse(int h){int a=(h>>>1)%bit,b=(IaTesto.mescola(h^0x5bd1e995)>>>1)%bit;return (filtro[a>>3]>>(a&7)&1)!=0&&(filtro[b>>3]>>(b&7)&1)!=0;}
    /** Voci con questo titolo, o altro nome: numero*16+tipo. */
    int[] titoli(int h)throws IOException{
        if(!forse(h))return null;DataInputStream d=apri(nome('t',(h>>>8)%fT));
        try{int n=d.readInt();byte[] b=new byte[n*7];d.readFully(b);int k=0,p=-1;
            for(int i=0;i<n;i++)if(quattro(b,i*7)==h){if(p<0)p=i;k++;}
            if(k==0)return null;int[] r=new int[k];for(int i=0;i<k;i++)r[i]=tre(b,(p+i)*7+4);return r;
        }finally{d.close();}
    }
    private static String nome(char c,int n){return new StringBuffer().append(c).append(n).toString();}
    private static int quattro(byte[] b,int p){return b[p]<<24|(b[p+1]&255)<<16|(b[p+2]&255)<<8|b[p+3]&255;}
    private static int tre(byte[] b,int p){return (b[p]&255)<<16|(b[p+1]&255)<<8|b[p+2]&255;}
    /** Per ogni radice le voci che la usano: numero*16+forza. raro[i] = quanto e' rara, da 0 (ignota) a 255. */
    int[][] liste(int[] h,int[] raro,Ia ia)throws IOException{
        int[][] r=new int[h.length][];boolean[] ok=new boolean[h.length];
        for(int i=0;i<h.length;i++){
            if(ok[i])continue;if(ia.stop)return r;int s=(h[i]>>>8)%fP;DataInputStream d=apri(nome('p',s));
            try{
                int n=d.readUnsignedShort();byte[] b=new byte[n*7];d.readFully(b);int p=0,qui=0;
                for(int k=0;k<n;k++){
                    int x=quattro(b,k*7),c=(b[k*7+5]&255)<<8|b[k*7+6]&255;
                    for(int j=i;j<h.length;j++)if(h[j]==x&&!ok[j]){
                        if(r[j]==null){Ia.salta(d,(p-qui)*3);byte[] z=new byte[c*3];d.readFully(z);qui=p+c;int[] y=new int[c];for(int q=0;q<c;q++)y[q]=tre(z,q*3);r[j]=y;raro[j]=b[k*7+4]&255;for(int q=j+1;q<h.length;q++)if(h[q]==x){r[q]=y;raro[q]=raro[j];ok[q]=true;}ok[j]=true;}
                    }
                    p+=c;
                }
                for(int j=i;j<h.length;j++)if((h[j]>>>8)%fP==s)ok[j]=true;
            }finally{d.close();}
        }
        return r;
    }
    /** Le voci piu' vicine per senso: riempie doc e quanto (coseno per 1000). */
    int vicine(byte[] v,int gruppi,int[] doc,int[] quanto,Ia ia)throws IOException{
        if(celle==0)return 0;int[] c=new int[celle];for(int i=0;i<celle;i++){int t=0;for(int j=0,p=i*128;j<128;j++)t+=v[j]*centri[p+j];c[i]=t;}
        int n=0;
        for(int g=0;g<gruppi;g++){
            if(ia.stop)return n;int m=0;for(int i=1;i<celle;i++)if(c[i]>c[m])m=i;c[m]=Integer.MIN_VALUE;DataInputStream d=apri(nome('v',m));
            try{
                int k=d.readUnsignedShort();byte[] b=new byte[k*68];d.readFully(b);
                for(int i=0;i<k;i++){
                    int p=i*68,t=0;for(int j=0;j<64;j++){int x=b[p+4+j];t+=v[j+j]*(x>>4)+v[j+j+1]*((byte)(x<<4)>>4);}
                    int q=t/300*(b[p+3]&255)/4;
                    if(n<doc.length||q>quanto[n-1]){int z=n<doc.length?n++:n-1;while(z>0&&quanto[z-1]<q){quanto[z]=quanto[z-1];doc[z]=doc[z-1];z--;}quanto[z]=q;doc[z]=tre(b,p);}
                }
            }finally{d.close();}
        }
        return n;
    }
    IaVoce voce(int n,IaCodice c)throws IOException{
        int f=primo.length-1;while(f>0&&primo[f]>n)f--;DataInputStream d=apri(nome('x',f));
        try{int k=d.readUnsignedShort();byte[] h=new byte[k*2];d.readFully(h);int i=n-primo[f],s=0;for(int j=0;j<i;j++)s+=(h[j*2]&255)<<8|h[j*2+1]&255;Ia.salta(d,s);
            byte[] b=new byte[(h[i*2]&255)<<8|h[i*2+1]&255];d.readFully(b);return new IaVoce(n,(b[0]&1)!=0,c.leggi(b,1,b.length));
        }finally{d.close();}
    }
}
/** Una voce: titolo, fatti brevi e testo diviso in frasi. */
final class IaVoce {
    final int n;final boolean medica;final String titolo,testo;private final String fatti;
    IaVoce(int k,boolean m,String s){n=k;medica=m;int a=s.indexOf('\n'),b=s.indexOf('\n',a+1);titolo=s.substring(0,a);fatti=s.substring(a+1,b);testo=s.substring(b+1);}
    String fatto(int tipo){char c=(char)(48+tipo);int i=0;while(i<fatti.length()){int e=fatti.indexOf('|',i);if(e<0)e=fatti.length();if(fatti.charAt(i)==c)return fatti.substring(i+1,e);i=e+1;}return null;}
    static String mostra(String s){return s.replace('\u00a6',' ');}
}
