package javax.microedition.lcdui;
import java.io.*;
import javax.microedition.sistema.*;
import org.teavm.interop.Address;
public class Image {
    final int[] p;final int w,h;/** 0 opaca, 1 solo pieni e vuoti, 2 sfumata. */final int alfa;private final boolean fissa;
    private Image(int[] a,int x,int y,int t,boolean f){p=a;w=x;h=y;alfa=t;fissa=f;}
    private static int tipo(int[] p){int t=0;for(int i=0;i<p.length;i++){int a=p[i]>>>24;if(a!=255){if(a!=0)return 2;t=1;}}return t;}
    public static Image createImage(int w,int h){if(w<=0||h<=0)throw new IllegalArgumentException();int[] p=new int[w*h];for(int i=0;i<p.length;i++)p[i]=-1;return new Image(p,w,h,0,false);}
    public static Image createImage(String n)throws IOException{byte[] b=Risorse.tutto(n);return createImage(b,0,b.length);}
    public static Image createImage(byte[] b,int o,int n){
        int[] m=new int[2];if(Nativo.immagine(Address.ofData(b).add(o),n,Address.ofData(m))==0)throw new IllegalArgumentException("immagine non leggibile");
        int[] p;try{p=new int[m[0]*m[1]];}catch(OutOfMemoryError e){Nativo.copia(null);throw e;}
        Nativo.copia(Address.ofData(p));return new Image(p,m[0],m[1],tipo(p),true);
    }
    public static Image createImage(InputStream s)throws IOException{ByteArrayOutputStream o=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;while((n=s.read(b))>0)o.write(b,0,n);b=o.toByteArray();return createImage(b,0,b.length);}
    public static Image createRGBImage(int[] a,int w,int h,boolean alfa){int[] p=new int[w*h];for(int i=0;i<p.length;i++)p[i]=alfa?a[i]:a[i]|0xff000000;return new Image(p,w,h,alfa?tipo(p):0,true);}
    public Graphics getGraphics(){if(fissa)throw new IllegalStateException();return new Graphics(this);}
    public int getWidth(){return w;} public int getHeight(){return h;} public boolean isMutable(){return !fissa;}
    public void getRGB(int[] d,int o,int passo,int x,int y,int l,int a){for(int j=0;j<a;j++)System.arraycopy(p,(y+j)*w+x,d,o+j*passo,l);}
}
