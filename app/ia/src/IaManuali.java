import java.io.*;
/** Indice dei manuali: domande d'esempio con il loro senso, e parole di ogni sezione. */
final class IaManuali {
    static final int ALTRO=0xFFFF;
    final String[] scheda;final short[] di,sez;final String[] battute;
    private final char[] a;private final byte[] v;private final int[] h;private final byte[] raro;private final char[] da,dove;private final byte[] forza;
    IaManuali()throws IOException{
        DataInputStream d=Ia.risorsa("iam");
        try{
            scheda=new String[d.readUnsignedShort()];for(int i=0;i<scheda.length;i++)scheda[i]=d.readUTF();
            int n=d.readUnsignedShort();di=new short[n];sez=new short[n];for(int i=0;i<n;i++){di[i]=d.readShort();sez[i]=d.readShort();}
            battute=new String[d.readUnsignedShort()];for(int i=0;i<battute.length;i++)battute[i]=d.readUTF();
            a=new char[d.readUnsignedShort()];lettere(d,a);v=new byte[a.length*128];d.readFully(v);
            h=new int[d.readUnsignedShort()];Ia.interi(d,h);raro=new byte[h.length];d.readFully(raro);da=new char[h.length+1];lettere(d,da);
            dove=new char[da[h.length]];lettere(d,dove);forza=new byte[dove.length];d.readFully(forza);
        }finally{d.close();}
        d=Ia.risorsa("iaq");try{int[] z=new int[d.readUnsignedShort()*2];Ia.interi(d,z);curiosi=z;}finally{d.close();}
    }
    private final int[] curiosi;
    private static final String CLASSI=" quando:1 dove:2 quanto:3 quanti:3 quanta:3 quante:3 perche:4 come:5 ";
    /** Impronta del titolo che risponde a una domanda comune, o 0. Conta quali parole piene ci sono, non l'ordine. */
    int curiosita(String[] p,boolean[] vuota,int[] rad){
        int k=9,n=0;for(int i=0;i<p.length;i++){int j=CLASSI.indexOf(new StringBuffer(" ").append(p[i]).append(':').toString());if(j>=0)k=Math.min(k,CLASSI.charAt(j+p[i].length()+2)-48);}
        int[] r=new int[p.length];
        for(int i=0;i<p.length;i++){if(vuota[i])continue;boolean gia=false;for(int j=0;j<i;j++)if(p[j].equals(p[i]))gia=true;if(gia)continue;int j=n++;while(j>0&&r[j-1]>rad[i]){r[j]=r[j-1];j--;}r[j]=rad[i];}
        int x=k==9?0:k;for(int i=0;i<n;i++)x=IaTesto.mescola(x*31+r[i]);
        int a=0,b=curiosi.length/2-1;while(a<=b){int m=a+b>>>1,y=curiosi[m*2];if(y==x)return curiosi[m*2+1];if(y<x)a=m+1;else b=m-1;}return 0;
    }
    private static void lettere(DataInputStream d,char[] c)throws IOException{byte[] b=new byte[c.length*2];d.readFully(b);for(int i=0;i<c.length;i++)c[i]=(char)((b[i*2]&255)<<8|b[i*2+1]&255);}
    int quante(){return di.length;}
    /** Coseno migliore di ogni sezione. Le battute stanno dopo le sezioni, l'ultima casella e' «altro». */
    float[] senso(byte[] q){
        float[] r=new float[di.length+battute.length+1];for(int i=0;i<r.length;i++)r[i]=-1;if(q==null)return r;
        for(int i=0,p=0;i<a.length;i++,p+=128){int t=0;for(int j=0;j<128;j+=4)t+=q[j]*v[p+j]+q[j+1]*v[p+j+1]+q[j+2]*v[p+j+2]+q[j+3]*v[p+j+3];float f=t/90000f;int k=a[i]==ALTRO?r.length-1:a[i];if(f>r[k])r[k]=f;}
        return r;
    }
    int trova(int x){int i=0,b=h.length-1;while(i<=b){int m=i+b>>>1;if(h[m]==x)return m;if(h[m]<x)i=m+1;else b=m-1;}return -1;}
    /** Parte della domanda, pesata per rarita', che ogni sezione contiene. */
    float[] parole(int[] rad,int[][] vic,byte[][] pv){
        float[] r=new float[di.length];float tot=0;
        for(int i=0;i<rad.length;i++){
            float[] m=new float[di.length];int k=trova(rad[i]);float w=k<0?160:raro[k]&255;tot+=w;
            for(int z=-1;z<3;z++){int t=z<0?k:vic[i]==null||pv[i][z]==0?-1:trova(vic[i][z]);if(t<0)continue;float f=z<0?1:(pv[i][z]&255)/255f*.6f;for(int p=da[t];p<da[t+1];p++){float y=f*(forza[p]&255)/255f;if(y>m[dove[p]])m[dove[p]]=y;}}
            for(int s=0;s<r.length;s++)r[s]+=m[s]*w;
        }
        if(tot>0)for(int s=0;s<r.length;s++)r[s]/=tot;return r;
    }
}
