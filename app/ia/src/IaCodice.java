import java.io.*;
/** Scioglie i testi compressi: codici di uno o due byte, uno per ogni sillaba o parola frequente. */
final class IaCodice {
    static final int UNO=150;
    private final byte[] c;private final int[] da;
    IaCodice()throws IOException{
        DataInputStream d=Ia.risorsa("iac");
        try{int n=d.readUnsignedShort(),t=d.readInt();da=new int[n+1];byte[] l=new byte[n];d.readFully(l);for(int i=0;i<n;i++)da[i+1]=da[i]+l[i];c=new byte[t];d.readFully(c);}finally{d.close();}
    }
    String leggi(byte[] b,int da0,int a){
        StringBuffer s=new StringBuffer((a-da0)*3);
        for(int i=da0;i<a;i++){int k=b[i]&255;if(k>=UNO)k=UNO+(k-UNO<<8)+(b[++i]&255);for(int j=da[k];j<da[k+1];j++){int x=c[j]&255;s.append(x==1?'\u20ac':x==2?'\u221a':(char)x);}}
        return s.toString();
    }
}
