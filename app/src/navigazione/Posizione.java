import java.util.*;
import javax.microedition.lcdui.*;

/** GPS: cielo, barre del segnale, coordinate. */
final class Satelliti extends Vista {
    boolean vivo(){u.gps.serve();return true;}
    void disegna(Graphics c){
        Gps g=u.gps;int W=u.W;u.testata(c,"GPS");String[] piede={"Comandi",g.errore!=null?"Riprova":g.spento()?"Accendi":"Mappa","+ Salva"};
        if(g.errore!=null){Vector r=u.t.righe(g.errore,W-32);for(int i=0;i<r.size();i++)u.t.scrivi(c,(String)r.elementAt(i),T.BIANCO,16,76+i*28);u.piede(c,piede,1);return;}
        Vector v=g.visti;int cx=94,cy=156,r=76;
        c.setColor(Ui.BORDO);c.drawArc(cx-r,cy-r,2*r,2*r,0,360);c.drawArc(cx-r/2,cy-r/2,r,r,0,360);c.drawLine(cx-r,cy,cx+r,cy);c.drawLine(cx,cy-r,cx,cy+r);u.t.centro(c,"N",T.BIANCO,cx-20,64,40);
        for(int i=v.size()-1;i>=0;i--){
            int[] k=(int[])v.elementAt(i);if(k[1]<0||k[2]<0)continue;double a=Math.toRadians(k[2]);int d=(90-k[1])*r/90,x=cx+(int)(Math.sin(a)*d),y=cy-(int)(Math.cos(a)*d);boolean f=k[3]>0;
            c.setColor(f?Ui.LIME:Ui.GRIGIO);c.fillArc(x-12,y-12,24,24,0,360);if(!f){c.setColor(0);c.fillArc(x-10,y-10,20,20,0,360);}u.t.centro(c,T.n(k[0]%1000),f?T.NERO:T.BIANCO,x-12,y-u.t.alto/2,24);
        }
        int x=188;boolean ok=g.valida();
        if(g.elenco()){int e=u.num.scrivi(c,T.n(g.agganciati()),T.LIME,x,66);u.g.scrivi(c,T.u("su ",T.n(v.size())),T.GRIGIO,e+8,92);u.t.scrivi(c,g.usati>=0?"satelliti agganciati":"satelliti con segnale",T.BIANCO,x,130);}
        else{u.g.scrivi(c,ok?"Agganciato":g.spento()?"Spento":g.temporaneo&&!g.cerca()?"Segnale perso":"Cerco...",T.LIME,x,76);u.t.scrivi(c,ok?T.u("alle ",T.ora(g.tempo)):g.spento()?"":T.u("da ",g.durata()," minuti"),T.BIANCO,x,112);}
        u.t.scrivi(c,ok?"Posizione valida":g.spento()?"Nessuna ricerca":T.u("Cerco da ",g.durata()),ok?T.LIME:T.GRIGIO,x,166);
        if(g.quota==g.quota&&g.nota()&&!Double.isInfinite(g.quota))u.t.scrivi(c,T.u("Quota ",T.n((long)g.quota)," m"),T.GRIGIO,x,194);
        int base=336,n=Math.min(12,v.size());
        for(int i=0;i<n;i++){
            int[] k=(int[])v.elementAt(i);int l=Math.min(41,(W-28)/n),h=Math.max(4,Math.min(70,Math.max(0,k[3])*70/48)),bx=14+i*l;boolean f=k[3]>0;
            c.setColor(f?Ui.LIME:Ui.GRIGIO);if(f)c.fillRect(bx,base-h,l-5,h);else c.drawRect(bx,base-h,l-6,h-1);u.t.centro(c,T.n(k[0]%1000),f?T.BIANCO:T.GRIGIO,bx-2,base+2,l);
        }
        if(n==0){Vector q=u.t.righe(g.elenco()?g.secondi()<30?"Ascolto il cielo: i primi satelliti compaiono tra poco.":"Nessun satellite in vista. Spostati all'aperto, lontano da muri e alberi.":g.spento()?"Il GPS è spento. Tocca Accendi per cercare la posizione.":ok?"Il telefono dà la posizione, ma non la lista dei satelliti. La precisione dice quanto è buono il segnale.":g.aiutoFermo?"I satelliti compaiono dopo la prima posizione. Per vederli subito, la prossima volta entra dall'icona «Nightfalls GPS»: apre lei l'app.":g.secondi()<120?"Il Nokia passa i satelliti alle app solo dopo la prima posizione. Intanto cerco: puoi usare il resto, ti avviso io.":g.secondi()<600?"È normale che ci voglia qualche minuto, se il GPS era spento da ore. Resta fermo, a cielo aperto, con lo schermo verso l'alto.":"Troppo tempo: qui il segnale non arriva. Esci o cambia posto, poi Comandi e Ricomincia.",W-32);for(int i=0;i<q.size();i++)u.t.scrivi(c,(String)q.elementAt(i),T.GRIGIO,16,256+i*27);}
        c.setColor(Ui.BORDO);c.fillRect(14,370,W-28,1);
        if(g.nota()){
            u.g.scrivi(c,Gps.gradi(g.lat,"N","S"),T.BIANCO,14,378);u.g.scrivi(c,Gps.gradi(g.lon,"E","O"),T.BIANCO,14,412);
            String p=g.prec==g.prec?T.metri(g.prec):"?";u.t.scrivi(c,"Precisione",T.GRIGIO,W-14-u.t.largo("Precisione"),380);u.g.scrivi(c,p,T.BIANCO,W-14-u.g.largo(p),408);
            String s=!ok?T.u("Ultima posizione: ",T.quando(g.tempo)):g.vel==g.vel&&g.vel>.8?T.u(T.dec(g.vel*3.6,1)," km/h",g.rotta==g.rotta?T.u(" verso ",Mate.vento(g.rotta)):""):"Fermo";u.t.scrivi(c,s,T.GRIGIO,14,450);
        }else u.t.scrivi(c,g.conAiuto?"Per le coordinate ne servono almeno 4.":"Coordinate e satelliti compaiono insieme.",T.GRIGIO,14,384);
        Voce l=u.mem.ultimoLuogo();
        if(l!=null){c.setColor(Ui.FONDO);c.fillRect(14,486,W-28,58);u.icona(c,I.GPS,0,false,24,500);String d=g.nota()?T.metri(Mate.distanza(g.lat,g.lon,l.lat,l.lon)):"";u.g2(c,T.u("Torna: ",l.titolo),62,500,W-96-u.m.largo(d));u.m.scrivi(c,d,T.LIME,W-26-u.m.largo(d),500);}
        u.piede(c,piede,g.spento()?1:2);
    }
    void tocco(int x,int y){
        int p=u.qualePiede(x,y,3);if(p==0)u.apri(new Comandi());else if(p==1){if(u.gps.errore!=null||u.gps.spento())u.gps.riprova();else{Carta k=new Carta(null);u.apri(k);if(u.gps.nota())k.centra();}}else if(p==2)u.apri(new Salva(null));
        else if(y>=480){Voce l=u.mem.ultimoLuogo();if(l!=null)u.apri(new Ritorno(l));}
    }
}
/** Salva la posizione attuale, oppure un punto scelto sulla mappa. */
final class Salva extends Vista {
    private static final String[] NOMI={"Bici","Auto","Casa","Tenda","Acqua","Altro nome"};private final double[] punto;private boolean attesa=true;
    Salva(double[] p){punto=p;}
    boolean vivo(){if(punto==null)u.gps.serve();return punto==null;}
    private boolean pronto(){return punto!=null||u.gps.valida();}
    void disegna(Graphics c){
        Gps g=u.gps;u.testata(c,"Salva questo punto");int y=74,W=u.W;
        if(pronto()){u.g.scrivi(c,punto!=null?"Punto scelto sulla mappa":T.u("Precisione ",T.metri(g.prec)),T.LIME,16,y);u.t.scrivi(c,punto!=null?T.u(Gps.gradi(punto[0],"N","S"),", ",Gps.gradi(punto[1],"E","O")):g.prec>30?"Aspetta un po': migliora stando fermo.":g.coordinate(),T.GRIGIO,16,y+38);}
        else{u.g.scrivi(c,g.errore!=null?"GPS non disponibile":"Cerco la posizione...",T.BIANCO,16,y);u.t.scrivi(c,u.t.taglia(g.errore!=null?g.errore:g.elenco()?T.u(T.n(g.agganciati()),g.usati>=0?" satelliti agganciati su ":" satelliti con segnale su ",T.n(g.visti.size())):"All'aperto fa prima",W-32),T.GRIGIO,16,y+38);}
        u.t.scrivi(c,"Che cosa salvi?",T.BIANCO,16,154);int w=(W-32)/2;
        for(int i=0;i<6;i++){int x=12+i%2*(w+8),q=188+i/2*92;u.riquadro(c,pronto()?Ui.LIME:Ui.BORDO,x,q,w,82);u.g.centro(c,NOMI[i],pronto()?T.BIANCO:T.GRIGIO,x+4,q+(82-u.g.alto)/2,w-8);}
        u.piede(c,new String[]{g.errore!=null&&punto==null?"Riprova":"Annulla"},-1);
    }
    void tocco(int x,int y){
        if(y>=u.H-Ui.PIEDE){if(u.gps.errore!=null&&punto==null)u.gps.riprova();else u.indietro();return;}
        if(y<184||y>=188+3*92)return;int i=(y-188)/92*2+(x>u.W/2?1:0);
        if(!pronto()){u.avvisa("Aspetto la posizione: appena i riquadri diventano verdi puoi salvare.");return;}
        final double[] p=punto!=null?punto:new double[]{u.gps.lat,u.gps.lon,u.gps.prec};
        if(i<5)registra(NOMI[i],p);else u.apri(new Tastiera("Nome del punto","","OK",false){void fatto(String s){registra(s,p);}});
    }
    private void registra(String s,double[] p){
        Voce v=new Voce(Voce.LUOGO);v.titolo=s;v.lat=p[0];v.lon=p[1];if(p.length>2){v.prec=(float)p[2];v.sotto=T.u("precisione ",T.metri(p[2]));}else v.sotto="preso dalla mappa";
        String e=u.mem.salva(v,"");Ui k=u;k.indietro();k.avvisa(e!=null?e:T.u("Salvato: ",s));
    }
}
/** Freccia e distanza verso un punto. */
final class Ritorno extends Vista {
    final Voce v;Ritorno(Voce x){v=x;}
    boolean vivo(){u.gps.serve();return true;}
    void disegna(Graphics c){
        Gps g=u.gps;int W=u.W,cx=W/2,cy=196,r=118;u.testata(c,v.titolo);
        // Senza bussola il cerchio ha il nord in alto finche' non ci si muove; poi in alto c'e' la direzione di marcia.
        boolean moto=g.valida()&&g.rotta==g.rotta;double giro=moto?g.rotta:0;
        c.setColor(Ui.BORDO);for(int i=0;i<3;i++)c.drawArc(cx-r+i,cy-r+i,2*r-2*i,2*r-2*i,0,360);
        String[] n={"N","E","S","O"};for(int i=0;i<4;i++){double a=Math.toRadians(i*90-giro);u.g.centro(c,n[i],i==0?T.LIME:T.BIANCO,cx+(int)(Math.sin(a)*(r-20))-20,cy-(int)(Math.cos(a)*(r-20))-u.g.alto/2,40);}
        if(g.nota()){
            double d=Mate.distanza(g.lat,g.lon,v.lat,v.lon),b=Mate.rotta(g.lat,g.lon,v.lat,v.lon);
            if(d>Math.max(6,g.prec==g.prec?g.prec*.7:6)){
                double a=Math.toRadians(b-giro);int[] X={0,46,0,-46},Y={-76,48,22,48},x=new int[4],y=new int[4];for(int i=0;i<4;i++){x[i]=cx+(int)(X[i]*Math.cos(a)-Y[i]*Math.sin(a));y[i]=cy+(int)(X[i]*Math.sin(a)+Y[i]*Math.cos(a));}
                c.setColor(Ui.LIME);c.fillTriangle(x[0],y[0],x[1],y[1],x[2],y[2]);c.fillTriangle(x[0],y[0],x[2],y[2],x[3],y[3]);
            }else{c.setColor(Ui.LIME);c.fillArc(cx-34,cy-34,68,68,0,360);u.g.centro(c,"Qui",T.NERO,cx-34,cy-u.g.alto/2,68);}
            u.num.centro(c,T.metri(d),T.LIME,8,322,W-16);u.m.centro(c,T.u("verso ",Mate.vento(b)),T.BIANCO,8,390,W-16);
        }else u.g.centro(c,g.errore!=null?"GPS non disponibile":"Cerco la posizione...",T.BIANCO,8,340,W-16);
        String s=g.errore!=null?g.errore:!g.valida()&&g.nota()?T.u("Uso la posizione di ",T.quando(g.tempo),". Attendo il GPS."):moto?"La freccia segue la direzione in cui cammini.":"Cammina per una decina di metri: il telefono non ha la bussola e capisce la direzione dal movimento. Ora il nord è in alto.";
        Vector q=u.t.righe(s,W-40);for(int i=0;i<q.size()&&i<4;i++)u.t.centro(c,(String)q.elementAt(i),T.GRIGIO,20,436+i*27,W-40);
        u.piede(c,new String[]{"Satelliti","Strada a piedi"},1);
    }
    void tocco(int x,int y){int p=u.qualePiede(x,y,2);if(p==0)u.apri(new Satelliti());else if(p==1)u.apri(new Cammino(v));}
}
/** Mappa a tutto schermo. */
class Carta extends Vista {
    Voce meta;private boolean segui;private String cercato;private int cercX,cercY;
    Carta(Voce v){meta=v;}
    void aperta(){if(meta!=null&&cercato==null&&!segui){u.mappa.vai(meta.lat,meta.lon,Math.max(15,u.mappa.zoom));}else u.mappa.chiedi();}
    void nascosta(){u.mappa.ricorda();}void chiusa(){u.mappa.ricorda();}
    boolean vivo(){u.gps.serve();if(segui&&u.gps.nota()){int x=Mate.mx(u.gps.lon),y=Mate.my(u.gps.lat),l=70<<22-u.mappa.zoom;if(Math.abs(x-u.mappa.cx)>l||Math.abs(y-u.mappa.cy)>l){u.mappa.cx=x;u.mappa.cy=y;u.mappa.chiedi();}}return true;}
    void centra(){segui=true;if(u.gps.nota())u.mappa.vai(u.gps.lat,u.gps.lon,Math.max(15,u.mappa.zoom));else u.avvisa("Cerco la posizione: la mappa si sposta appena la trovo.");}
    void mostra(Luogo l){segui=false;cercato=l.nome;cercX=l.x;cercY=l.y;u.mappa.cx=l.x;u.mappa.cy=l.y;u.mappa.zoom=14;u.mappa.chiedi();}
    private void bandiera(Graphics c,int x,int y,String s,int col){
        c.setColor(0);c.fillArc(x-9,y-24,18,18,0,360);c.fillTriangle(x-9,y-13,x+9,y-13,x,y+1);c.setColor(col);c.fillArc(x-7,y-22,14,14,0,360);c.fillTriangle(x-7,y-13,x+7,y-13,x,y-2);
        int w=u.t.largo(s);c.setColor(0);c.fillRect(x+11,y-29,w+8,26);u.t.scrivi(c,s,T.LIME,x+15,y-30);
    }
    void disegna(Graphics c){
        Mappa m=u.mappa;Gps g=u.gps;int W=u.W,H=u.H;c.setClip(0,Ui.TESTA,W,H-Ui.TESTA);m.disegna(c);strada(c);
        if(g.passi>1){c.setColor(Ui.BIANCO);for(int i=1;i<g.passi;i++){int a=m.sx(g.scia[i*2-2]),b=m.sy(g.scia[i*2-1]),d=m.sx(g.scia[i*2]),e=m.sy(g.scia[i*2+1]);if(Math.max(a,d)>0&&Math.min(a,d)<W&&Math.max(b,e)>0&&Math.min(b,e)<H){c.drawLine(a,b,d,e);c.drawLine(a+1,b,d+1,e);}}}
        for(int i=u.mem.voci.size()-1;i>=0;i--){Voce v=(Voce)u.mem.voci.elementAt(i);if(v.tipo!=Voce.LUOGO)continue;int x=m.sx(Mate.mx(v.lon)),y=m.sy(Mate.my(v.lat));if(x>-60&&x<W+20&&y>Ui.TESTA&&y<H+20)bandiera(c,x,y,m.zoom>11||v==meta?v.titolo:"",Ui.LIME);}
        if(cercato!=null)bandiera(c,m.sx(cercX),m.sy(cercY),cercato,Ui.BIANCO);
        if(g.nota()){
            int x=m.sx(Mate.mx(g.lon)),y=m.sy(Mate.my(g.lat));
            if(meta!=null&&tratteggio()){c.setColor(Ui.LIME);c.setStrokeStyle(Graphics.DOTTED);c.drawLine(x,y,m.sx(Mate.mx(meta.lon)),m.sy(Mate.my(meta.lat)));c.setStrokeStyle(Graphics.SOLID);}
            if(g.prec==g.prec){int r=(int)(g.prec/(40075016.7*Math.cos(Math.toRadians(g.lat))/Mate.MONDO))>>22-m.zoom;if(r>12&&r<500){c.setColor(Ui.LIME);c.drawArc(x-r,y-r,2*r,2*r,0,360);}}
            c.setColor(0);c.fillArc(x-12,y-12,24,24,0,360);c.setColor(g.valida()?Ui.LIME:Ui.GRIGIO);c.fillArc(x-10,y-10,20,20,0,360);c.setColor(0xffffff);c.fillArc(x-5,y-5,10,10,0,360);
            if(g.valida()&&g.rotta==g.rotta&&g.vel>.8){double a=Math.toRadians(g.rotta);int s=(int)(Math.sin(a)*22),k=(int)(-Math.cos(a)*22),p=(int)(Math.cos(a)*7),q=(int)(Math.sin(a)*7);c.setColor(Ui.LIME);c.fillTriangle(x+s,y+k,x+s/2+p,y+k/2+q,x+s/2-p,y+k/2-q);}
        }
        // scala
        double mpp=40075016.7*Math.cos(Math.toRadians(Mate.lat(m.cy)))/Mate.MONDO*(1<<22-m.zoom);int[] P={1,2,5};int l=1,k=0;while(P[k%3]*l/mpp<50){k++;if(k%3==0)l*=10;}int lun=P[k%3]*l,w=(int)(lun/mpp),y=H-Ui.PIEDE-14;
        c.setColor(0);c.fillRect(8,y-26,Math.max(w,60)+12,34);c.setColor(Ui.BIANCO);c.fillRect(14,y,w,3);u.t.scrivi(c,lun<1000?T.u(T.n(lun)," m"):T.u(T.n(lun/1000)," km"),T.BIANCO,14,y-27);
        String cr="© OpenStreetMap, Overture";c.setColor(0);c.fillRect(W-10-u.t.largo(cr),H-Ui.PIEDE-26,W,26);u.t.scrivi(c,cr,T.GRIGIO,W-6-u.t.largo(cr),H-Ui.PIEDE-28);
        for(int i=0;i<2;i++){u.smusso(c,Ui.BORDO,W-66,250+i*66,56,58);c.setColor(Ui.BIANCO);c.fillRect(W-50,277+i*66,24,4);if(i==0)c.fillRect(W-40,267,4,24);}
        if(m.avviso.length()>0){Vector r=u.t.righe(m.avviso,W-28);c.setColor(0);c.fillRect(0,Ui.TESTA,W,r.size()*27+10);for(int i=0;i<r.size();i++)u.t.scrivi(c,(String)r.elementAt(i),T.BIANCO,14,Ui.TESTA+4+i*27);}
        else if(m.lavora){c.setColor(Ui.LIME);c.fillRect(0,Ui.TESTA,(int)(System.currentTimeMillis()/8%W),3);}
        if(!cartello(c)&&meta!=null&&g.nota()&&m.avviso.length()==0){String s=T.u(meta.titolo,": ",T.metri(Mate.distanza(g.lat,g.lon,meta.lat,meta.lon)));int q=u.m.largo(s);c.setColor(0);c.fillRect(8,Ui.TESTA+8,q+16,36);u.m.scrivi(c,s,T.LIME,16,Ui.TESTA+9);}
        c.setClip(0,0,W,H);u.testata(c,titolo());String[] p=pulsanti();u.piede(c,p,p.length-1);
    }
    // Quello che «Portami lì» cambia.
    void strada(Graphics c){} boolean cartello(Graphics c){return false;} boolean tratteggio(){return true;} String titolo(){return "Mappa";}
    String[] pulsanti(){return new String[]{"Cerca","Posti","Centra"};}
    void premi(int p){
        if(p==2)centra();else if(p==1)u.apri(new Mete());
        else{final Carta k=this;u.apri(new Tastiera("Cerca un paese","","Cerca",false){void fatto(String s){u.apri(new Paesi(k,s));}});}
    }
    void trascina(int dx,int dy){segui=false;u.mappa.sposta(dx,dy);}
    void rilascia(){u.mappa.chiedi();}
    boolean premuto(int x,int y){if(y<Ui.TESTA||y>=u.H-Ui.PIEDE||x>u.W-70&&y>=246&&y<380)return false;Mappa m=u.mappa;int X=m.cx+(x-u.W/2<<22-m.zoom),Y=m.cy+(y-(Ui.TESTA+u.H)/2<<22-m.zoom);u.apri(new Salva(new double[]{Mate.lat(Y),Mate.lon(X)}));return true;}
    void tocco(int x,int y){
        int p=u.qualePiede(x,y,pulsanti().length);if(p>=0){premi(p);return;}
        if(x>u.W-72&&y>=246&&y<380){u.mappa.ingrandisci(y<313?1:-1);return;}
        if(u.mappa.avviso.length()>0&&y<Ui.TESTA+80){u.mappa.riprova();return;}
        for(int i=0;i<u.mem.voci.size();i++){Voce v=(Voce)u.mem.voci.elementAt(i);if(v.tipo==Voce.LUOGO&&Math.abs(u.mappa.sx(Mate.mx(v.lon))-x)<24&&Math.abs(u.mappa.sy(Mate.my(v.lat))-12-y)<26){u.apri(new Dettaglio(v));return;}}
        u.avvisa("Tieni premuto su un punto della mappa per salvarlo.");
    }
}
final class Paesi extends Elenco {
    private final Carta carta;private final String testo;private boolean fatto;
    Paesi(Carta c,String s){carta=c;testo=s;nome=s;vuoto="Cerco...";}
    void riempi(){
        if(fatto)return;fatto=true;
        new Thread(){public void run(){
            try{Vector v=u.mappa.luoghi(testo);for(int i=0;i<v.size()&&i<60;i++){Luogo l=(Luogo)v.elementAt(i);metti(I.GPS,l.nome,l.provincia,l);}vuoto="Non ho trovato località con questo nome.";}
            catch(Throwable e){vuoto=T.u("Non posso cercare: ",e.getMessage()==null?e.toString():e.getMessage(),".");}u.repaint();
        }}.start();
    }
    void scegli(Riga r){Ui k=u;k.indietro();carta.mostra((Luogo)r.dato);k.repaint();}
}
/** Tutto cio' che si puo' comandare del GPS da un'app Java. */
final class Comandi extends Elenco {
    Comandi(){nome="Comandi GPS";}
    private boolean si(String k){return u.mem.leggi(k).equals("1");}
    private void voce(int i,String a,String b,String k,String destra){metti(i,a,b,k);((Riga)righe.lastElement()).destra=destra;}
    void riempi(){
        Gps g=u.gps;righe.removeAllElements();voce(I.GPS,g.acceso?"Spegni il GPS":"Accendi il GPS",g.cerca()?T.u("Cerco da ",g.durata()," minuti"):g.valida()?"Posizione trovata":g.acceso?"In attesa del segnale":"Adesso è spento","0",g.acceso?"Acceso":"Spento");
        metti(I.TEMPO,"Ricomincia la ricerca","Se è bloccato da troppo tempo","1");metti(I.MAPPA,"Viaggio","Distanza, tempo e velocità","2");
        voce(I.LUCE,"Resta acceso","Non spegnerlo mai. Consuma molto","gpssempre",si("gpssempre")?"Sì":"No");voce(I.CERCA,"Cerca all'apertura","Parte appena apri Nightfalls","gpsavvio",si("gpsavvio")?"Sì":"No");
        voce(I.RADIO,"Aiuto dalla rete","Più rapido, ma serve internet","gpsrete",si("gpsrete")?"Sì":"No");voce(I.CONV,"Gradi, minuti, secondi",T.u("Esempio: ",Gps.gradi(37.5,"N","S")),"gradi",si("gradi")?"Sì":"No");
    }
    private long ultimo;boolean vivo(){long t=System.currentTimeMillis();if(!u.gps.acceso||t-ultimo<900)return false;ultimo=t;Riga r=(Riga)righe.elementAt(0);Gps g=u.gps;r.sotto=g.cerca()?T.u("Cerco da ",g.durata()," minuti"):g.valida()?"Posizione trovata":"In attesa del segnale";return true;}
    void scegli(Riga r){
        String k=(String)r.dato;
        if(k.equals("0")){if(u.gps.acceso){if(si("gpssempre"))u.mem.scrivi("gpssempre","0");if(u.gps.viaggio.attivo)u.gps.viaggio.ferma();u.gps.spegni();}else u.gps.riprova();}
        else if(k.equals("1")){u.gps.riprova();u.avvisa("Ricomincio da capo.");}else if(k.equals("2")){u.apri(new Contaviaggio());return;}
        else{u.mem.scrivi(k,si(k)?"0":"1");if(k.equals("gradi"))Gps.sessagesimali=si(k);else if(k.equals("gpsrete")&&u.gps.acceso||k.equals("gpssempre")&&si(k))u.gps.riprova();}
        riempi();
    }
}
/** Distanza, tempo e velocita' di un percorso. */
final class Viaggio {
    boolean attivo;double metri,max;private long somma,da,ultima,scritto;private double la=Double.NaN,lo;private float pr;
    synchronized void avvia(){attivo=true;da=System.currentTimeMillis();la=Double.NaN;}
    synchronized void ferma(){if(attivo)somma+=Math.max(0,System.currentTimeMillis()-da);attivo=false;scritto=0;}
    synchronized void azzera(){metri=max=0;somma=0;da=System.currentTimeMillis();la=Double.NaN;scritto=0;}
    long durata(){return somma+(attivo?Math.max(0,System.currentTimeMillis()-da):0);}
    /** Metri al secondo. */
    double media(){long d=durata();return d<1000?0:metri*1000/d;}
    /** Un punto conta solo se lo spostamento supera l'errore del GPS, altrimenti da fermi la distanza crescerebbe. */
    synchronized void passo(double a,double o,float p,float vel,long t){
        if(!attivo||p==p&&p>60)return;if(vel==vel&&vel<140&&vel>max)max=vel;
        if(la!=la){la=a;lo=o;ultima=t;return;}
        double d=Mate.distanza(la,lo,a,o);if(d<Math.max(8,p==p?p*.6:8))return;
        // Un salto impossibile e' un errore di posizione: si riparte da li' senza contarlo.
        long dt=Math.max(1000,t-ultima);if(d*1000/dt<140)metri+=d;la=a;lo=o;ultima=t;
    }
    void conserva(Memoria m,boolean subito){
        if(m==null)return;long t=System.currentTimeMillis();if(!subito&&(scritto>0&&(!attivo||t-scritto<60000)))return;scritto=t;
        if(durata()==0&&metri==0&&m.leggi("viaggio").length()==0)return;m.scrivi("viaggio",T.u(T.u(T.n((long)metri),"|",T.n(durata()),"|"),T.n((long)(max*1000)),"|",attivo?"1":"0"));
    }
    void riprendi(Memoria m){try{String[] a=T.dividi(m.leggi("viaggio"),'|');if(a.length<4)return;metri=Long.parseLong(a[0]);somma=Long.parseLong(a[1]);max=Long.parseLong(a[2])/1000.;}catch(NumberFormatException e){}}
}
final class Contaviaggio extends Vista {
    boolean vivo(){u.gps.serve();return true;}
    private void dato(Graphics c,String n,String v,int x,int y){u.t.scrivi(c,n,T.GRIGIO,x,y);u.g.scrivi(c,v,T.BIANCO,x,y+26);}
    static String kmh(double v){return T.u(T.dec(v*3.6,1)," km/h");}
    static String tempo(long ms){long s=ms/1000;return T.u(T.u(T.n(s/3600),":",T.due((int)(s/60%60))),":",T.due((int)(s%60)));}
    void disegna(Graphics c){
        Gps g=u.gps;Viaggio v=g.viaggio;int W=u.W,m=W/2+8;u.testata(c,"Viaggio");
        u.t.scrivi(c,v.attivo?g.valida()?"In corso":"In corso, aspetto il GPS":"Fermo",v.attivo?T.LIME:T.GRIGIO,16,76);u.num.scrivi(c,v.metri<1000?T.u(T.n((long)v.metri)," m"):T.u(T.dec(v.metri/1000,2)," km"),T.LIME,16,104);
        c.setColor(Ui.BORDO);c.fillRect(16,190,W-32,1);
        dato(c,"Tempo",tempo(v.durata()),16,206);dato(c,"Adesso",g.valida()&&g.vel==g.vel?kmh(g.vel):"--",m,206);dato(c,"Media",kmh(v.media()),16,286);dato(c,"Massima",kmh(v.max),m,286);
        dato(c,"Quota",g.nota()&&g.quota==g.quota?T.u(T.n((long)g.quota)," m"):"--",16,366);dato(c,"Direzione",g.valida()&&g.rotta==g.rotta?Mate.vento(g.rotta):"--",m,366);
        Vector r=u.t.righe("Finché il viaggio è in corso il GPS resta acceso, anche se apri altre schermate. La batteria dura meno.",W-32);for(int i=0;i<r.size();i++)u.t.scrivi(c,(String)r.elementAt(i),T.GRIGIO,16,452+i*27);
        u.piede(c,new String[]{"Azzera",v.attivo?"Ferma":"Avvia"},1);
    }
    void tocco(int x,int y){
        int p=u.qualePiede(x,y,2);final Viaggio v=u.gps.viaggio;
        if(p==0)u.apri(new Conferma("Azzera","Cancello distanza, tempo e velocità di questo viaggio?","Azzera"){void fai(){v.azzera();}});
        else if(p==1){if(v.attivo)v.ferma();else{v.avvia();if(u.gps.spento()||u.gps.errore!=null)u.gps.riprova();}}
    }
}
