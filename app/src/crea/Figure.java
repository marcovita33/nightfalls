import java.util.*;
import javax.microedition.lcdui.*;

/** Figure di 12 per 12 punti a 16 colori: 144 caratteri, da 0 a f, col punto per il trasparente. */
final class Figure {
    static final int L=12;static final String VUOTA;
    static final int[] COLORI={0x000000,0xF1F3E8,0x8C9484,0x3A4030,0xE8452C,0xFF9A3C,0xFFD93C,0xB9FF00,0x2F9E44,0x1B5E2A,0x4CC9F0,0x2B5FD9,0x9B5DE5,0xFF8FB3,0x8B5A2B,0xF2C29B};
    static final int GIOCO=3,PICCOLA=3;
    /** Croce rossa delle righe che tolgono qualcosa. */
    static final String TOGLI="..........................44....44....444..444.....444444.......4444........4444.......444444.....444..444....44....44..........................";
    static void togli(Elenco e,String t,String s){Riga r=new Riga(-1,t,s,"x");r.img=img(TOGLI,PICCOLA,false);e.righe.addElement(r);}
    static{StringBuffer b=new StringBuffer();for(int i=0;i<L*L;i++)b.append('.');VUOTA=b.toString();}
    static int colore(char c){return c>='0'&&c<='9'?c-'0':c>='a'&&c<='f'?c-'a'+10:-1;}
    static String buona(String s){if(s.length()!=L*L)return VUOTA;for(int i=0;i<s.length();i++)if(s.charAt(i)!='.'&&colore(s.charAt(i))<0)return VUOTA;return s;}
    /** Immagine con ogni punto grande k. gira: specchiata, per chi guarda a sinistra. */
    static Image img(String s,int k,boolean gira){
        int n=L*k;int[] p=new int[n*n];
        for(int y=0;y<L;y++)for(int x=0;x<L;x++){int c=colore(s.charAt(y*L+(gira?L-1-x:x)));if(c<0)continue;int v=0xFF000000|COLORI[c];for(int j=0;j<k;j++)for(int i=0;i<k;i++)p[(y*k+j)*n+x*k+i]=v;}
        return Image.createRGBImage(p,n,n,true);
    }
}
