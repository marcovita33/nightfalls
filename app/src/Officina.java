import java.util.*;
import javax.microedition.lcdui.*;

/** Le app create qui. */
final class LeMieApp extends Elenco {
    LeMieApp(){nome="Le mie app";piede=new String[]{"+ Crea app"};vuoto="Qui crei le tue app, senza rete e senza computer: gestionali per tenere il conto di quello che vuoi, e giochi.\n\nTocca «+ Crea app».";}
    void riempi(){
        righe.removeAllElements();for(int i=0;i<u.mem.voci.size();i++){Voce v=(Voce)u.mem.voci.elementAt(i);if(v.tipo!=Voce.APP)continue;Riga r=new Riga(-1,v.titolo,v.sotto.equals("gioco")?"Gioco":"Gestionale",v);r.img=Modelli.icona(u,v);righe.addElement(r);}
    }
    void scegli(Riga r){Vista v=apri(u,(Voce)r.dato);if(v==null)u.avvisa("Non riesco a leggere questa app.");else u.apri(v);}
    void premi(int i){u.apri(new NuovaApp());}
    static Vista apri(Ui u,Voce v){App a=App.da(u,v);return a==null?null:a instanceof Gioco?(Vista)new Titolo((Gioco)a):new Registro((Raccolta)a);}
}
/** Modelli e figure pronti, letti dal JAR solo quando servono. */
final class Modelli {
    /** Righe {tipo, nome, spiegazione, parole, figura, testo dell'app}. */
    static Vector tutti(){
        Vector v=new Vector();String s=file("/modelli.txt");int p=0;
        while(p<s.length()){int a=s.indexOf('\n',p);if(a<0)break;String[] t=T.dividi(s.substring(p,a),'\t');int b=s.indexOf("\nmodello\t",a);if(b<0)b=s.length();else b++;v.addElement(new String[]{t[1],t[2],t[3],t[4],t[5],s.substring(a+1,b)});p=b;}
        return v;
    }
    static String file(String n){
        java.io.InputStream i=null;try{i=new Modelli().getClass().getResourceAsStream(n);java.io.ByteArrayOutputStream o=new java.io.ByteArrayOutputStream();byte[] b=new byte[2048];int k;while((k=i.read(b))>0)o.write(b,0,k);return Disco.testo(o.toByteArray());}
        catch(Exception e){return "";}finally{try{if(i!=null)i.close();}catch(java.io.IOException e){}}
    }
    private static Vector figure;
    /** Coppie {nome, figura}. */
    static Vector figure(){if(figure==null){figure=new Vector();String[] r=T.dividi(file("/figure.txt"),'\n');for(int i=0;i<r.length;i++){int p=r[i].indexOf('\t');if(p>0)figure.addElement(new String[]{r[i].substring(0,p),Figure.buona(r[i].substring(p+1))});}}return figure;}
    static Vector pronti(){Vector v=new Vector();String[] r=T.dividi(file("/oggetti.txt"),'\n');for(int i=0;i<r.length;i++)if(r[i].length()>0)v.addElement(Cosa.leggi(T.dividi(r[i],'\t')));return v;}
    private static final Hashtable icone=new Hashtable();
    /** La figura sta nella terza riga del testo: si legge solo quella. */
    static Image icona(Ui u,Voce v){
        String k=T.u(T.n(v.id),":",T.n(v.data));Object[] o=(Object[])icone.get(new Integer(v.id));if(o!=null&&o[0].equals(k))return (Image)o[1];
        String t=u.mem.testo(v);int p=t.indexOf("\nfigura\t");Image i=Figure.img(p<0||p+8+144>t.length()?Figure.VUOTA:Figure.buona(t.substring(p+8,p+152)),Figure.PICCOLA,false);icone.put(new Integer(v.id),new Object[]{k,i});return i;
    }
    /** Il modello che assomiglia di piu' a quello che hanno scritto, oppure null. */
    static String[] simile(String s,String tipo){
        String[] w=T.dividi(T.piega(s).replace(',',' ').replace(':',' ').replace('.',' '),' ');String[] m=null;int max=0;Vector v=tutti();
        for(int i=0;i<v.size();i++){String[] x=(String[])v.elementAt(i);if(tipo!=null&&!x[0].equals(tipo))continue;String p=T.u(" ",x[3]," ");int n=0;for(int j=0;j<w.length;j++)if(w[j].length()>2&&p.indexOf(T.u(" ",w[j]," "))>=0)n++;if(n>max){max=n;m=x;}}
        return m;
    }
    /** Aggiunge un'app al telefono con un nome libero, e quelle a cui e' collegata se mancano. */
    static App crea(Ui u,String[] m){
        Vector l=App.tutte(m[5]);if(l.size()==0)return null;App a=(App)l.elementAt(0);
        if(a instanceof Raccolta){Raccolta r=(Raccolta)a;for(int c=0;c<r.campi.size();c++){Campo k=r.campo(c);if(k.tipo!=Campo.LEGATO||App.cerca(u,k.extra)!=null)continue;Vector v=tutti();for(int i=0;i<v.size();i++){String[] x=(String[])v.elementAt(i);if(x[1].equals(k.extra)){App b=crea(u,x);if(b!=null)k.extra=b.nome;}}}}
        a.nome=App.libero(u,a instanceof Gioco&&a.nome.startsWith("Gioco nuovo")?"Il mio gioco":a.nome);return a.salva(u)?a:null;
    }
    /** App arrivate da un file: quelle con lo stesso nome non si toccano, la nuova prende un numero. Quante ne ha aggiunte. */
    static int prendi(Ui u,String s){
        Vector v=App.tutte(s);int n=0;String[] prima=new String[v.size()];for(int i=0;i<prima.length;i++)prima[i]=((App)v.elementAt(i)).nome;
        for(int i=0;i<v.size();i++){App a=(App)v.elementAt(i);String nuovo=App.libero(u,a.nome);if(!nuovo.equals(prima[i]))for(int j=0;j<v.size();j++)if(v.elementAt(j) instanceof Raccolta){Raccolta r=(Raccolta)v.elementAt(j);for(int c=0;c<r.campi.size();c++)if(r.campo(c).tipo==Campo.LEGATO&&r.campo(c).extra.equals(prima[i]))r.campo(c).extra=nuovo;}a.nome=nuovo;a.v=null;if(a.salva(u))n++;}
        // I collegamenti cambiati dopo il primo salvataggio vanno riscritti.
        for(int i=0;i<v.size();i++)if(v.elementAt(i) instanceof Raccolta)((App)v.elementAt(i)).salva(u);return n;
    }
}
/** Da che cosa partire. */
final class NuovaApp extends Pagina {
    NuovaApp(){nome="Crea app";}
    void aperta(){
        if(blocchi.size()>0)return;metti(new Blocco(Blocco.LINK,I.NOTA,"Scrivila a parole","Clienti: nome, telefono, debito","w"));Vector v=Modelli.tutti();String prima="";
        for(int i=0;i<v.size();i++){String[] m=(String[])v.elementAt(i);if(!m[0].equals(prima)){prima=m[0];metti(new Blocco(Blocco.CAPO,prima.equals("gioco")?"Giochi":"Gestionali"));}Blocco b=new Blocco(Blocco.LINK,0,m[1],m[2],m);b.img=Figure.img(m[4],Figure.PICCOLA,false);metti(b);}
        metti(new Blocco(Blocco.CAPO,"Già fatte da qualcuno"));metti(new Blocco(Blocco.LINK,I.FILE,"Prendi da un file","Ricevuta o salvata sulla microSD","f"));metti(new Blocco(Blocco.GRIGIO,"Parti da un modello: puoi cambiare tutto, dai campi ai livelli. L'app nuova va in «Le mie app» e può avere anche la sua icona nel menu del Nokia."));
    }
    void tocca(Blocco b){
        if(b.dato instanceof String[]){fatta(Modelli.crea(u,(String[])b.dato));return;}
        if(b.dato.equals("f")){u.apri(new Sfoglia(u.disco.scheda));return;}
        u.apri(new Tastiera("Che cosa ti serve?","","Crea",true){void fatto(String s){parole(s);}});
    }
    private void fatta(App a){if(a==null)return;u.sostituisci(a instanceof Gioco?(Vista)new Titolo((Gioco)a):new Registro((Raccolta)a));u.avvisa(T.u("«",a.nome,a instanceof Gioco?"» è pronto. Con «Modifica» lo cambi come vuoi.":"» è pronta. Con «Altro» la cambi come vuoi."));}
    private void parole(final String s){
        String p=T.piega(s);boolean gioco=p.indexOf("gioco")>=0||p.indexOf("giocare")>=0,campi=s.indexOf(':')>0||p.indexOf(" con ")>0||s.indexOf(',')>0;String[] m=Modelli.simile(s,gioco?"gioco":campi?"gestionale":null);
        if(gioco||m!=null&&m[0].equals("gioco")&&!campi){if(m==null){u.avvisa("Scegli un gioco qui sotto: poi cambi disegni, livelli e regole.");return;}fatta(Modelli.crea(u,m));return;}
        if(!campi&&m!=null){fatta(Modelli.crea(u,m));return;}
        Raccolta a=Raccolta.parole(s);if(m!=null)a.dis=m[4];if(a.dis.equals(Figure.VUOTA))a.dis=figura("Foglietto");
        a.nome=App.libero(u,a.nome);if(a.salva(u))fatta(a);
    }
    static String figura(String n){Vector v=Modelli.figure();for(int i=0;i<v.size();i++)if(((String[])v.elementAt(i))[0].equals(n))return ((String[])v.elementAt(i))[1];return Figure.VUOTA;}
}
/** Voci comuni a gestionali e giochi. */
final class Comuni {
    static void righe(Elenco e,App a){
        e.metti(I.NOTA,"Nome",a.nome,"n");Riga r=new Riga(-1,"Icona","Scegli una figura o disegnala","i");r.img=Figure.img(a.dis,Figure.PICCOLA,false);e.righe.addElement(r);
        e.metti(I.TEL,"Mettila nel menu del Nokia","Un'app vera, con l'icona","j");e.metti(I.TRASMETTI,"Mandala a qualcuno","A chi ha Nightfalls","b");e.metti(I.FILE,"Salvala sulla microSD","Per tenerla o darla a un altro","s");e.metti(I.MEMORIA,"Fanne una copia",null,"d");Figure.togli(e,"Elimina","Con tutti i suoi dati");
    }
    static void scegli(final Ui u,final App a,char k){
        if(k=='n')u.apri(new Tastiera("Nome dell'app",a.nome,"OK",false){void fatto(String s){s=s.replace('\n',' ');if(s.length()>30)s=s.substring(0,30).trim();if(s.equals(a.nome))return;String prima=a.nome;a.nome=App.libero(u,s);if(a.salva(u)&&a instanceof Raccolta)Modulo.rinomina(u,prima,a.nome,null,null);u.vista().aperta();}});
        else if(k=='i')u.apri(new Figurine(a.dis,new Prende(){public void prende(String d){a.dis=d;a.salva(u);u.vista().aperta();}}));
        else if(k=='j')u.apri(new Installa(a));
        else if(k=='b')conDati(u,a,new Ricevi(){public void ricevi(int d,String e){u.apri(new Vicini(T.u(App.file(a.nome),".txt"),"text/plain",Disco.utf8(a.scrivi(d==1))));}});
        else if(k=='s')conDati(u,a,new Ricevi(){public void ricevi(final int d,String e){u.avvisa("Salvo...");new Thread(){public void run(){try{u.avvisa(T.u("Salvata in ",u.disco.scrivi(T.u("app/",App.file(a.nome),".txt"),Disco.utf8(a.scrivi(d==1)))," sulla microSD."));}catch(Throwable x){u.avvisa(T.u("Non salvata: ",App.errore(x),"."));}}}.start();}});
        else if(k=='d'){Vector v=App.tutte(a.scrivi(true));if(v.size()==0)return;App b=(App)v.elementAt(0);b.nome=App.libero(u,a.nome);if(b.salva(u))u.avvisa(T.u("La copia si chiama «",b.nome,"»."));}
        else if(k=='x')u.apri(new Conferma("Elimina",T.u("Elimino «",a.nome,"» con tutto quello che contiene? Non si può recuperare."),"Elimina"){void fai(){u.mem.elimina(a.v);while(!(u.vista() instanceof LeMieApp)&&!(u.vista() instanceof Inizio))u.chiudi(null);u.avvisa("Eliminata.");}});
    }
    /** Le voci di un gestionale sono dati personali: si chiede prima di metterle in un file. */
    static void conDati(Ui u,App a,final Ricevi r){
        if(!(a instanceof Raccolta)||((Raccolta)a).righe.size()==0){r.ricevi(1,"");return;}
        u.apri(new Scegli("Con i dati?",new String[]{"Solo l'app vuota","L'app con i dati"},new String[]{"Campi e regole, senza le voci",T.u(Registro.voci(((Raccolta)a).righe.size())," comprese")},-1){void fatto(int i){r.ricevi(i,"");}});
    }
}
interface Prende{void prende(String figura);}
/** Tutte le figure pronte, piu' il foglio bianco. */
final class Figurine extends Vista {
    private final String ora;private final Prende chi;private Vector f;private Image[] img;private int scorri;private static final int N=4;
    Figurine(String o,Prende p){ora=o;chi=p;}
    void aperta(){if(f==null){f=Modelli.figure();img=new Image[f.size()];}}
    private int alta(){return (f.size()+N-1)/N*90;}
    void disegna(Graphics c){
        int y0=Ui.TESTA,y1=u.H-Ui.PIEDE,w=u.W/N;c.setClip(0,y0,u.W,y1-y0);
        for(int i=scorri/90*N;i<f.size();i++){int x=i%N*w,y=y0+i/N*90-scorri;if(y>=y1)break;if(img[i]==null)img[i]=Figure.img(((String[])f.elementAt(i))[1],6,false);boolean q=((String[])f.elementAt(i))[1].equals(ora);u.smusso(c,q?Ui.LIME:Ui.BORDO,x+3,y+3,w-6,84);u.smusso(c,0x20261A,x+5,y+5,w-10,80);c.drawImage(img[i],x+(w-72)/2,y+9,20);}
        c.setClip(0,0,u.W,u.H);u.testata(c,"Scegli una figura");u.piede(c,new String[]{"Vuota","Ritocca"},1);
    }
    void trascina(int a,int b){scorri=Math.max(0,Math.min(scorri-b,alta()-(u.H-Ui.PIEDE-Ui.TESTA)));}
    void tocco(int x,int y){int p=u.qualePiede(x,y,2);if(p>=0){disegna(p==0?Figure.VUOTA:ora);return;}if(y<Ui.TESTA)return;int i=(y-Ui.TESTA+scorri)/90*N+Math.min(N-1,x*N/u.W);if(i<f.size()){String s=((String[])f.elementAt(i))[1];u.indietro();chi.prende(s);}}
    private void disegna(String s){u.apri(new Matita(s,new Prende(){public void prende(String d){u.indietro();chi.prende(d);}}));}
}
/** Disegno a punti, 12 per 12. */
final class Matita extends Vista {
    private static final int P=30;private final Prende chi;private final char[] d;private char col='7';private final Vector prima=new Vector();private int fx,fy;private boolean secchio,cambiato;
    Matita(String s,Prende p){chi=p;d=s.toCharArray();}
    private int cima(){return Ui.TESTA+4;} private int paletta(){return cima()+12*P+8;}
    void disegna(Graphics c){
        u.testata(c,"Disegna");int y0=cima();
        for(int y=0;y<12;y++)for(int x=0;x<12;x++){int k=Figure.colore(d[y*12+x]);if(k<0){c.setColor((x+y)%2==0?0x20261A:0x2C3424);}else c.setColor(Figure.COLORI[k]);c.fillRect(x*P,y0+y*P,P-1,P-1);}
        int p=paletta(),w=u.W/9;
        for(int i=0;i<18;i++){int x=i%9*w,y=p+i/9*42;char k=i<16?"0123456789abcdef".charAt(i):i==16?'.':' ';if(k==col&&i<17){c.setColor(Ui.LIME);c.fillRect(x,y,w,42);c.setColor(0);c.fillRect(x+2,y+2,w-4,38);}
            if(i<16){c.setColor(Figure.COLORI[i]);c.fillRect(x+4,y+4,w-8,34);if(i==0){c.setColor(Ui.BORDO);c.drawRect(x+4,y+4,w-9,33);}}
            else if(i==16){c.setColor(0x2C3424);c.fillRect(x+4,y+4,w-8,34);c.setColor(Ui.ROSSO);for(int j=0;j<3;j++)c.drawLine(x+6+j,y+36,x+w-9+j,y+6);}
            else{c.setColor(secchio?Ui.LIME:Ui.BORDO);c.fillRect(x+2,y+2,w-4,38);c.setColor(secchio?0:Ui.BIANCO);int m=x+w/2;c.drawArc(m-9,y+7,17,18,0,180);c.fillRect(m-7,y+16,14,16);c.fillTriangle(m-11,y+16,m-7,y+16,m-7,y+32);c.fillTriangle(m+10,y+16,m+6,y+16,m+6,y+32);}}
        u.piede(c,new String[]{"Annulla","Gira","Fatto"},2);
    }
    void giu(int x,int y){fx=x;fy=y;if(y>=cima()&&y<cima()+12*P){prima.addElement(new String(d));if(prima.size()>30)prima.removeElementAt(0);punto(x,y);}}
    void trascina(int a,int b){
        int n=Math.max(1,Math.max(Math.abs(a),Math.abs(b))/10);for(int i=1;i<=n;i++)punto(fx+a*i/n,fy+b*i/n);fx+=a;fy+=b;
    }
    private void punto(int x,int y){
        int i=x/P,j=(y-cima())/P;if(x<0||y<cima()||i>11||j>11)return;cambiato=true;if(secchio){riempi(i,j,d[j*12+i]);return;}d[j*12+i]=col;u.repaint();
    }
    private void riempi(int x,int y,char k){if(x<0||y<0||x>11||y>11||d[y*12+x]!=k||k==col)return;d[y*12+x]=col;riempi(x+1,y,k);riempi(x-1,y,k);riempi(x,y+1,k);riempi(x,y-1,k);}
    void tocco(int x,int y){
        int p=paletta();if(y>=p&&y<p+84){int i=(y-p)/42*9+Math.min(8,x*9/u.W);if(i<17)col=i<16?"0123456789abcdef".charAt(i):'.';else{secchio=!secchio;u.avvisa(secchio?"Il secchio riempie tutta la zona che tocchi.":"Ora colori un quadretto alla volta.");}return;}
        int k=u.qualePiede(x,y,3);if(k==0){if(prima.size()>0){((String)prima.lastElement()).getChars(0,144,d,0);prima.removeElementAt(prima.size()-1);}else u.avvisa("Non c'è altro da annullare.");}
        else if(k==1){prima.addElement(new String(d));for(int j=0;j<12;j++)for(int i=0;i<6;i++){char t=d[j*12+i];d[j*12+i]=d[j*12+11-i];d[j*12+11-i]=t;}cambiato=true;}
        else if(k==2){String s=new String(d);cambiato=false;u.indietro();chi.prende(s);}
    }
    boolean torna(){if(!cambiato)return false;u.apri(new Conferma("Esci senza salvare","Il disegno che hai cambiato si perde.","Esci"){void fai(){cambiato=false;u.indietro();}});return true;}
}
/** Modifica di un gioco. */
final class Banco extends Elenco {
    private final Gioco g;
    Banco(Gioco a){g=a;piede=new String[]{"Prova"};}
    void riempi(){
        nome=g.nome;righe.removeAllElements();metti(I.MAPPA,"Livelli",T.u(T.n(g.livelli.size()),g.livelli.size()==1?" livello, tocca per disegnarlo":" livelli"),"l");metti(I.SCATOLA,"Oggetti",T.u(T.n(g.cose.size()),": eroe, muri, nemici, premi"),"o");metti(I.LISTA,"Regole",T.u(Gioco.SCOPO[g.scopo],g.lato?", di lato":", dall'alto"),"r");Comuni.righe(this,g);
    }
    void scegli(Riga r){char k=((String)r.dato).charAt(0);if(k=='l')u.apri(new Livelli(g));else if(k=='o')u.apri(new Oggetti(g));else if(k=='r')u.apri(new Regole(g));else Comuni.scegli(u,g,k);}
    void premi(int i){prova(u,g,0);}
    static void prova(Ui u,Gioco g,int l){String s=g.manca(l);if(s!=null)u.avvisa(s);else u.apri(new Partita(g,l));}
}
final class Regole extends Elenco {
    private final Gioco g;Regole(Gioco a){g=a;nome="Regole";}
    private void r(String a,String b,String k){metti(-1,a,b,k);}
    void riempi(){
        righe.removeAllElements();r("Come si vince",Gioco.SCOPO[g.scopo],"s");if(g.scopo==Gioco.RESISTI)r("Quanto resistere",T.u(T.n(g.quanti)," secondi per livello"),"q");if(g.scopo==Gioco.PUNTI)r("Quanti punti",T.u(T.n(g.quanti)," per livello"),"q");
        r("Come si guarda",g.lato?"Di lato: si cade e si salta":"Dall'alto: si va in ogni direzione","v");if(g.lato)r("Salto",Gioco.SALTO[g.salto],"j");r("L'eroe spara",Gioco.SPARA[g.spara],"p");r("Vite",T.n(g.vite),"i");if(g.scopo!=Gioco.RESISTI)r("Tempo massimo",g.tempo==0?"Nessuno":T.u(T.n(g.tempo)," secondi per livello"),"t");
        r("Sfondo",Gioco.NOMISFONDI[g.sfondo],"b");r("Suoni",g.suoni?"Sì":"No","u");r("Frase iniziale",g.inizio.length()==0?"Nessuna":g.inizio,"f");
    }
    private void fatto(){g.salva(u);riempi();}
    private void numero(String n,String s,final char k){u.apri(new Numero(n,s){{virgola=false;max=4;}void fatto(String t){int v=App.intero(new String[]{t},0,0);if(k=='t')g.tempo=v;else if(k=='q')g.quanti=Math.max(1,v);else g.vite=Math.max(1,Math.min(99,v));Regole.this.fatto();}});}
    private void una(String n,String[] v,String[] s,int o,final char k){u.apri(new Scegli(n,v,s,o){void fatto(int i){if(k=='s')g.scopo=i;else if(k=='v')g.lato=i==1;else if(k=='j')g.salto=i;else if(k=='p')g.spara=i;else g.sfondo=i;Regole.this.fatto();}});}
    void scegli(Riga q){
        char k=((String)q.dato).charAt(0);
        if(k=='s')una("Come si vince",Gioco.SCOPO,new String[]{"Se c'è un'uscita, poi ci si arriva","Serve un oggetto che finisce il livello","Quelli che si possono eliminare","Un conto alla rovescia","Anche con oggetti che cadono","Come nel gioco delle casse"},g.scopo,k);
        else if(k=='v')una("Come si guarda",new String[]{"Dall'alto","Di lato"},new String[]{"Labirinti, avventure, astronavi","Piattaforme: si cade e si salta"},g.lato?1:0,k);
        else if(k=='j')una("Salto",Gioco.SALTO,null,g.salto,k);else if(k=='p')una("L'eroe spara",Gioco.SPARA,null,g.spara,k);else if(k=='b')una("Sfondo",Gioco.NOMISFONDI,null,g.sfondo,k);
        else if(k=='i')numero("Vite","Con quante vite si comincia",k);else if(k=='t')numero("Tempo massimo","Secondi per ogni livello. Zero: nessun limite",k);else if(k=='q')numero(g.scopo==Gioco.PUNTI?"Quanti punti":"Quanti secondi","Per ogni livello",k);
        else if(k=='u'){g.suoni=!g.suoni;fatto();}
        else u.apri(new Tastiera("Frase iniziale",g.inizio,"OK",true){void fatto(String s){g.inizio=s;Regole.this.fatto();}boolean vuoto(){return true;}});
    }
}
final class Oggetti extends Elenco {
    private final Gioco g;Oggetti(Gioco a){g=a;nome="Oggetti";piede=new String[]{"+ Aggiungi"};}
    void riempi(){righe.removeAllElements();for(int i=0;i<g.cose.size();i++){Cosa c=g.cosa(i);Riga r=new Riga(-1,c.nome,i==0?T.u("L'eroe, ",Cosa.VELOCE[c.veloce].toLowerCase()):c.spiega(),new Integer(i));r.img=c.immagine(false);righe.addElement(r);}}
    void scegli(Riga r){u.apri(new Oggetto(g,((Integer)r.dato).intValue()));}
    void premi(int i){
        if(g.cose.size()>=Gioco.MAXCOSE){u.avvisa(T.u("Un gioco può avere al massimo ",T.n(Gioco.MAXCOSE)," oggetti."));return;}
        u.apri(new Elenco(){
            {nome="Quale oggetto?";}
            void riempi(){righe.removeAllElements();Vector v=Modelli.pronti();metti(I.PIU,"Vuoto","Lo disegni e decidi tutto tu","");for(int i=0;i<v.size();i++){Cosa c=(Cosa)v.elementAt(i);Riga r=new Riga(-1,c.nome,c.spiega(),c);r.img=c.immagine(false);righe.addElement(r);}}
            void scegli(Riga r){Cosa c;if(r.dato instanceof Cosa)c=(Cosa)r.dato;else{c=new Cosa();c.nome="Oggetto";}String n=c.nome;int k=2;while(g.indice(c.nome)>=0)c.nome=T.u(n," ",T.n(k++));
                if(c.blocca==Cosa.PORTA&&g.indice(c.serve)<0)u.avvisa(T.u("Per aprirla serve «",c.serve,"»: aggiungi anche quella."));
                g.cose.addElement(c);g.salva(u);u.indietro();u.apri(new Oggetto(g,g.cose.size()-1));}
        });
    }
}
final class Oggetto extends Elenco {
    private final Gioco g;private final int i;private final Cosa c;
    Oggetto(Gioco a,int k){g=a;i=k;c=a.cosa(k);}
    private void r(String a,String b,String k){metti(-1,a,b,k);}
    void riempi(){
        nome=c.nome;righe.removeAllElements();Riga q=new Riga(-1,"Aspetto","Scegli una figura o disegnala","a");q.img=c.immagine(false);righe.addElement(q);r("Nome",c.nome,"n");
        if(i>0){r("Quando l'eroe lo tocca",Cosa.TOCCO[c.tocco],"t");r("Punti",c.punti==0?"Nessuno":T.n(c.punti),"p");r("Come si muove",Cosa.MUOVE[c.muove],"m");}
        if(i==0||c.muove!=Cosa.FERMO)r("Velocità",Cosa.VELOCE[c.veloce],"v");
        if(i>0){r("Blocca il passo?",c.blocca==Cosa.PORTA?T.u("Si apre con «",c.serve,"»"):Cosa.BLOCCA[c.blocca],"b");r("Si può eliminare?",c.colpibile?g.lato?"Sì, sparando o saltandoci sopra":"Sì, sparando":"No","e");r("Che cosa dice",c.dice.length()==0?"Niente":c.dice,"d");Figure.togli(this,"Togli dal gioco","Anche da tutti i livelli");}
    }
    private void fatto(){g.salva(u);riempi();}
    private void una(String n,String[] v,int o,final char k){u.apri(new Scegli(n,v,null,o){void fatto(int j){if(k=='t')c.tocco=j;else if(k=='m')c.muove=j;else if(k=='v')c.veloce=j;else if(j==Cosa.PORTA){chiave();return;}else c.blocca=j;Oggetto.this.fatto();}});}
    private void chiave(){
        Vector v=new Vector();for(int j=1;j<g.cose.size();j++)if(j!=i&&g.cosa(j).tocco==Cosa.PRENDI)v.addElement(g.cosa(j).nome);if(v.size()==0){u.avvisa("Prima aggiungi un oggetto che si prende, per esempio una chiave.");return;}
        final String[] n=new String[v.size()];v.copyInto(n);u.apri(new Scegli("Che cosa la apre?",n,null,-1){void fatto(int j){c.blocca=Cosa.PORTA;c.serve=n[j];Oggetto.this.fatto();}});
    }
    void scegli(Riga q){
        char k=((String)q.dato).charAt(0);
        if(k=='a')u.apri(new Figurine(c.dis,new Prende(){public void prende(String d){c.disegna(d);Oggetto.this.fatto();}}));
        else if(k=='n')u.apri(new Tastiera("Nome",c.nome,"OK",false){void fatto(String s){int j=g.indice(s);if(j>=0&&j!=i){u.avvisa("C'è già un oggetto con questo nome.");return;}for(j=0;j<g.cose.size();j++)if(g.cosa(j).serve.equals(c.nome))g.cosa(j).serve=s;c.nome=s;Oggetto.this.fatto();}});
        else if(k=='t')una("Se lo tocca",Cosa.TOCCO,c.tocco,k);else if(k=='m')una("Come si muove",Cosa.MUOVE,c.muove,k);else if(k=='v')una("Velocità",Cosa.VELOCE,c.veloce,k);else if(k=='b')una("Blocca il passo?",Cosa.BLOCCA,c.blocca,k);
        else if(k=='p')u.apri(new Numero("Punti","Quando si prende o si elimina"){{virgola=false;max=4;}void fatto(String s){c.punti=App.intero(new String[]{s},0,0);Oggetto.this.fatto();}});
        else if(k=='e'){c.colpibile=!c.colpibile;fatto();}
        else if(k=='d')u.apri(new Tastiera("Che cosa dice",c.dice,"OK",true){void fatto(String s){c.dice=s;Oggetto.this.fatto();}boolean vuoto(){return true;}});
        else if(k=='x')u.apri(new Conferma("Togli",T.u("Tolgo «",c.nome,"» dal gioco e da tutti i livelli?"),"Togli"){void fai(){for(int j=0;j<g.cose.size();j++)if(j!=i&&g.cosa(j).blocca==Cosa.PORTA&&g.cosa(j).serve.equals(c.nome)){u.avvisa(T.u("Serve ad aprire «",g.cosa(j).nome,"». Cambia prima quello."));return;}g.togli(i);g.salva(u);u.indietro();}});
    }
}
final class Livelli extends Elenco {
    private final Gioco g;Livelli(Gioco a){g=a;nome="Livelli";piede=new String[]{"+ Vuoto","+ Copia"};forte=0;}
    void riempi(){righe.removeAllElements();for(int i=0;i<g.livelli.size();i++){Livello l=g.livello(i);String s=g.manca(i);metti(I.MAPPA,T.u("Livello ",T.n(i+1)),s!=null?"Da finire":T.u(T.n(l.w)," per ",T.n(l.h)," caselle"),new Integer(i));}}
    void scegli(Riga r){u.apri(new Disegno(g,((Integer)r.dato).intValue()));}
    void premi(int i){
        if(g.livelli.size()>=Gioco.MAXLIVELLI){u.avvisa(T.u("Al massimo ",T.n(Gioco.MAXLIVELLI)," livelli."));return;}Livello a=(Livello)g.livelli.lastElement(),l=i==1?new Livello(a.w,a.h):new Livello();if(i==1)System.arraycopy(a.m,0,l.m,0,a.m.length);
        g.livelli.addElement(l);g.salva(u);riempi();u.apri(new Disegno(g,g.livelli.size()-1));
    }
}
/** Un livello da riempire col dito: si sceglie l'oggetto sotto e si tocca la mappa. */
final class Disegno extends Vista {
    private static final int C=36,MANO=-1,GOMMA=0,S=56;private final Gioco g;private final int n;private final Livello l;private int px,py,sel=2,sc,fx,fy;private boolean mappa,cambiato,cancella;
    Disegno(Gioco a,int i){g=a;n=i;l=a.livello(i);if(g.cose.size()<2)sel=1;py=l.h*C;limita();}
    private int fondo(){return Math.min(Ui.TESTA+12*C,H()-Ui.PIEDE-S);} private int H(){return u==null?640:u.H;} private int W(){return u==null?360:u.W;}
    private void limita(){px=Math.max(0,Math.min(px,l.w*C-W()));py=Math.max(0,Math.min(py,l.h*C-(fondo()-Ui.TESTA)));}
    void aperta(){limita();}
    private void salva(){if(cambiato){cambiato=false;g.salva(u);}} void nascosta(){salva();} void chiusa(){salva();} void coperta(){salva();}
    void disegna(Graphics c){
        int y0=Ui.TESTA,y1=fondo(),W=u.W;c.setClip(0,y0,W,y1-y0);c.setColor(Gioco.SFONDI[g.sfondo]);c.fillRect(0,y0,W,y1-y0);c.setColor(0x4A5A2A);
        for(int x=C-px%C;x<W;x+=C)c.drawLine(x,y0,x,y1);for(int y=C-py%C;y<y1-y0;y+=C)c.drawLine(0,y0+y,W,y0+y);
        for(int y=py/C;y<l.h&&y*C-py<y1-y0;y++)for(int x=px/C;x<l.w&&x*C-px<W;x++){int k=l.m[y*l.w+x];if(k>0)c.drawImage(g.cosa(k-1).immagine(false),x*C-px,y0+y*C-py,20);}
        c.setColor(Ui.LIME);if(l.w*C>W)c.fillRect(W*px/(l.w*C),y1-4,W*W/(l.w*C),4);if(l.h*C>y1-y0)c.fillRect(W-4,y0+(y1-y0)*py/(l.h*C),4,(y1-y0)*(y1-y0)/(l.h*C));
        c.setClip(0,0,W,u.H);c.setColor(0);c.fillRect(0,y1,W,S);
        for(int i=-1;i<=g.cose.size();i++){int x=(i+1)*S-sc;if(x<=-S||x>=W)continue;boolean q=i==sel;u.smusso(c,q?Ui.LIME:Ui.BORDO,x+2,y1+3,S-4,S-6);c.setColor(0x20261A);c.fillRect(x+7,y1+7,S-14,S-14);
            if(i==MANO){u.icona(c,I.CONV,1,false,x+13,y1+13);}else if(i==GOMMA){c.setColor(Ui.ROSSO);for(int j=-2;j<3;j++){c.drawLine(x+16+j,y1+16,x+40+j,y1+40);c.drawLine(x+40+j,y1+16,x+16+j,y1+40);}}else c.drawImage(g.cosa(i-1).immagine(false),x+10,y1+10,20);}
        u.testata(c,T.u("Livello ",T.n(n+1),sel==MANO?": sposta":sel==GOMMA?": cancella":T.u(": ",g.cosa(sel-1).nome)));u.piede(c,new String[]{"Altro","Prova"},1);
    }
    void giu(int x,int y){fx=x;fy=y;mappa=y>=Ui.TESTA&&y<fondo();if(mappa&&sel!=MANO){int i=casella(x,y);cancella=i>=0&&sel>0&&l.m[i]==sel;metti(x,y);}}
    void trascina(int a,int b){
        if(!mappa){if(fy>=fondo()&&fy<fondo()+S)sc=Math.max(0,Math.min(sc-a,(g.cose.size()+2)*S-u.W));return;}
        if(sel==MANO){px-=a;py-=b;limita();return;}int n=Math.max(1,Math.max(Math.abs(a),Math.abs(b))/12);for(int i=1;i<=n;i++)metti(fx+a*i/n,fy+b*i/n);fx+=a;fy+=b;
    }
    void rilascia(){mappa=false;}
    private int casella(int x,int y){int i=(x+px)/C,j=(y-Ui.TESTA+py)/C;return x<0||y<Ui.TESTA||y>=fondo()||i>=l.w||j>=l.h?-1:j*l.w+i;}
    private void metti(int x,int y){
        int i=casella(x,y);if(i<0)return;byte k=(byte)(cancella?0:sel);if(cancella&&l.m[i]!=sel)return;if(l.m[i]==k)return;
        // L'eroe e' uno solo: metterlo altrove lo sposta.
        if(k==1){int d=l.dove(1);if(d>=0)l.m[d]=0;}l.m[i]=k;cambiato=true;u.repaint();
    }
    void tocco(int x,int y){
        if(mappa){mappa=false;return;}int p=u.qualePiede(x,y,2);if(p==1){salva();Banco.prova(u,g,n);return;}if(p==0){altro();return;}
        if(y>=fondo()&&y<fondo()+S){int i=(x+sc)/S-1;if(i<=g.cose.size())sel=i;}
    }
    private void altro(){
        u.apri(new Scegli(T.u("Livello ",T.n(n+1)),new String[]{"Larghezza","Altezza","Svuota","Elimina il livello"},new String[]{T.u(T.n(l.w)," caselle, ",T.n(l.w/10),l.w==10?" schermo":" schermi"),T.u(T.n(l.h)," caselle, ",T.n(l.h/12),l.h==12?" schermo":" schermi"),"Toglie tutto","Gli altri restano"},-1){void fatto(int i){
            if(i==0)u.apri(new Scegli("Larghezza",new String[]{"1 schermo","2 schermi","3 schermi","4 schermi"},null,l.w/10-1){void fatto(int k){misura((k+1)*10,l.h);}});
            else if(i==1)u.apri(new Scegli("Altezza",new String[]{"1 schermo","2 schermi"},null,l.h/12-1){void fatto(int k){misura(l.w,(k+1)*12);}});
            else if(i==2)u.apri(new Conferma("Svuota","Tolgo tutto da questo livello?","Svuota"){void fai(){for(int j=0;j<l.m.length;j++)l.m[j]=0;cambiato=true;}});
            else if(g.livelli.size()==1)u.avvisa("Un gioco ha bisogno di almeno un livello.");
            else u.apri(new Conferma("Elimina",T.u("Elimino il livello ",T.n(n+1),"?"),"Elimina"){void fai(){cambiato=false;g.livelli.removeElementAt(n);g.salva(u);u.indietro();}});
        }});
    }
    private void misura(final int w,final int h){
        if(w<l.w||h<l.h)u.apri(new Conferma("Rimpicciolisci","Quello che resta fuori si perde.","Va bene"){void fai(){l.misura(w,h);cambiato=true;Disegno.this.limita();}});else{int a=l.h;l.misura(w,h);py+=(h-a)*C;cambiato=true;limita();}
    }
}
