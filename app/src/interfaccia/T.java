import java.io.*;
import java.util.*;
import javax.microedition.lcdui.*;

/** Carattere disegnato da noi, piu' le funzioni sulle stringhe: CLDC non ha StringBuilder. */
final class T {
    static final int BIANCO=0,LIME=1,NERO=2,GRIGIO=3;
    final Image[] img=new Image[4];final int alto;
    private final short[] x=new short[256],w=new short[256];
    T(String nome)throws IOException{
        DataInputStream d=new DataInputStream(getClass().getResourceAsStream(u("/",nome,".dat")));
        try{
            String set=d.readUTF();alto=d.readUnsignedByte();int p=0;
            for(int i=0;i<set.length();i++){int k=codice(set.charAt(i));w[k]=(short)d.readUnsignedByte();x[k]=(short)p;p+=w[k]+4;}
        }finally{d.close();}
        for(int i=0;i<4;i++)img[i]=Image.createImage(u("/",u(nome,n(i)),".png"));
    }
    private static int codice(char c){
        if(c<256)return c;
        if(c=='\u2019'||c=='\u2018')return 1;if(c=='\u201c'||c=='\u201d')return '"';if(c=='\u2013'||c=='\u2014'||c=='\u2212')return '-';
        if(c=='√')return 4;if(c=='\u2026')return 2;if(c=='\u20ac')return 3;return '?';
    }
    int largo(char c){int k=w[codice(c)];return k>0?k:w['?'];}
    int largo(String s){int t=0;for(int i=0;i<s.length();i++)t+=largo(s.charAt(i));return t;}
    int scrivi(Graphics g,String s,int col,int px,int py){
        Image m=img[col];
        for(int i=0;i<s.length();i++){
            int k=codice(s.charAt(i));if(w[k]==0)k='?';
            if(k!=' '&&w[k]>0&&px>-60&&px<800)g.drawRegion(m,x[k],0,w[k],alto,0,px,py,20);
            px+=w[k];
        }
        return px;
    }
    String taglia(String s,int max){
        if(largo(s)<=max)return s;
        int t=largo("..."),i=0;while(i<s.length()&&t+largo(s.charAt(i))<=max)t+=largo(s.charAt(i++));
        return u(s.substring(0,i),"...");
    }
    void centro(Graphics g,String s,int col,int px,int py,int l){s=taglia(s,l);scrivi(g,s,col,px+(l-largo(s))/2,py);}
    /** Divide in righe che stanno nella larghezza. */
    Vector righe(String s,int max){
        Vector v=new Vector();int i=0,n=s.length();
        while(i<n){
            int k=i,sp=-1,t=0;
            while(k<n&&s.charAt(k)!='\n'){
                t+=largo(s.charAt(k));if(t>max&&k>i)break;
                if(s.charAt(k)==' ')sp=k;k++;
            }
            if(k<n&&s.charAt(k)!='\n'&&sp>i)k=sp;
            v.addElement(s.substring(i,k));i=k;if(i<n)if(s.charAt(i)==' '||s.charAt(i)=='\n')i++;
        }
        return v;
    }
    static String u(String a,String b){return new StringBuffer(a).append(b).toString();}
    static String u(String a,String b,String c){return new StringBuffer(a).append(b).append(c).toString();}
    static String u(String a,String b,String c,String d){return new StringBuffer(a).append(b).append(c).append(d).toString();}
    static String n(long v){return Long.toString(v);}
    static String due(int v){return v<10?u("0",n(v)):n(v);}
    static String dec(double v,int cifre){
        long p=1;for(int i=0;i<cifre;i++)p*=10;
        boolean neg=v<0;long z=(long)(Math.abs(v)*p+.5);String f=n(z%p);
        while(f.length()<cifre)f=u("0",f);
        String s=n(z/p);if(cifre>0)s=u(s,",",f);return neg&&z>0?u("-",s):s;
    }
    static String metri(double m){
        if(m<0||m!=m)return "?";
        if(m<1000)return u(n((long)(m<100?m+.5:((long)(m/10+.5))*10)),m>=995?" m":" m");
        return u(m<100000?dec(m/1000,1):n((long)(m/1000+.5))," km");
    }
    static String ora(long t){Calendar c=Calendar.getInstance();c.setTime(new Date(t));return u(due(c.get(Calendar.HOUR_OF_DAY)),":",due(c.get(Calendar.MINUTE)));}
    static final String[] MESI={"gennaio","febbraio","marzo","aprile","maggio","giugno","luglio","agosto","settembre","ottobre","novembre","dicembre"};
    static final String[] GIORNI={"Domenica","Lunedì","Martedì","Mercoledì","Giovedì","Venerdì","Sabato"};
    static String data(long t,boolean giorno){
        Calendar c=Calendar.getInstance();c.setTime(new Date(t));
        String s=u(n(c.get(Calendar.DAY_OF_MONTH))," ",MESI[c.get(Calendar.MONTH)]);
        return giorno?u(GIORNI[c.get(Calendar.DAY_OF_WEEK)-1]," ",s):s;
    }
    static String quando(long t){
        long g=86400000L;String o=ora(t),oggi=data(System.currentTimeMillis(),false),d=data(t,false);
        if(d.equals(oggi)&&Math.abs(System.currentTimeMillis()-t)<g)return u("Oggi ",o);
        if(d.equals(data(System.currentTimeMillis()-g,false)))return u("Ieri ",o);
        return u(d,", ",o);
    }
    /** Minuscole, senza accenti e con gli apostrofi trattati come spazi. */
    static String piega(String s){
        char[] a=s.toLowerCase().toCharArray();
        for(int i=0;i<a.length;i++){
            int p="àáâäèéêëìíîïòóôöùúûüç".indexOf(a[i]);
            if(p>=0)a[i]="aaaaeeeeiiiioooouuuuc".charAt(p);
            else if("'\u2019-\n\t".indexOf(a[i])>=0)a[i]=' ';
        }
        return new String(a);
    }
    static String[] dividi(String s,char c){
        Vector v=new Vector();int p=0;
        for(int i=0;i<=s.length();i++)if(i==s.length()||s.charAt(i)==c){v.addElement(s.substring(p,i));p=i+1;}
        String[] r=new String[v.size()];v.copyInto(r);return r;
    }
    static void ordina(Vector v,Confronto c){
        for(int i=1;i<v.size();i++){Object o=v.elementAt(i);int j=i;while(j>0&&c.prima(o,v.elementAt(j-1))){v.setElementAt(v.elementAt(j-1),j);j--;}v.setElementAt(o,j);}
    }
}
interface Confronto{boolean prima(Object a,Object b);}
