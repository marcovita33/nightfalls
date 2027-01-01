import java.io.*;
import javax.microedition.lcdui.*;

/** Carattere disegnato da noi: una striscia PNG per colore e le larghezze in un file. */
final class Testo {
    static final int BIANCO=0,LIME=1,NERO=2,GRIGIO=3;
    final Image[] img=new Image[4];
    int alto;String set;int[] x,w;
    Testo(String nome)throws IOException{
        DataInputStream d=new DataInputStream(getClass().getResourceAsStream(u("/",u(nome,".dat"))));
        try{
            set=d.readUTF();alto=d.readUnsignedByte();
            x=new int[set.length()];w=new int[x.length];int p=0;
            for(int i=0;i<x.length;i++){w[i]=d.readUnsignedByte();x[i]=p;p+=w[i]+4;}
        }finally{d.close();}
        for(int i=0;i<4;i++)img[i]=Image.createImage(u("/",u(nome,u(Integer.toString(i),".png"))));
    }
    /** CLDC non ha StringBuilder, quindi niente + fra stringhe. */
    static String u(String a,String b){return new StringBuffer(a).append(b).toString();}
    static String n(long v){return Long.toString(v);}
    /** Un decimale a partire dal valore moltiplicato per dieci. */
    static String dec(long v){return new StringBuffer().append(v/10).append(',').append(v%10).toString();}
    int indice(char c){int i=set.indexOf(c);return i<0?set.indexOf('?'):i;}
    int largo(String s){int t=0;for(int i=0;i<s.length();i++)t+=w[indice(s.charAt(i))];return t;}
    void scrivi(Graphics g,String s,int colore,int px,int py){
        int cx=g.getClipX(),cy=g.getClipY(),cw=g.getClipWidth(),ch=g.getClipHeight();
        for(int i=0;i<s.length();i++){
            int k=indice(s.charAt(i));
            g.setClip(cx,cy,cw,ch);g.clipRect(px,py,w[k],alto);
            g.drawImage(img[colore],px-x[k],py,Graphics.TOP|Graphics.LEFT);px+=w[k];
        }
        g.setClip(cx,cy,cw,ch);
    }
    /** Scrive a capo dentro la larghezza e restituisce la y successiva. */
    int blocco(Graphics g,String s,int colore,int px,int py,int max,int passo){
        int i=0,n=s.length();
        while(i<n){
            int k=i,sp=-1,t=0;
            while(k<n&&s.charAt(k)!='\n'){
                t+=w[indice(s.charAt(k))];if(t>max&&k>i)break;
                if(s.charAt(k)==' ')sp=k;k++;
            }
            if(k<n&&s.charAt(k)!='\n'&&sp>i)k=sp;
            if(g!=null)scrivi(g,s.substring(i,k),colore,px,py);
            py+=passo;i=k;if(i<n&&(s.charAt(i)==' '||s.charAt(i)=='\n'))i++;
        }
        return py;
    }
}
