import java.util.*;
import javax.microedition.lcdui.*;

/** Tastiera disegnata dall'app. Il tasto «Nokia» apre quella del telefono per chi la preferisce. */
abstract class Tastiera extends Vista implements CommandListener {
    static final int A=52;
    private static final String[][] TASTI={{"qwertyuiop","asdfghjkl","^zxcvbnm<","àèéìòù',"},{"1234567890","@#€%&*()/","^-+=:;\"!<","?_«»°[]',"}};
    final String nome,ok;String testo;private int modo,premuto=-1;private boolean maiuscola,righe;private TextBox box;
    Tastiera(String n,String t,String o,boolean piu){nome=n;testo=t;ok=o;righe=piu;maiuscola=t.length()==0;}
    abstract void fatto(String s);
    /** Si puo' confermare senza scrivere niente? */
    boolean vuoto(){return false;}
    private int y0(){return u.H-5*A-4;}
    void disegna(Graphics c){
        int y=y0(),W=u.W;u.testata(c,nome);
        Vector r=u.m.righe(T.u(testo,"_"),W-32);int max=(y-Ui.TESTA-20)/32,p=Math.max(0,r.size()-max);
        for(int i=p;i<r.size();i++)u.m.scrivi(c,(String)r.elementAt(i),T.BIANCO,16,Ui.TESTA+10+(i-p)*32);
        c.setColor(Ui.FONDO);c.fillRect(0,y-6,W,u.H-y+6);
        for(int j=0;j<4;j++){
            String s=TASTI[modo][j];int n=s.length();
            for(int i=0;i<n;i++){
                char k=s.charAt(i);int a=i*W/n,b=(i+1)*W/n;boolean f=k=='^'||k=='<',giu=premuto==j*20+i;
                c.setColor(giu||k=='^'&&maiuscola?Ui.LIME:f?Ui.BORDO:0x2A3216);c.fillRect(a+2,y+j*A+2,b-a-4,A-4);int col=giu||k=='^'&&maiuscola?T.NERO:T.BIANCO;
                if(k=='<')u.icona(c,I.INDIETRO,giu?2:1,false,(a+b)/2-15,y+j*A+11);else if(k=='^')u.t.centro(c,"Aa",col,a,y+j*A+11,b-a);
                else u.g.centro(c,String.valueOf(maiuscola?Character.toUpperCase(k):k),col,a,y+j*A+(A-u.g.alto)/2,b-a);
            }
        }
        int z=y+4*A;int[] x=riga();String[] t={modo==0?"123":"abc","Nokia","spazio",".","a capo",ok};
        for(int i=0;i<6;i++)if(x[i+1]>x[i])tasto(c,t[i],x[i],x[i+1]-x[i],z,i==5);
    }
    private int[] riga(){int W=u.W;return righe?new int[]{0,52,118,190,222,290,W}:new int[]{0,60,128,230,270,270,W};}
    private void tasto(Graphics c,String s,int x,int w,int y,boolean forte){c.setColor(forte?Ui.LIME:Ui.BORDO);c.fillRect(x+2,y+2,w-4,A-4);u.t.centro(c,s,forte?T.NERO:T.BIANCO,x+2,y+11,w-4);}
    private int quale(int x,int y){int j=(y-y0())/A;if(y<y0()||j>3)return -1;return j*20+Math.min(TASTI[modo][j].length()-1,Math.max(0,x)*TASTI[modo][j].length()/u.W);}
    void giu(int x,int y){premuto=quale(x,y);u.repaint();}
    void trascina(int dx,int dy){}
    void rilascia(){if(premuto>=0)batti(premuto);premuto=-1;}
    boolean premuto(int x,int y){if(premuto>=0&&TASTI[modo][premuto/20].charAt(premuto%20)=='<'){testo="";maiuscola=true;premuto=-1;return true;}return false;}
    void tocco(int x,int y){
        if(premuto>=0){batti(premuto);premuto=-1;return;}
        if(y<y0()+4*A)return;
int[] r=riga();int k=0;while(k<5&&x>=r[k+1])k++;
        if(k==0)modo=1-modo;else if(k==1)nokia();else if(k==2)metti(" ");else if(k==3)metti(".");else if(k==4){metti("\n");maiuscola=true;}else conferma(testo);
    }
    private void batti(int k){
        char c=TASTI[modo][k/20].charAt(k%20);
        if(c=='^')maiuscola=!maiuscola;else if(c=='<'){if(testo.length()>0)testo=testo.substring(0,testo.length()-1);if(testo.length()==0)maiuscola=true;}
        else{metti(String.valueOf(maiuscola?Character.toUpperCase(c):c));maiuscola=false;}
    }
    private void metti(String s){testo=T.u(testo,s);int n=testo.length();if(s.equals(" ")&&n>1&&".?!".indexOf(testo.charAt(n-2))>=0)maiuscola=true;}
    private void conferma(String s){s=s.trim();if(s.length()==0&&!vuoto())return;u.indietro();fatto(s);}
    private void nokia(){
        box=new TextBox(nome,testo,Math.max(4000,testo.length()+500),TextField.ANY);box.addCommand(new Command("OK",Command.OK,1));box.addCommand(new Command("Indietro",Command.BACK,2));box.setCommandListener(this);u.display.setCurrent(box);
    }
    public void commandAction(Command c,Displayable d){if(c.getCommandType()==Command.OK)testo=box.getString();box=null;u.display.setCurrent(u);u.setFullScreenMode(true);u.repaint();}
}
