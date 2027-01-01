import java.util.*;
import javax.microedition.lcdui.*;

/** Schermata principale. */
final class Inizio extends Vista {
    private static final String[] N={"Mappa","GPS","SOS","Manuali","Wikipedia","Memoria","Radio","Trasmetti","Strumenti"};
    private static final int[] IC={I.MAPPA,I.GPS,I.SOS,I.MANUALI,I.WIKI,I.MEMORIA,I.RADIO,I.TRASMETTI,I.STRUMENTI};
    private String ora="";private boolean detto;private int y0=192,h=150;
    boolean testata(){return false;}
    boolean vivo(){String o=T.ora(System.currentTimeMillis());return !o.equals(ora)||u.gps.acceso;}
    void aperta(){if(u.mem.errore)u.avvisa("Non riesco a leggere la memoria: le note potrebbero mancare.");else if(u.mem.rotte>0){u.avvisa(T.u(T.n(u.mem.rotte)," voci salvate sono illeggibili. Le altre sono al sicuro."));u.mem.rotte=0;}
        else if(!detto){detto=true;String s=Scorta.avviso(u.mem);if(s!=null)u.avvisa(s);}}
    void disegna(Graphics c){
        int W=u.W;long t=System.currentTimeMillis();ora=T.ora(t);
        u.t.scrivi(c,T.data(t,true),T.GRIGIO,14,6);u.t.scrivi(c,ora,T.BIANCO,W-14-u.t.largo(ora),6);int b=Batteria.adesso();if(b>=0){String s=T.u(T.n(b),"%");u.t.scrivi(c,s,b<=15?T.LIME:T.GRIGIO,W-28-u.t.largo(ora)-u.t.largo(s),6);}
        c.drawImage(u.logo,W/2,40,Graphics.TOP|Graphics.HCENTER);
        u.smusso(c,Ui.BIANCO,12,118,W-24,62);u.icona(c,I.CERCA,2,false,28,134);u.g.scrivi(c,"Chiedi o cerca",T.NERO,70,118+(62-u.g.alto)/2);
        int w=(W-24-16)/3;h=Math.min(130,(u.H-Ui.PIEDE-52-y0)/3);
        for(int i=0;i<9;i++){int x=12+i%3*(w+8),y=y0+i/3*(h+8);u.riquadro(c,Ui.BORDO,x,y,w,h);u.icona(c,IC[i],0,true,x+(w-54)/2,y+6);T f=u.m.largo(N[i])>w-6?u.t:u.m;if(i==1&&u.gps.acceso)u.t.centro(c,u.gps.cerca()?T.u("cerco ",u.gps.durata()):u.gps.prec==u.gps.prec?T.metri(u.gps.prec):"acceso",T.LIME,x+4,y+h-34,w-8);else f.centro(c,N[i],T.BIANCO,x+2,y+h-34+(u.m.alto-f.alto)/2,w-4);}
        Voce v=u.mem.ultimoLuogo();int y=y0+3*h+22;
        if(v!=null)u.t.scrivi(c,u.t.taglia(v.titolo,W-60-u.t.largo(T.quando(v.data))),T.BIANCO,u.t.scrivi(c,"Ultimo: ",T.GRIGIO,14,y),y);
        if(v!=null)u.t.scrivi(c,T.quando(v.data),T.GRIGIO,W-14-u.t.largo(T.quando(v.data)),y);
        else u.t.scrivi(c,"Salva qui la bici, l'auto o un punto utile",T.GRIGIO,14,y);
        u.piede(c,new String[]{"Portami lì","+ Salva qui"},1);
    }
    void tocco(int x,int y){
        if(y>=u.H-Ui.PIEDE){u.apri(u.qualePiede(x,y,2)==0?(Vista)new Mete():new Salva(null));return;}
        if(y>=112&&y<186){Chiedi k=new Chiedi(null);u.apri(k);k.premi(0);return;}
        if(y>=y0+3*h+18){Voce v=u.mem.ultimoLuogo();if(v!=null)u.apri(new Ritorno(v));return;}
        if(y<y0)return;int i=Math.min(2,x*3/u.W)+Math.min(2,(y-y0)/(h+8))*3;
        u.apri(i==0?(Vista)new Carta(null):i==1?(Vista)new Satelliti():i==2?(Vista)new Sos():i==3?(Vista)new Indice():i==4?(Vista)new Wikipedia():i==5?(Vista)new Ricordi():i==6?(Vista)new Radio():i==7?(Vista)new Trasmetti():new Strumenti());
    }
}
