import java.util.*;
import javax.microedition.lcdui.*;

final class Strumenti extends Elenco {
    Strumenti(){nome="Strumenti";}
    void riempi(){
        righe.removeAllElements();metti(I.PIU,"Le mie app","Crea gestionali e giochi, senza computer","a");metti(I.LISTA,"Piano di sopravvivenza","Quanto bastano acqua, cibo e batteria","p");metti(I.SCATOLA,"Scorte","Quanto durano e cosa scade","8");metti(I.DIARIO,"Diario","Testo, foto e posizione","9");
        metti(I.MAPPA,"Viaggio","Distanza, tempo e velocità","v");metti(I.CALC,"Calcolatrice","Percentuali, radici, potenze","0");metti(I.CONV,"Convertitore","Misure, peso, temperatura, dati","1");metti(I.TORCIA,"Luce","Schermo bianco o rosso","2");
        metti(I.SOLE,"Sole e Luna","Alba, tramonto e fasi","4");metti(I.TEMPO,"Cronometro e timer","Con metronomo per la RCP","5");metti(I.TEMPO,"Sveglie","Anche ogni giorno, anche ad app chiusa","s");metti(I.LISTA,"Liste","Zaino, controlli in casa","6");if(Batteria.adesso()>=0){int o=Batteria.ore();metti(I.BATTERIA,"Batteria",o<0?"Sto misurando la durata":T.u("A questo ritmo ancora circa ",o==1?"1 ora":T.u(T.n(o)," ore")),"b");((Riga)righe.lastElement()).destra=T.u(T.n(Batteria.adesso()),"%");}metti(I.TEL,"Opzioni","Testo grande, dati personali","7");
    }
    void scegli(Riga r){
        switch(((String)r.dato).charAt(0)){case '0':u.apri(new Calcolatrice());break;case '1':u.apri(new Convertitore());break;case '2':u.apri(new Luce());break;case 'a':u.apri(new LeMieApp());break;case 's':u.apri(new Sveglie());break;case 'p':u.apri(new Piano());break;case 'v':u.apri(new Contaviaggio());break;case '4':u.apri(new Sole());break;case '5':u.apri(new Tempo());break;case '6':u.apri(new ListeSalvate());break;case '8':u.apri(new Magazzino());break;case '9':u.apri(new Ricordi(3));break;case 'b':Scheda x=u.man.scheda("luce-lunga");if(x!=null)u.apri(new Lettura(x,0));break;default:u.apri(new Opzioni());}
    }
}
final class Calcolatrice extends Tasti {
    private static String e="",prima="";private boolean fine;
    Calcolatrice(){tasti=new String[][]{{"sen","cos","tan","√","^"},{"(",")","%","C","canc"},{"7","8","9","÷"},{"4","5","6","×"},{"1","2","3","-"},{"0",",","=","+"}};}
    int cima(){return 240;}
    void disegna(Graphics c){
        u.testata(c,"Calcolatrice");u.t.scrivi(c,destra(prima,u.t),T.GRIGIO,u.W-16-u.t.largo(destra(prima,u.t)),72);
        String s=e.length()==0?"0":e;T f=u.num.largo(s)<=u.W-32?u.num:u.g;String q=f==u.g?destra(s,f):s;f.scrivi(c,q,T.BIANCO,u.W-16-f.largo(q),f==u.num?104:122);
        if(!fine&&e.length()>0){double v=Calc.conto(e);if(v==v&&!Double.isInfinite(v)){String r=T.u("= ",Calc.mostra(v));u.g.scrivi(c,r,T.LIME,u.W-16-u.g.largo(r),188);}}
        griglia(c);
    }
    private String destra(String s,T f){while(f.largo(s)>u.W-32)s=s.substring(1);return s;}
    void batti(String s){
        if(s.equals("C")){e=prima="";fine=false;}
        else if(s.equals("canc")){int k=e.length();if(k>0){k--;if(e.charAt(k)==' ')k--;while(k>0&&e.charAt(k)>='a'&&e.charAt(k)<='z'&&e.charAt(k-1)>='a')k--;e=e.substring(0,k);}fine=false;}
        else if(s.equals("=")){if(e.length()==0)return;double v=Calc.conto(e);if(v!=v||Double.isInfinite(v)){u.avvisa(Double.isInfinite(v)?"Non si può dividere per zero.":"Il conto non è completo.");return;}prima=T.u(e," =");String m=Calc.mostra(v);e=m;fine=true;}
        else{if(fine&&(s.charAt(0)>='0'&&s.charAt(0)<='9'||s.length()==3||s.equals("√")||s.equals("(")||s.equals(",")))e="";fine=false;if(s.equals("sen")||s.equals("cos")||s.equals("tan"))s=T.u(s,"(");if(e.length()<80)e=T.u(e,s);}
    }
}
final class Convertitore extends Tasti {
    private int tipo,da=3,a=7;private String e="1";private boolean nuovo=true;
    Convertitore(){tasti=new String[][]{{"7","8","9"},{"4","5","6"},{"1","2","3"},{"0",",","canc"},{"±","C","inverti"}};}
    int cima(){return 336;}
    private void casella(Graphics c,String s,int x,int y,int w){u.riquadro(c,Ui.LIME,x,y,w,50);u.m.scrivi(c,u.m.taglia(s,w-46),T.BIANCO,x+12,y+(50-u.m.alto)/2);c.setColor(Ui.LIME);c.fillTriangle(x+w-28,y+21,x+w-12,y+21,x+w-20,y+31);}
    void disegna(Graphics c){
        u.testata(c,"Convertitore");int w=u.W-24;casella(c,Calc.TIPI[tipo],12,72,w);double v=Calc.numero(e.startsWith("-")?e.substring(1):e);if(e.startsWith("-"))v=-v;
        riga(c,e,T.BIANCO,132);casella(c,Calc.UN[tipo][da][0],210,136,u.W-222);riga(c,v==v?Calc.mostra(Calc.converti(tipo,da,a,v)):"",T.LIME,200);casella(c,Calc.UN[tipo][a][0],210,204,u.W-222);
        u.t.scrivi(c,u.t.taglia(T.u("1 ",Calc.UN[tipo][da][0]," = ",T.u(Calc.mostra(Calc.converti(tipo,da,a,1))," ",Calc.UN[tipo][a][0])),w),T.GRIGIO,16,272);griglia(c);
    }
    private void riga(Graphics c,String s,int col,int y){T f=u.num.largo(s)<190?u.num:u.g.largo(s)<190?u.g:u.t;f.scrivi(c,f.taglia(s,194),col,14,y+(58-f.alto)/2);}
    void sopra(int x,int y){if(y<66)return;if(y<126)scegli(0);else if(x>200&&y<192)scegli(1);else if(x>200&&y<262)scegli(2);}
    private void scegli(final int k){
        u.apri(new Elenco(){
            {nome=k==0?"Che cosa converti?":k==1?"Da":"A";}
            void riempi(){righe.removeAllElements();int n=k==0?Calc.TIPI.length:Calc.UN[tipo].length;for(int i=0;i<n;i++)metti(-1,k==0?Calc.TIPI[i]:Calc.UN[tipo][i][0],k==0?"":T.dividi(Calc.UN[tipo][i][2],' ')[0],new Integer(i));}
            void scegli(Riga r){int i=((Integer)r.dato).intValue();if(k==0){tipo=i;da=0;a=1;if(i==0){da=3;a=7;}if(i==1){da=3;a=7;}}else if(k==1)da=i;else a=i;u.indietro();}
        });
    }
    void batti(String s){
        if(s.equals("inverti")){int t=da;da=a;a=t;}else if(s.equals("C")){e="0";nuovo=true;}else if(s.equals("canc")){e=e.length()>1?e.substring(0,e.length()-1):"0";if(e.equals("-"))e="0";nuovo=false;}
        else if(s.equals("±"))e=e.startsWith("-")?e.substring(1):T.u("-",e);
        else if(s.equals(",")){if(nuovo)e="0";if(e.indexOf(',')<0)e=T.u(e,",");nuovo=false;}else{if(nuovo||e.equals("0"))e="";if(e.length()<12)e=T.u(e,s);nuovo=false;}
    }
}
final class Luce extends Vista {
    private boolean rosso;private long acceso;
    boolean testata(){return false;}
    boolean vivo(){if(System.currentTimeMillis()-acceso>4000){acceso=System.currentTimeMillis();u.luce(true);}return false;}
    void chiusa(){u.luce(false);}
    void disegna(Graphics c){c.setColor(rosso?0xFF0000:0xFFFFFF);c.fillRect(0,0,u.W,u.H);u.g.scrivi(c,"Chiudi",T.NERO,20,16);u.t.centro(c,rosso?"Tocca per la luce bianca":"Tocca per la luce rossa",T.NERO,8,u.H-40,u.W-16);}
    void tocco(int x,int y){if(y<80)u.indietro();else rosso=!rosso;}
}
final class Sos extends Vista {
    boolean vivo(){u.gps.serve();return true;}
    void disegna(Graphics c){
        Gps g=u.gps;int W=u.W;u.testata(c,"SOS");u.smusso(c,Ui.ROSSO,12,72,W-24,72);u.g.centro(c,"Guidami passo per passo",T.NERO,12,72+(72-u.g.alto)/2,W-24);
        int w=(W-32)/2;u.riquadro(c,Ui.LIME,12,154,w,96);u.icona(c,I.LUCE,0,false,12+w/2-15,164);u.m.centro(c,"Lampeggio",T.BIANCO,14,204,w-4);u.riquadro(c,Ui.LIME,20+w,154,w,96);u.icona(c,I.RADIO,0,false,20+w+w/2-15,164);u.m.centro(c,"Fischio e luce",T.BIANCO,22+w,204,w-4);
        u.t.scrivi(c,"Dove sei",T.GRIGIO,16,264);
        if(g.nota()){u.g.scrivi(c,Gps.gradi(g.lat,"nord","sud"),T.LIME,16,290);u.g.scrivi(c,Gps.gradi(g.lon,"est","ovest"),T.LIME,16,324);u.t.scrivi(c,T.u(g.valida()?"Posizione di adesso":T.u("Posizione di ",T.quando(g.tempo).toLowerCase()),g.prec==g.prec?T.u(", precisione ",T.metri(g.prec)):""),T.GRIGIO,16,362);}
        else u.m.scrivi(c,g.errore!=null?"GPS non disponibile":"Cerco la posizione...",T.BIANCO,16,296);
        c.setColor(Ui.BORDO);c.fillRect(16,396,W-32,1);int y=404;boolean ce=false;
        for(int i=0;i<Personale.CAMPI.length&&y<530;i++){String s=u.mem.leggi(Personale.CHIAVI[i]);if(s.length()>0){ce=true;int x=u.t.scrivi(c,T.u(Personale.CAMPI[i],": "),T.GRIGIO,16,y);u.t.scrivi(c,u.t.taglia(s,W-16-x),T.BIANCO,x,y);y+=28;}}
        if(!ce){Vector r=u.t.righe("Compila la scheda personale: nome, gruppo sanguigno, allergie e chi avvisare. Chi ti soccorre la trova qui.",W-32);for(int i=0;i<r.size();i++)u.t.scrivi(c,(String)r.elementAt(i),T.GRIGIO,16,y+i*27);}
        u.piede(c,new String[]{"Scheda personale"},-1);
    }
    void tocco(int x,int y){if(y>=u.H-Ui.PIEDE)u.apri(new Personale());else if(y>=68&&y<150)u.apri(new Guidami());else if(y>=150&&y<256)u.apri(new Segnale(x>u.W/2));}
}
/** SOS in codice Morse: tre corti, tre lunghi, tre corti. */
final class Segnale extends Vista implements Runnable {
    private final boolean suono;private volatile boolean attivo,acceso;private final String testo;private String lettera="SOS";Segnale(boolean s){this(s,null);}Segnale(boolean s,String t){suono=s;testo=t;}
    boolean testata(){return false;}
    void aperta(){attivo=true;new Thread(this).start();}void nascosta(){attivo=false;}void chiusa(){attivo=false;u.luce(false);}
    public void run(){
        if(testo!=null){morse();return;}int[] d={1,1,1,3,3,3,1,1,1};
        while(attivo){u.luce(true);for(int i=0;i<9&&attivo;i++){int ms=d[i]*220;acceso=true;u.repaint();if(suono)u.nota(96,ms);dormi(ms);acceso=false;u.repaint();dormi(i%3==2?660:220);}dormi(900);}
    }
    /** Punto 200 ms, linea tre punti, fra le lettere tre, fra le parole sette. */
    private void morse(){
        String s=T.piega(testo);
        while(attivo){u.luce(true);
            for(int i=0;i<s.length()&&attivo;i++){
                char k=s.charAt(i);if(k==' '){lettera="";u.repaint();dormi(800);continue;}String m=Morse.di(k);if(m.length()==0)continue;lettera=T.u(String.valueOf(k).toUpperCase(),"  ",m);
                for(int j=0;j<m.length()&&attivo;j++){int ms=m.charAt(j)=='.'?200:600;acceso=true;u.repaint();if(suono)u.nota(84,ms);dormi(ms);acceso=false;u.repaint();dormi(200);}dormi(400);
            }
            lettera="";u.repaint();dormi(2500);}
    }
    private static void dormi(int ms){try{Thread.sleep(ms);}catch(InterruptedException e){}}
    void disegna(Graphics c){c.setColor(acceso?0xFFFFFF:0);c.fillRect(0,0,u.W,u.H);u.g.centro(c,lettera,acceso?T.NERO:T.LIME,0,u.H/2-20,u.W);u.t.centro(c,"Tocca per fermare",acceso?T.NERO:T.GRIGIO,0,u.H-60,u.W);}
    void tocco(int x,int y){u.indietro();}
}
final class Personale extends Elenco {
    static final String[] CAMPI={"Nome","Nato il","Sangue","Allergie","Farmaci e malattie","Avvisare"},CHIAVI={"p.nome","p.nato","p.sangue","p.allergie","p.farmaci","p.avvisare"};
    Personale(){nome="Scheda personale";}
    void riempi(){righe.removeAllElements();for(int i=0;i<CAMPI.length;i++){String s=u.mem.leggi(CHIAVI[i]);metti(-1,CAMPI[i],s.length()>0?s:"Tocca per scrivere",new Integer(i));}}
    void scegli(Riga r){final int i=((Integer)r.dato).intValue();final String s=u.mem.leggi(CHIAVI[i]);u.apri(new Tastiera(CAMPI[i],s,"OK",false){void fatto(String t){u.mem.scrivi(CHIAVI[i],t);u.vista().aperta();}});}
}
final class Opzioni extends Elenco {
    Opzioni(){nome="Opzioni";}
    void riempi(){righe.removeAllElements();metti(I.NOTA,"Testo grande","Per manuali, note e risposte","0");((Riga)righe.elementAt(0)).destra=u.grande()?"Sì":"No";metti(I.CROCE,"Scheda personale","Dati utili a chi ti soccorre","1");metti(I.TEL,"Cosa funziona qui","microSD, GPS, radio e il resto","3");metti(I.FILE,"Copia di sicurezza","Salva tutto sulla microSD","4");metti(I.MEMORIA,"Riprendi dalla copia","Rimette ciò che manca","5");metti(I.MANUALI,"Informazioni","Versione, fonti e licenze","2");}
    void scegli(Riga r){char k=((String)r.dato).charAt(0);if(k=='0'){u.mem.scrivi("grande",u.grande()?"0":"1");riempi();}else if(k=='1')u.apri(new Personale());else if(k=='3')u.apri(new Stato());else if(k=='4')copia(true);else if(k=='5')u.apri(new Conferma("Riprendi","Rimetto note, luoghi, scorte e diario presenti nella copia e non qui. Quello che c'è adesso resta.","Riprendi"){void fai(){copia(false);}});else u.apri(new Info());}
    private void copia(final boolean salva){
        u.avvisa(salva?"Copio...":"Leggo la copia...");new Thread(){public void run(){
            try{if(salva){u.disco.scrivi("nightfalls-copia.dat",u.mem.copia());u.avvisa("Copia salvata sulla microSD.");}else if(u.disco.radice==null)u.avvisa("Non trovo la microSD.");else{int n=u.mem.riprendi(Disco.leggi(T.u(u.disco.radice,"nightfalls-copia.dat"),4000000));u.avvisa(n==0?"Non mancava niente.":n==1?"Ripresa 1 voce.":T.u("Riprese ",T.n(n)," voci."));}}
            catch(Throwable e){u.avvisa(T.u(salva?"Copia non riuscita: ":"Non riesco a riprendere: ",Foto.errore(e),"."));}
        }}.start();
    }
}
final class Info extends Pagina {
    Info(){nome="Informazioni";}
    void aperta(){
        if(blocchi.size()>0)return;Runtime r=Runtime.getRuntime();metti(new Blocco(Blocco.TITOLO,T.u("Nightfalls ",u.app.getAppProperty("MIDlet-Version"))));testo("Funziona senza rete. Domande, note e posizioni restano nel telefono.");
        metti(new Blocco(Blocco.CAPO,"Mappe"));testo("Mappe, strade e posti utili: dati © OpenStreetMap e collaboratori, con licenza ODbL, e altre fonti raccolte da Overture Maps. Le mappe possono contenere errori: in montagna porta anche una carta.");
        metti(new Blocco(Blocco.CAPO,"Manuali"));testo("Ogni scheda indica la sua fonte. Non sostituiscono un medico né i soccorsi.");
        metti(new Blocco(Blocco.CAPO,"Enciclopedia"));testo("Testi di Wikipedia in italiano, con licenza CC BY-SA 4.0.");
        metti(new Blocco(Blocco.CAPO,"Carattere"));testo("Barlow Condensed, licenza SIL Open Font.");
        metti(new Blocco(Blocco.CAPO,"Telefono"));testo(T.u(T.u("Memoria dell'app: ",T.n(r.totalMemory()/1024)," KB, liberi ",T.n(r.freeMemory()/1024))," KB\nmicroSD: ",u.disco.scheda==null?"non trovata":u.disco.scheda));
    }
}
final class Sole extends Vista {
    /** GPS, altrimenti l'ultimo luogo salvato, altrimenti il centro della mappa. */
    static double[] punto(Ui u){if(u.gps.nota())return new double[]{u.gps.lat,u.gps.lon};Voce v=u.mem.ultimoLuogo();if(v!=null)return new double[]{v.lat,v.lon};return new double[]{Mate.lat(u.mappa.cy),Mate.lon(u.mappa.cx)};}
    static String nome(Ui u){Voce v=u.mem.ultimoLuogo();return u.gps.nota()?"la tua posizione":v!=null?v.titolo:"il centro della mappa";}
    private long ultimo;
    boolean vivo(){if(System.currentTimeMillis()-ultimo<5000)return false;ultimo=System.currentTimeMillis();return true;}
    private static String o(long t){return t<0?"--":T.ora(t);}
    void disegna(Graphics c){
        long t=System.currentTimeMillis();double[] p=punto(u),d=Cielo.dove(t,p[0],p[1]);long[] g=Cielo.giorno(t,p[0],p[1],-.833),k=Cielo.giorno(t,p[0],p[1],-6);int W=u.W;u.testata(c,"Sole e Luna");
        u.t.scrivi(c,"Alba",T.GRIGIO,16,70);u.t.scrivi(c,"Tramonto",T.GRIGIO,W/2+8,70);u.num.scrivi(c,o(g[0]),T.LIME,16,92);u.num.scrivi(c,o(g[2]),T.LIME,W/2+8,92);
        long min=g[0]<0?0:(g[2]-g[0])/60000;u.t.scrivi(c,T.u("Si vede bene dalle ",o(k[0])," alle ",o(k[2])),T.BIANCO,16,160);u.t.scrivi(c,T.u(T.u("Il giorno dura ",T.n(min/60)," h ",T.n(min%60))," min"),T.GRIGIO,16,188);
        c.setColor(Ui.BORDO);c.fillRect(16,224,W-32,1);int cx=94,cy=318,r=74;c.setColor(Ui.BORDO);for(int i=0;i<2;i++)c.drawArc(cx-r+i,cy-r+i,2*r-2*i,2*r-2*i,0,360);String[] n={"N","E","S","O"};for(int i=0;i<4;i++){double a=i*Math.PI/2;u.t.centro(c,n[i],T.BIANCO,cx+(int)(Math.sin(a)*(r-14))-10,cy-(int)(Math.cos(a)*(r-14))-u.t.alto/2,20);}
        double a=Math.toRadians(d[1]);int x=cx+(int)(Math.sin(a)*(r-34)),y=cy-(int)(Math.cos(a)*(r-34));boolean su=d[0]>-.8;c.setColor(su?Ui.LIME:Ui.BORDO);c.drawLine(cx,cy,x,y);c.fillArc(x-10,y-10,20,20,0,360);
        u.m.scrivi(c,su?"Il sole ora è a":"Sole tramontato",T.BIANCO,184,266);u.g.scrivi(c,Mate.vento(d[1]),T.LIME,184,298);u.t.scrivi(c,su?T.u("alto ",T.n((long)d[0])," gradi"):"sotto l'orizzonte",T.GRIGIO,184,336);
        c.setColor(Ui.BORDO);c.fillRect(16,408,W-32,1);double f=Cielo.luna(t);luna(c,58,474,38,f);u.g.scrivi(c,Cielo.fase(f),T.BIANCO,112,424);u.t.scrivi(c,T.u("Illuminata al ",T.n(Cielo.illuminata(f)),"%"),T.GRIGIO,112,460);u.t.scrivi(c,T.u("Piena il ",T.data(Cielo.prossima(t,180),false)),T.BIANCO,112,488);u.t.scrivi(c,T.u("Nuova il ",T.data(Cielo.prossima(t,0),false)),T.BIANCO,112,514);
        u.t.scrivi(c,u.t.taglia(T.u("Calcolato per ",nome(u)),W-32),T.GRIGIO,16,560);u.t.scrivi(c,"Errore di pochi minuti, monti esclusi",T.GRIGIO,16,588);
    }
    private static void luna(Graphics c,int x,int y,int r,double f){
        double q=Math.cos(Math.toRadians(f));for(int j=-r;j<=r;j++){int l=(int)Math.sqrt(r*r-j*j),m=(int)(l*q);c.setColor(0x2A3216);c.fillRect(x-l,y+j,2*l+1,1);c.setColor(Ui.BIANCO);if(f<180)c.fillRect(x+m,y+j,Math.max(0,l-m+1),1);else c.fillRect(x-l,y+j,Math.max(0,l-m+1),1);}
    }
}
/** Lo stato sta fuori dalla vista: il timer suona anche se si passa a un'altra schermata. */
final class Tempo extends Vista implements Runnable {
    static long partenza,fermo,sveglia;static int minuti=10,bpm=110;private static int scheda;private volatile boolean batte;private boolean colpo;
    boolean vivo(){if(batte)u.luce(true);return partenza>0||sveglia>0;}
    void chiusa(){batte=false;}
    public void run(){long p=System.currentTimeMillis();while(batte){colpo=!colpo;u.nota(80,60);u.repaint();p+=60000/bpm;long a=p-System.currentTimeMillis();if(a>0)try{Thread.sleep(a);}catch(InterruptedException e){}else p=System.currentTimeMillis();}}
    private static String hms(long s){return s>=3600?T.u(T.n(s/3600),":",T.due((int)(s/60%60)),T.u(":",T.due((int)(s%60)))):T.u(T.due((int)(s/60)),":",T.due((int)(s%60)));}
    void disegna(Graphics c){
        int W=u.W,w=W/3;u.testata(c,"Cronometro e timer");String[] n={"Cronometro","Timer","Metronomo"};for(int i=0;i<3;i++){u.t.centro(c,n[i],i==scheda?T.LIME:T.GRIGIO,i*w,70,w);c.setColor(i==scheda?Ui.LIME:Ui.BORDO);c.fillRect(i*w,106,w,4);}
        long t=System.currentTimeMillis();
        if(scheda==0){u.num.centro(c,hms((partenza>0?t-partenza+fermo:fermo)/1000),T.LIME,0,250,W);u.piede(c,new String[]{"Azzera",partenza>0?"Ferma":"Avvia"},1);}
        else if(scheda==1){u.num.centro(c,sveglia>0?hms((sveglia-t+999)/1000):hms(minuti*60),T.LIME,0,220,W);if(sveglia==0)regola(c,new String[]{"-5","-1","+1","+5"});u.t.centro(c,"Alla fine suona e vibra",T.GRIGIO,8,430,W-16);u.piede(c,new String[]{sveglia>0?"Annulla":"Avvia"},sveglia>0?-1:0);}
        else{c.setColor(batte&&colpo?Ui.LIME:Ui.BORDO);c.fillArc(W/2-50,126,100,100,0,360);u.num.centro(c,T.n(bpm),T.LIME,0,236,W);regola(c,new String[]{"-10","-1","+1","+10"});u.t.centro(c,"Massaggio cardiaco: da 100 a 120",T.GRIGIO,8,430,W-16);u.piede(c,new String[]{batte?"Ferma":"Avvia"},0);}
    }
    private void regola(Graphics c,String[] s){int w=(u.W-16)/4;for(int i=0;i<4;i++){u.smusso(c,Ui.BORDO,10+i*w,330,w-4,64);u.g.centro(c,s[i],T.BIANCO,10+i*w,330+(64-u.g.alto)/2,w-4);}}
    void tocco(int x,int y){
        long t=System.currentTimeMillis();if(y<112){int s=Math.min(2,x*3/u.W);if(s!=scheda){batte=false;scheda=s;}return;}boolean giu=y>=u.H-Ui.PIEDE;
        if(y>=326&&y<398&&(scheda==2||scheda==1&&sveglia==0)){int i=Math.min(3,(x-8)*4/(u.W-16));if(scheda==1)minuti=Math.max(1,Math.min(600,minuti+new int[]{-5,-1,1,5}[i]));else bpm=Math.max(30,Math.min(240,bpm+new int[]{-10,-1,1,10}[i]));return;}
        if(!giu)return;
        if(scheda==0){if(u.qualePiede(x,y,2)==0){fermo=0;if(partenza>0)partenza=t;}else if(partenza>0){fermo+=t-partenza;partenza=0;}else partenza=t;}
        else if(scheda==1){if(sveglia>0){sveglia=0;Sveglie.togli(u,Sveglie.TIMER);}else{sveglia=t+minuti*60000L;Sveglie.metti(u,sveglia,0,Sveglie.TIMER);}}else{batte=!batte;if(batte)new Thread(this).start();}
    }
}
