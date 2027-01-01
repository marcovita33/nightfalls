import java.io.*;
/** Le parole conosciute: impronta, frequenza e, quando serve, il vettore letto dal JAR. */
final class IaParole {
    static final int D=128,RIGA=64+15,PEZZO=512;
    final int[] h;final byte[] f;
    /** Vettori delle ultime parole chieste, e radici di parole vicine per significato. */
    IaParole()throws IOException{
        DataInputStream d=Ia.risorsa("iap");
        try{h=new int[d.readInt()];Ia.interi(d,h);f=new byte[h.length];d.readFully(f);}finally{d.close();}
    }
    int trova(int x){int a=0,b=h.length-1;while(a<=b){int m=a+b>>>1;if(h[m]==x)return m;if(h[m]<x)a=m+1;else b=m-1;}return -1;}
    int trova(String w){return trova(IaTesto.impronta(w));}
    /** Parola conosciuta piu' vicina, a una lettera di distanza, o null. */
    String correggi(String w){
        int n=w.length();if(n<4||w.charAt(0)<='9')return null;
        String meglio=null;int voto=-1;char[] c=w.toCharArray();
        for(int i=0;i<n-1;i++)if(c[i]!=c[i+1]){char t=c[i];c[i]=c[i+1];c[i+1]=t;String s=new String(c);int k=voto(s)+(i>0?2:0);if(k>voto+0&&k>2){voto=k;meglio=s;}c[i+1]=c[i];c[i]=t;}
        for(int i=0;i<n;i++){
            String a=w.substring(0,i),b=w.substring(i+1);boolean doppia=i>0&&c[i]==c[i-1];
            String s=T2(a,"",b);int k=voto(s)+(doppia?4:0);if(k>voto&&n>4&&k>4){voto=k;meglio=s;}
            for(char x='a';x<='z';x++){
                if(x!=c[i]){s=T2(a,String.valueOf(x),b);k=voto(s)+(vicini(x,c[i])?2:0)-(i==0?3:0);if(k>voto&&k>3){voto=k;meglio=s;}}
                s=T2(a,String.valueOf(x),w.substring(i));k=voto(s)+(x==c[i]?4:0)-(i==0?3:0);if(k>voto&&k>4){voto=k;meglio=s;}
            }
        }
        for(char x='a';x<='z';x++){String s=T2(w,String.valueOf(x),"");int k=voto(s);if(k>voto&&k>5){voto=k;meglio=s;}}
        return meglio;
    }
    private static String T2(String a,String b,String c){return new StringBuffer(a).append(b).append(c).toString();}
    private int voto(String s){int k=trova(s);return k<0?-99:f[k];}
    /** Lettere vicine sulla tastiera. */
    private static boolean vicini(char a,char b){
        String[] r={"qwertyuiop","asdfghjkl","zxcvbnm"};int ra=0,rb=0,ca=-1,cb=-1;
        for(int i=0;i<3;i++){if(r[i].indexOf(a)>=0){ra=i;ca=r[i].indexOf(a);}if(r[i].indexOf(b)>=0){rb=i;cb=r[i].indexOf(b);}}
        return Math.abs(ra-rb)<=1&&Math.abs(ca-cb)<=1;
    }
    /** Legge le righe chieste: x[i] riceve il vettore, vic[i] le tre radici vicine, pv[i] quanto pesano. */
    void righe(int[] id,float[][] x,int[][] vic,byte[][] pv)throws IOException{
        boolean[] ok=new boolean[id.length];
        for(int i=0;i<id.length;i++)if(id[i]<0)ok[i]=true;
        for(;;){
            int k=-1;for(int i=0;i<id.length&&k<0;i++)if(!ok[i])k=id[i]/PEZZO;if(k<0)return;
            DataInputStream d=Ia.risorsa(new StringBuffer("iav").append(k).toString());byte[] r=new byte[RIGA];int qui=0;
            try{
                for(;;){
                    int min=-1;for(int i=0;i<id.length;i++)if(!ok[i]&&id[i]/PEZZO==k&&(min<0||id[i]<min))min=id[i];if(min<0)break;
                    Ia.salta(d,(min%PEZZO-qui)*RIGA);d.readFully(r);qui=min%PEZZO+1;
                    float[] v=new float[D];int s=0;for(int j=0;j<D;j++){int q=(j&1)==0?r[j>>1]>>4:(byte)(r[j>>1]<<4)>>4;v[j]=q;}
                    int[] z=new int[3];byte[] w=new byte[3];for(int j=0;j<3;j++){int p=64+j*5;z[j]=(r[p]&255)<<24|(r[p+1]&255)<<16|(r[p+2]&255)<<8|r[p+3]&255;w[j]=r[p+4];}
                    for(int i=0;i<id.length;i++)if(id[i]==min){x[i]=v;vic[i]=z;pv[i]=w;ok[i]=true;}
                }
            }finally{d.close();}
        }
    }
}
