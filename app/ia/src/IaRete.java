import java.io.*;
/** Transformer a 2 strati, 4 teste, 128 dimensioni: trasforma una domanda in 128 numeri che ne dicono il senso. */
final class IaRete {
    private static final int D=128,T=4,Q=D/T,F=256;static final int MAX=24;
    private final byte[][] w=new byte[8][];private final float[] s=new float[8];
    private final float[][] n=new float[5][D];private final float[] pos=new float[MAX*D];
    private final byte[] scala;private final byte[] peso;
    private final int[] xi=new int[F];private static final float[] ESP=new float[17];
    IaRete()throws IOException{
        DataInputStream d=Ia.risorsa("iar");
        try{
            for(int i=0;i<8;i++){int k=i%4;w[i]=new byte[k==0?3*D*D:k==1?D*D:D*F];s[i]=d.readFloat();d.readFully(w[i]);}
            for(int i=0;i<5;i++)for(int j=0;j<D;j++)n[i][j]=d.readFloat();
            byte[] p=new byte[MAX*D];float k=d.readFloat();d.readFully(p);for(int i=0;i<p.length;i++)pos[i]=p[i]*k;
            int v=d.readInt();scala=new byte[v];peso=new byte[v];d.readFully(scala);d.readFully(peso);
        }finally{d.close();}
    }
    /** e^x senza libreria: CLDC non ha Math.exp. */
    static float esp(float x){if(x<-20)return 0;float y=1+x/1024;for(int i=0;i<10;i++)y*=y;return y;}
    private void per(byte[] m,float sm,float[] x,int px,int nx,float[] y,int py,int ny){
        float a=0;for(int i=0;i<nx;i++){float v=x[px+i];if(v<0)v=-v;if(v>a)a=v;}
        if(a==0){for(int i=0;i<ny;i++)y[py+i]=0;return;}
        float k=4000/a;int[] z=xi;for(int i=0;i<nx;i++)z[i]=(int)(x[px+i]*k);
        k=sm/k;int p=0;
        for(int i=0;i<ny;i++){int t=0;for(int j=0;j<nx;j+=4,p+=4)t+=z[j]*m[p]+z[j+1]*m[p+1]+z[j+2]*m[p+2]+z[j+3]*m[p+3];y[py+i]=t*k;}
    }
    private static void norma(float[] x,int px,float[] g,float[] y,int py){float t=0;for(int i=0;i<D;i++)t+=x[px+i]*x[px+i];t=1/(float)Math.sqrt(t/D+1e-6f);for(int i=0;i<D;i++)y[py+i]=x[px+i]*g[i]*t;}
    /** v: vettori delle parole (null = sconosciuta), id: le loro righe. */
    byte[] capisci(float[][] v,int[] id,Ia ia){
        int L=0;for(int i=0;i<id.length&&L<MAX;i++)if(id[i]>=0)L++;if(L==0)return null;
        float[] x=new float[L*D],p=new float[L];
        for(int i=0,t=0;i<id.length&&t<L;i++)if(id[i]>=0){float k=IaParole8.scala(scala[id[i]]);for(int j=0;j<D;j++)x[t*D+j]=v[i][j]*k+pos[t*D+j];p[t++]=esp(peso[id[i]]/31.75f);}
        float[] a=new float[D],q=new float[L*3*D],o=new float[F],r=new float[D],e=new float[L];float rad=1/(float)Math.sqrt(Q);
        for(int l=0;l<2;l++){
            for(int t=0;t<L;t++){if(ia.stop)return null;norma(x,t*D,n[l*2],a,0);per(w[l*4],s[l*4],a,0,D,q,t*3*D,3*D);}
            for(int t=0;t<L;t++){
                if(ia.stop)return null;
                for(int h=0;h<T;h++){
                    int k=h*Q,qa=t*3*D+k;float m=-1e9f,z=0;
                    for(int u=0;u<L;u++){float g=0;int b=u*3*D+D+k;for(int j=0;j<Q;j++)g+=q[qa+j]*q[b+j];e[u]=g*rad;if(e[u]>m)m=e[u];}
                    for(int u=0;u<L;u++)z+=e[u]=esp(e[u]-m);
                    for(int j=0;j<Q;j++)a[k+j]=0;
                    for(int u=0;u<L;u++){float g=e[u]/z;int b=u*3*D+2*D+k;for(int j=0;j<Q;j++)a[k+j]+=g*q[b+j];}
                }
                per(w[l*4+1],s[l*4+1],a,0,D,r,0,D);for(int j=0;j<D;j++)x[t*D+j]+=r[j];
            }
            for(int t=0;t<L;t++){if(ia.stop)return null;norma(x,t*D,n[l*2+1],a,0);per(w[l*4+2],s[l*4+2],a,0,D,o,0,F);for(int j=0;j<F;j++)if(o[j]<0)o[j]=0;per(w[l*4+3],s[l*4+3],o,0,F,r,0,D);for(int j=0;j<D;j++)x[t*D+j]+=r[j];}
        }
        float[] m=new float[D];for(int t=0;t<L;t++){norma(x,t*D,n[4],a,0);for(int j=0;j<D;j++)m[j]+=a[j]*p[t];}
        return arrotonda(m);
    }
    /** Lunghezza 1, in 127esimi del massimo possibile: il prodotto di due vettori diviso 90000 e' circa il coseno. */
    static byte[] arrotonda(float[] m){float t=0;for(int j=0;j<m.length;j++)t+=m[j]*m[j];t=300/(float)Math.sqrt(t+1e-9f);byte[] b=new byte[m.length];for(int j=0;j<b.length;j++){float y=m[j]*t;b[j]=(byte)(y>127?127:y<-127?-127:(int)(y<0?y-.5f:y+.5f));}return b;}
}
/** Scala delle righe a 4 bit, su 256 gradini. */
final class IaParole8{static float scala(byte b){return (b&255)*.0004f;}}
