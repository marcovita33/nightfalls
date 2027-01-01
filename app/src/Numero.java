import java.util.*;
import javax.microedition.lcdui.*;

/** Griglia di tasti in basso allo schermo. */
abstract class Tasti extends Vista {
    String[][] tasti;int premuto=-1;abstract int cima();abstract void batti(String s);
    void griglia(Graphics c){
        int y0=cima(),n=tasti.length,h=(u.H-6-y0)/n;
        for(int j=0;j<n;j++)for(int i=0,m=tasti[j].length;i<m;i++){String s=tasti[j][i];int x=6+i*(u.W-12)/m,w=(u.W-12)/m,y=y0+j*h;boolean cifra=s.length()==1&&(s.charAt(0)>='0'&&s.charAt(0)<='9'||s.equals(",")),f=s.equals("=")||s.equals("OK"),g=premuto==j*10+i;
            u.smusso(c,f||g?Ui.LIME:cifra?0x2A3216:Ui.BORDO,x+2,y+2,w-4,h-4);u.g.centro(c,s,f||g?T.NERO:cifra?T.BIANCO:T.LIME,x,y+(h-u.g.alto)/2,w);}
    }
    private int quale(int x,int y){int n=tasti.length,h=(u.H-6-cima())/n;if(y<cima())return -1;int j=Math.min(n-1,(y-cima())/h);return j*10+Math.max(0,Math.min(tasti[j].length-1,(x-6)*tasti[j].length/(u.W-12)));}
    void giu(int x,int y){premuto=quale(x,y);u.repaint();}
    void trascina(int a,int b){}
    void rilascia(){if(premuto>=0)batti(tasti[premuto/10][premuto%10]);premuto=-1;}
    void tocco(int x,int y){if(premuto>=0)rilascia();else sopra(x,y);}
    void sopra(int x,int y){}
}
/** Tastierino per una quantita' o una data. */
abstract class Numero extends Tasti {
    private final String nome,sotto;private String e="";boolean virgola=true;int max=8;String sesto=",";
    Numero(String n,String s){nome=n;sotto=s;}
    abstract void fatto(String s);
    String mostra(String s){return s;} boolean vale(String s){double v=Calc.numero(s);if(s.length()>0&&v==v)return true;u.avvisa("Scrivi un numero.");return false;}
    int cima(){return 236;}
    void aperta(){tasti=new String[][]{{"7","8","9"},{"4","5","6"},{"1","2","3"},{virgola?sesto:"C","0","canc"},{"Annulla","OK"}};}
    void disegna(Graphics c){u.testata(c,nome);Vector r=u.t.righe(sotto,u.W-32);for(int i=0;i<r.size();i++)u.t.scrivi(c,(String)r.elementAt(i),T.GRIGIO,16,72+i*26);String s=e.length()==0?"0":mostra(e);if(e.length()==0&&!virgola)s="-";(u.num.largo(s)>u.W-32?u.g:u.num).scrivi(c,s,e.length()==0?T.GRIGIO:T.LIME,16,142);griglia(c);}
    void batti(String s){
        if(s.equals("Annulla"))u.indietro();
        else if(s.equals("OK")){if(vale(e)){u.indietro();fatto(e);}}
        else if(s.equals("C"))e="";else if(s.equals("canc")){if(e.length()>0)e=e.substring(0,e.length()-1);}
        else if(s.equals("+")){if(e.length()==0)e="+";}
        else if(e.length()<max&&!(s.equals(",")&&(e.length()==0||e.indexOf(',')>=0)))e=T.u(e,s);
    }
}
