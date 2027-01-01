import java.io.*;
import java.util.Random;

/** BLACKOUT N1. Decoder-only word Transformer. CLDC 1.1, no native code.
 * Each weighted row has a float scale and signed INT8 data. Linear products
 * use 14-bit fixed point inputs and 32-bit accumulators. Activations and
 * the attention cache use floats. No runtime dependency on a computer.
 */
final class Transformer {
    static final int D=64, HEAD=16, F=128, BLOCKS=2, MAX=64, VOCAB=738;
    static final int START_Q=2,START_MSG=3,START_STORY=4,ANSWER=5,EOS=6;
    String[] words=new String[VOCAB];
    Matrix word,pos,out;
    Matrix[] qkv=new Matrix[BLOCKS],proj=new Matrix[BLOCKS],up=new Matrix[BLOCKS],down=new Matrix[BLOCKS];
    float[] key=new float[BLOCKS*MAX*D], val=new float[BLOCKS*MAX*D];
    float[] x=new float[D],tmp=new float[D],mixed=new float[D],q=new float[3*D];
    float[] scores=new float[MAX],hidden=new float[F],logits=new float[VOCAB];
    int[] xi=new int[F];int[] best=new int[6];float[] probs=new float[6];
    Random random=new Random();
    int params,numeric;
    Transformer()throws IOException {
        InputStream stream=getClass().getResourceAsStream("/n1.bin");
        if(stream==null)throw new IOException("Non trovo i pesi di N1.");
        DataInputStream d=new DataInputStream(stream);
        try{
            if(d.readUnsignedShort()!=0x4e31||d.readUnsignedShort()!=D||d.readUnsignedShort()!=4||
               d.readUnsignedShort()!=BLOCKS||d.readUnsignedShort()!=MAX||d.readUnsignedShort()!=VOCAB)
                throw new IOException("Il formato del modello non è valido.");
            byte[] buf=new byte[256];
            for(int i=0;i<VOCAB;i++){
                int len=d.readUnsignedByte();d.readFully(buf,0,len);
                words[i]=new String(buf,0,len,"UTF-8");
                if(words[i].equals("znum"))numeric=i;
            }
            word=new Matrix(d,VOCAB,D);pos=new Matrix(d,MAX,D);params=(VOCAB+MAX)*D;
            for(int i=0;i<BLOCKS;i++){
                qkv[i]=new Matrix(d,3*D,D);proj[i]=new Matrix(d,D,D);
                up[i]=new Matrix(d,F,D);down[i]=new Matrix(d,D,F);params+=4*D*D+2*D*F;
            }
            out=new Matrix(d,VOCAB,D);params+=VOCAB*D;
            if(d.read()!=-1||numeric<7)throw new IOException("Risorsa N1 non valida.");
        }finally{d.close();}
    }
    int id(String w){
        int l=7,r=VOCAB;
        while(l<r){int m=(l+r)>>>1;if(words[m].compareTo(w)<0)l=m+1;else r=m;}
        return (l<VOCAB&&words[l].equals(w))?l:1;
    }
    static void norm(float[] inp,float[] out){
        float avg=0,st=0;
        for(int i=0;i<D;i++)avg+=inp[i];
        avg/=D;
        for(int i=0;i<D;i++){float a=inp[i]-avg;out[i]=a;st+=a*a;}
        float k=1f/(float)Math.sqrt(st/D+1e-5f);
        for(int i=0;i<D;i++)out[i]*=k;
    }
    // stable softmax needs only exp of nonpositive numbers.
    static float expNeg(float v){
        if(v< -17f)return 0;
        if(v>=0)return 1;
        float z=v/32f;
        float a=1+z*(1+z*(.5f+z*(.16666667f+z*(.041666667f+z*(.008333333f+.001388889f*z)))));
        a*=a;a*=a;a*=a;a*=a;return a*a;
    }
    void attention(int layer,int step){
        int base=layer*MAX*D;
        System.arraycopy(q,D,key,base+step*D,D);System.arraycopy(q,2*D,val,base+step*D,D);
        for(int h=0;h<D;h+=HEAD){
            float max=-1.0e30f;
            for(int i=0,p=base+h;i<=step;i++,p+=D){
                float s=0;for(int z=0;z<HEAD;z++)s+=q[h+z]*key[p+z];
                s*=.25f;if(s>max)max=s;scores[i]=s;
            }
            float sum=0;
            for(int i=0;i<=step;i++){float e=expNeg(scores[i]-max);scores[i]=e;sum+=e;}
            for(int z=0;z<HEAD;z++){
                float s=0;
                for(int i=0,p=base+h+z;i<=step;i++,p+=D)s+=val[p]*scores[i];
                mixed[h+z]=s/sum;
            }
        }
    }
    void forward(int token,int t,boolean output){
        int w=token*D,r=t*D;
        float ws=word.scale[token],ps=pos.scale[t];
        for(int i=0;i<D;i++)x[i]=word.a[w+i]*ws+pos.a[r+i]*ps;
        for(int b=0;b<BLOCKS;b++){
            norm(x,tmp);
            qkv[b].mul(tmp,xi,q,false);
            attention(b,t);
            proj[b].mul(mixed,xi,x,true);
            norm(x,tmp);
            up[b].mul(tmp,xi,hidden,false);
            for(int i=0;i<F;i++)if(hidden[i]<0)hidden[i]=0;
            down[b].mul(hidden,xi,x,true);
        }
        if(output){norm(x,tmp);out.mul(tmp,xi,logits,false);}
    }
    int next(int mode,boolean allowNum,int emitted){
        int n=mode==START_Q?1:6;
        for(int i=0;i<n;i++)best[i]=-1;
        for(int i=EOS;i<VOCAB;i++){
            if((i==numeric&&!allowNum)||(i==EOS&&emitted<2))continue;
            int k=n-1;
            if(best[k]>=0&&logits[i]<=logits[best[k]])continue;
            while(k>0&&(best[k-1]<0||logits[i]>logits[best[k-1]])){best[k]=best[k-1];k--;}
            best[k]=i;
        }
        if(n==1)return best[0];
        float total=0;
        for(int i=0;i<n;i++){
            float z=logits[best[i]]-logits[best[0]];
            if(z< -3.4f){n=i;break;}
            probs[i]=expNeg(z*(mode==START_STORY?1.12f:1.55f));
            total+=probs[i];
        }
        float t=(random.nextInt()&0x7fffffff)/2147483648f*total;
        for(int i=0;i<n;i++){t-=probs[i];if(t<0)return best[i];}
        return best[0];
    }
}
final class Matrix{
    byte[] a; float[] scale;int rows,cols;
    Matrix(DataInputStream d,int r,int c)throws IOException{
        rows=r;cols=c;scale=new float[r];a=new byte[r*c];
        byte[] raw=new byte[4*r];d.readFully(raw);
        for(int i=0,j=0;i<r;i++,j+=4)
            scale[i]=Float.intBitsToFloat((raw[j]<<24)|((raw[j+1]&255)<<16)|((raw[j+2]&255)<<8)|(raw[j+3]&255));
        d.readFully(a);
    }
    void mul(float[] x,int[] q,float[] y,boolean plus){
        float max=1.0e-9f;
        for(int i=0;i<cols;i++){float z=x[i];if(z<0)z=-z;if(z>max)max=z;}
        float up=16383/max,down=max/16383;
        for(int i=0;i<cols;i++){float z=x[i]*up;q[i]=(int)(z>=0?z+.5f:z-.5f);}
        byte[] m=a;int p=0;
        for(int j=0;j<rows;j++){
            int s=0;
            for(int i=0;i<cols;i+=8){
                s+=m[p]*q[i]+m[p+1]*q[i+1]+m[p+2]*q[i+2]+m[p+3]*q[i+3]
                  +m[p+4]*q[i+4]+m[p+5]*q[i+5]+m[p+6]*q[i+6]+m[p+7]*q[i+7];p+=8;
            }
            float z=s*(down*scale[j]);if(plus)z+=y[j];y[j]=z;
        }
    }
}
