import java.util.*;
import javax.microedition.lcdui.*;

/** Riga di un elenco. dato e' libero per chi la crea. */
final class Riga {
    int icona;boolean allarme;String titolo,sotto,destra;Object dato;Image img;
    Riga(int i,String a,String b,Object d){icona=i;titolo=a;sotto=b;dato=d;}
}
/** Elenco a scorrimento con testata, linguette e pulsanti. */
abstract class Elenco extends Vista {
    String nome="",vuoto="Qui non c'è ancora niente.";Vector righe=new Vector();String[] piede={},schede={};int forte=0,scheda,scorri;
    int alta(){return 68;}
    int cima(){return Ui.TESTA+(schede.length>0?50:0);}
    int fondo(){return u.H-(piede.length>0?Ui.PIEDE:0);}
    abstract void riempi();
    void aperta(){riempi();limita();}
    void limita(){scorri=Math.max(0,Math.min(scorri,righe.size()*alta()-(fondo()-cima())));}
    void trascina(int dx,int dy){scorri-=dy;limita();}
    void metti(int i,String a,String b,Object d){righe.addElement(new Riga(i,a,b,d));}
    void disegna(Graphics c){
        int y0=cima(),y1=fondo(),h=alta(),W=u.W;c.setClip(0,y0,W,y1-y0);
        if(righe.size()==0){Vector v=u.t.righe(vuoto,W-48);for(int i=0;i<v.size();i++)u.t.scrivi(c,(String)v.elementAt(i),T.GRIGIO,24,y0+30+i*28);}
        for(int i=scorri/h;i<righe.size();i++){
            int y=y0+i*h-scorri;if(y>=y1)break;Riga r=(Riga)righe.elementAt(i);
            int x=r.icona<0&&r.img==null?16:58;if(r.img!=null)c.drawImage(r.img,11,y+(h-r.img.getHeight())/2,20);else if(r.icona>=0)u.icona(c,r.icona,0,false,14,y+19);
            int d=W-42;if(r.destra!=null&&r.destra.length()>0){d=W-16-u.t.largo(r.destra);if(r.allarme){d-=8;u.smusso(c,Ui.ROSSO,d-10,y+15,u.t.largo(r.destra)+20,38);}u.t.scrivi(c,r.destra,r.allarme?T.NERO:T.LIME,d,y+20);d-=r.allarme?18:8;}else u.icona(c,I.AVANTI,2,false,W-38,y+19);
            boolean due=r.sotto!=null&&r.sotto.length()>0;
            u.g2(c,r.titolo,x,y+(due?7:19),d-x);if(due)u.t.scrivi(c,u.t.taglia(r.sotto,d-x),T.GRIGIO,x,y+36);
            c.setColor(Ui.BORDO);c.fillRect(0,y+h-1,W,1);
        }
        int tot=righe.size()*h;if(tot>y1-y0){int b=Math.max(30,(y1-y0)*(y1-y0)/tot);c.setColor(Ui.LIME);c.fillRect(W-4,y0+(y1-y0-b)*scorri/Math.max(1,tot-(y1-y0)),4,b);}
        c.setClip(0,0,W,u.H);
        if(schede.length>0){
            int w=W/schede.length;c.setColor(Ui.NERO);c.fillRect(0,Ui.TESTA,W,50);
            for(int i=0;i<schede.length;i++){u.t.centro(c,schede[i],i==scheda?T.LIME:T.GRIGIO,i*w,Ui.TESTA+10,w);c.setColor(i==scheda?Ui.LIME:Ui.BORDO);c.fillRect(i*w,Ui.TESTA+46,w,4);}
        }
        u.testata(c,nome);if(piede.length>0)u.piede(c,piede,forte);
    }
    void tocco(int x,int y){
        int p=piede.length>0?u.qualePiede(x,y,piede.length):-1;
        if(p>=0){premi(p);return;}
        if(schede.length>0&&y>=Ui.TESTA&&y<cima()){scheda=Math.min(schede.length-1,x*schede.length/u.W);scorri=0;riempi();return;}
        int i=(y-cima()+scorri)/alta();if(y>=cima()&&y<fondo()&&i>=0&&i<righe.size())scegli((Riga)righe.elementAt(i));
    }
    void scegli(Riga r){} void premi(int i){}
}
/** Domanda con due risposte. */
abstract class Conferma extends Vista {
    final String nome,testo,si;
    Conferma(String a,String b,String c){nome=a;testo=b;si=c;}
    void disegna(Graphics c){u.testata(c,nome);Vector v=u.t.righe(testo,u.W-40);for(int i=0;i<v.size();i++)u.t.scrivi(c,(String)v.elementAt(i),T.BIANCO,20,90+i*30);u.piede(c,new String[]{"Annulla",si},1);}
    void tocco(int x,int y){int p=u.qualePiede(x,y,2);if(p==0)u.indietro();else if(p==1){u.indietro();fai();}}
    abstract void fai();
}
/** Un pezzo di pagina. tipo: vedi le costanti. */
final class Blocco {
    static final int TITOLO=0,CAPO=1,TESTO=2,GRIGIO=3,AVVISO=4,DOMANDA=5,LINK=6,PULSANTE=7,LIME=8,PASSO=9,FOTO=10;Image img;
    int tipo,icona,y,h;String testo,sotto,numero;Vector righe;Object dato;
    Blocco(int t,String s){tipo=t;testo=s;}
    Blocco(int t,int i,String s,String b,Object d){tipo=t;icona=i;testo=s;sotto=b;dato=d;}
}
/** Pagina di blocchi a scorrimento: schede, note e conversazione. */
abstract class Pagina extends Vista {
    String nome="";final Vector blocchi=new Vector();String[] piede={};int forte=0,scorri,alta;private int largo;private boolean grosso;
    int fondo(){return u.H-(piede.length>0?Ui.PIEDE:0);}
    void limita(){scorri=Math.max(0,Math.min(scorri,alta-(fondo()-Ui.TESTA)));}
    void trascina(int dx,int dy){scorri-=dy;limita();}
    void metti(Blocco b){blocchi.addElement(b);largo=0;}
    void ridisponi(){largo=0;}
    /** Testo normale; le righe che iniziano con «1. » diventano passi numerati. */
    void testo(String s){
        String[] r=T.dividi(s,'\n');StringBuffer b=new StringBuffer();
        for(int i=0;i<r.length;i++){
            String q=r[i];int p=q.indexOf(". ");boolean passo=p>0&&p<3;for(int k=0;passo&&k<p;k++)if(q.charAt(k)<'0'||q.charAt(k)>'9')passo=false;
            if(passo){if(b.length()>0)metti(new Blocco(Blocco.TESTO,b.toString()));b.setLength(0);Blocco x=new Blocco(Blocco.PASSO,q.substring(p+2));x.numero=q.substring(0,p);metti(x);}
            else{if(b.length()>0)b.append('\n');b.append(q);}
        }
        if(b.length()>0)metti(new Blocco(Blocco.TESTO,b.toString()));
    }
    synchronized void impagina(){
        boolean gr=u.grande();if(largo==u.W&&grosso==gr)return;largo=u.W;grosso=gr;int y=14,w=u.W-32;
        for(int i=0;i<blocchi.size();i++){
            Blocco b=(Blocco)blocchi.elementAt(i);T f=b.tipo==Blocco.TITOLO?u.g:gr?u.m:u.t;int passo=b.tipo==Blocco.TITOLO?34:gr?32:27;
            int max=b.tipo==Blocco.PASSO?w-46:b.tipo==Blocco.AVVISO?w-24:b.tipo==Blocco.DOMANDA?w-60:b.tipo==Blocco.LINK?w-84:b.tipo==Blocco.PULSANTE?w-28:w;
            b.righe=f.righe(b.testo,max);if(b.tipo==Blocco.CAPO)y+=8;b.y=y;int n=Math.max(1,b.righe.size())*passo;
            if(b.tipo==Blocco.PASSO)n=Math.max(n,36);else if(b.tipo==Blocco.AVVISO||b.tipo==Blocco.DOMANDA)n+=18;
            else if(b.tipo==Blocco.LINK)n=Math.max(60,n+(b.sotto!=null?26:0)+16);else if(b.tipo==Blocco.PULSANTE)n+=24;else if(b.tipo==Blocco.FOTO)n=((Image)b.dato).getHeight();
            b.h=n;y+=n+(b.tipo==Blocco.CAPO?2:b.tipo==Blocco.PULSANTE?8:12);
        }
        alta=y+10;limita();
    }
    void disegna(Graphics c){
        impagina();int y0=Ui.TESTA,y1=fondo(),W=u.W;c.setClip(0,y0,W,y1-y0);
        for(int i=0;i<blocchi.size();i++){Blocco b=(Blocco)blocchi.elementAt(i);if(b.righe==null)continue;int y=y0+b.y-scorri;if(y>y1)break;if(y+b.h>=y0)blocco(c,b,y,W);}
        if(alta>y1-y0){int h=Math.max(30,(y1-y0)*(y1-y0)/alta);c.setColor(Ui.LIME);c.fillRect(W-4,y0+(y1-y0-h)*scorri/Math.max(1,alta-(y1-y0)),4,h);}
        c.setClip(0,0,W,u.H);u.testata(c,nome);if(piede.length>0)u.piede(c,piede,forte);
    }
    private void blocco(Graphics c,Blocco b,int y,int W){
        int x=16,passo=grosso?32:27,col=T.BIANCO,k=b.tipo;T f=grosso?u.m:u.t;
        if(k==Blocco.TITOLO){f=u.g;passo=34;col=T.LIME;}else if(k==Blocco.CAPO||k==Blocco.LIME)col=T.LIME;else if(k==Blocco.GRIGIO)col=T.GRIGIO;
        else if(k==Blocco.AVVISO){c.setColor(Ui.BIANCO);c.fillRect(16,y,W-32,b.h);x=28;y+=9;col=T.NERO;}
        else if(k==Blocco.DOMANDA){int w=0;for(int i=0;i<b.righe.size();i++)w=Math.max(w,f.largo((String)b.righe.elementAt(i)));x=W-28-w;c.setColor(Ui.BORDO);c.fillRect(x-12,y,w+24,b.h);y+=9;}
        else if(k==Blocco.PASSO){c.setColor(Ui.LIME);c.fillRect(16,y,34,34);u.g.centro(c,b.numero,T.NERO,16,y+(34-u.g.alto)/2,34);x=62;y+=3;}
        else if(k==Blocco.LINK){u.riquadro(c,Ui.LIME,16,y,W-32,b.h);if(b.img!=null)c.drawImage(b.img,25,y+(b.h-36)/2,20);else u.icona(c,b.icona,0,false,28,y+(b.h-30)/2);u.icona(c,I.AVANTI,0,false,W-50,y+(b.h-30)/2);x=68;y+=(b.h-b.righe.size()*passo-(b.sotto!=null?26:0))/2;}
        else if(k==Blocco.FOTO){c.drawImage((Image)b.dato,W/2,y,Graphics.TOP|Graphics.HCENTER);return;}
        else if(k==Blocco.PULSANTE){c.setColor(Ui.FONDO);c.fillRect(16,y,W-32,b.h);x=30;y+=12;}
        for(int i=0;i<b.righe.size();i++){f.scrivi(c,(String)b.righe.elementAt(i),col,x,y);y+=passo;}
        if(k==Blocco.LINK&&b.sotto!=null)u.t.scrivi(c,u.t.taglia(b.sotto,W-120),T.GRIGIO,x,y-2);
    }
    void tocco(int x,int y){
        int p=piede.length>0?u.qualePiede(x,y,piede.length):-1;if(p>=0){premi(p);return;}
        y+=scorri-Ui.TESTA;for(int i=0;i<blocchi.size();i++){Blocco b=(Blocco)blocchi.elementAt(i);if((b.tipo==Blocco.LINK||b.tipo==Blocco.PULSANTE)&&y>=b.y&&y<b.y+b.h){tocca(b);return;}}
    }
    void tocca(Blocco b){} void premi(int i){}
    void vai(int i){impagina();if(i>=0&&i<blocchi.size()){scorri=((Blocco)blocchi.elementAt(i)).y-10;limita();}}
}
