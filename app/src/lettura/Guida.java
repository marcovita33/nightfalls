import java.io.*;
import java.util.*;
import javax.microedition.lcdui.*;

/** Un passo: poche parole, un tempo, un ritmo, al massimo quattro pulsanti. */
final class Passo{String id,titolo,testo,ripeti,nota,avviso,figura;int secondi,bpm,fra;String[] pulsanti,mete;}
final class Percorso{
    String id,titolo,sotto,scheda,fonte;int icona;Passo[] passi;
    Passo passo(String s){for(int i=0;i<passi.length;i++)if(passi[i].id.equals(s))return passi[i];return null;}
    private static Percorso[] tutti;
    /** Le guide preparate da tools/jar/guide.py. */
    static Percorso[] tutti(){
        if(tutti!=null)return tutti;DataInputStream d=null;
        try{
            d=new DataInputStream(new Percorso().getClass().getResourceAsStream("/guide.dat"));Percorso[] g=new Percorso[d.readUnsignedByte()];
            for(int i=0;i<g.length;i++){
                Percorso p=g[i]=new Percorso();p.id=d.readUTF();p.titolo=d.readUTF();p.sotto=d.readUTF();p.icona=d.readUnsignedByte();p.scheda=d.readUTF();p.fonte=d.readUTF();p.passi=new Passo[d.readUnsignedByte()];
                for(int j=0;j<p.passi.length;j++){
                    Passo s=p.passi[j]=new Passo();s.id=d.readUTF();s.titolo=d.readUTF();s.testo=d.readUTF();s.secondi=d.readUnsignedShort();s.ripeti=d.readUTF();s.bpm=d.readUnsignedByte();s.nota=d.readUTF();s.fra=d.readUnsignedShort();s.avviso=d.readUTF();s.figura=d.readUTF();
                    int n=d.readUnsignedByte();s.pulsanti=new String[n];s.mete=new String[n];for(int k=0;k<n;k++){s.pulsanti[k]=d.readUTF();s.mete[k]=d.readUTF();}
                }
            }
            tutti=g;
        }catch(IOException e){tutti=new Percorso[0];}finally{if(d!=null)try{d.close();}catch(IOException e){}}
        return tutti;
    }
    static Percorso da(String id){Percorso[] g=tutti();for(int i=0;i<g.length;i++)if(g[i].id.equals(id))return g[i];return null;}
}
final class Guidami extends Elenco {
    Guidami(){nome="Guidami";}
    void riempi(){righe.removeAllElements();Percorso[] g=Percorso.tutti();for(int i=0;i<g.length;i++)metti(g[i].icona,g[i].titolo,g[i].sotto,g[i].id);metti(I.MANUALI,"Tutte le altre schede","Primo soccorso e senza soccorsi",null);}
    void scegli(Riga r){u.apri(r.dato==null?(Vista)new Indice():new Guida((String)r.dato));}
}
/** Un'emergenza un passo alla volta. Tempi e ritmo partono da soli, gli orari finiscono nel Diario. */
final class Guida extends Vista implements Runnable {
    private static final int A=58,S=66;
    private Percorso g;private Passo p;private final Stack strada=new Stack();private final StringBuffer registro=new StringBuffer();private Voce diario;private Image figura;
    private long fine,suonato;private boolean entrata;private volatile int giro;private boolean colpo;
    Guida(String id){int k=id.indexOf('#');g=Percorso.da(k<0?id:id.substring(0,k));p=k<0?g.passi[0]:g.passo(id.substring(k+1));}
    void aperta(){if(!entrata)entra();else ritmo();}
    void nascosta(){giro++;}void chiusa(){giro++;}
    private void ritmo(){giro++;if(p.bpm>0)new Thread(this).start();}
    private void entra(){
        figura=Manuali.figura(p.figura);entrata=true;fine=p.secondi>0?System.currentTimeMillis()+p.secondi*1000L:0;suonato=0;ritmo();
        if(p.nota.length()>0)segna(p.nota);
        if(p.fra>0)Sveglie.metti(u,System.currentTimeMillis()+p.fra*60000L,0,p.avviso);
    }
    private void segna(String s){
        long t=System.currentTimeMillis();if(diario==null){diario=new Voce(Voce.DIARIO);diario.titolo=T.u("Guidami: ",g.titolo);if(u.gps.valida()){diario.lat=u.gps.lat;diario.lon=u.gps.lon;diario.prec=(float)u.gps.prec;}}
        registro.append(T.ora(t)).append("  ").append(s).append('\n');String e=u.mem.salva(diario,registro.toString());if(e!=null)u.avvisa(e);
    }
    /** Il metronomo: un suono a ogni spinta. */
    public void run(){
        int io=giro;long q=System.currentTimeMillis();
        while(io==giro){colpo=!colpo;u.nota(80,60);u.repaint();q+=60000/p.bpm;long a=q-System.currentTimeMillis();if(a>0)try{Thread.sleep(a);}catch(InterruptedException e){}else q=System.currentTimeMillis();}
    }
    boolean vivo(){
        if(fine==0)return false;long t=System.currentTimeMillis();u.luce(true);
        if(t>=fine){
            if(suonato==0){final Ui k=u;new Thread(){public void run(){for(int i=0;i<3;i++){k.vibra(400);k.nota(88,300);try{Thread.sleep(450);}catch(InterruptedException e){}}}}.start();}
            if(p.ripeti.length()>0){u.avvisa(p.ripeti);fine=t+p.secondi*1000L;}else suonato=t;
        }
        return true;
    }
    void disegna(Graphics c){
        int W=u.W,n=p.pulsanti.length,y=Ui.TESTA+10;u.testata(c,g.titolo);
        Vector r=u.g.righe(p.titolo,W-32);for(int i=0;i<r.size();i++,y+=40)u.g.scrivi(c,(String)r.elementAt(i),T.LIME,16,y);
        if(figura!=null){c.drawImage(figura,W/2,y,Graphics.TOP|Graphics.HCENTER);y+=figura.getHeight()+6;}
        r=u.m.righe(p.testo,W-32);for(int i=0;i<r.size();i++,y+=33)u.m.scrivi(c,(String)r.elementAt(i),T.BIANCO,16,y);
        if(p.secondi>0){
            long s=fine>0?Math.max(0,(fine-System.currentTimeMillis()+999)/1000):p.secondi;String o=s>=3600?T.u(T.n(s/3600),":",T.u(T.due((int)(s/60%60)),":",T.due((int)(s%60)))):T.u(T.n(s/60),":",T.due((int)(s%60)));
            if(suonato>0){u.smusso(c,Ui.LIME,16,y+6,W-32,58);u.g.centro(c,"Tempo finito",T.NERO,16,y+6+(58-u.g.alto)/2,W-32);}
            else{u.num.scrivi(c,o,T.LIME,16,y);if(p.bpm>0){c.setColor(colpo?Ui.LIME:Ui.BORDO);c.fillArc(W-78,y+4,62,62,0,360);}}
        }
        for(int i=0;i<n;i++){int b=u.H-6-(n-i)*S+4;boolean f=i==0;u.smusso(c,f?Ui.LIME:Ui.BORDO,12,b,W-24,A);u.g.centro(c,p.pulsanti[i],f?T.NERO:T.BIANCO,16,b+(A-u.g.alto)/2,W-32);}
    }
    void tocco(int x,int y){int n=p.pulsanti.length,i=(y-(u.H-6-n*S))/S;if(y>=u.H-6-n*S&&i>=0&&i<n)vai(p.mete[i]);}
    private void vai(String m){
        if(m.equals("fine")){boolean d=diario!=null;if(d)segna("Fine");u.chiudi(d?"Ho scritto gli orari nel Diario.":null);return;}
        if(m.equals("manuali")){u.apri(new Indice());return;}
        if(m.startsWith("scheda:")){u.apri(new Lettura(u.man.scheda(m.substring(7)),0));return;}
        if(m.startsWith("porta:")){u.apri(new Posti(m.charAt(6)));return;}
        Passo q=g.passo(m);Percorso h=g;if(q==null){int k=m.indexOf('#');h=Percorso.da(k<0?m:m.substring(0,k));q=k<0?h.passi[0]:h.passo(m.substring(k+1));}
        strada.push(new Object[]{g,p});g=h;p=q;entra();
    }
    int avviso(){return u.H-6-p.pulsanti.length*S;}
    boolean torna(){if(strada.empty())return false;Object[] o=(Object[])strada.pop();g=(Percorso)o[0];p=(Passo)o[1];giro++;figura=Manuali.figura(p.figura);fine=p.secondi>0?System.currentTimeMillis()+p.secondi*1000L:0;suonato=0;ritmo();u.repaint();return true;}
}
