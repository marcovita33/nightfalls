import java.util.*;
import javax.microedition.lcdui.*;

/** Scelta da un elenco di parole. */
abstract class Scegli extends Elenco {
    private final String[] cose,sotto;private final int ora;
    Scegli(String n,String[] c,String[] s,int o){nome=n;cose=c;sotto=s;ora=o;}
    void riempi(){righe.removeAllElements();for(int i=0;i<cose.length;i++){metti(-1,cose[i],sotto==null?null:sotto[i],new Integer(i));if(i==ora)((Riga)righe.elementAt(i)).destra="ora";}}
    void scegli(Riga r){int i=((Integer)r.dato).intValue();u.indietro();fatto(i);}
    abstract void fatto(int i);
}
/** Le voci di un gestionale. */
final class Registro extends Elenco {
    static final int QUANTE=300;
    final Raccolta a;private String cerca="",valore="";private int campo=-1;private int totale;
    Registro(Raccolta x){a=x;nome=x.nome;piede=new String[]{"Altro","Totali","+ Nuovo"};forte=2;}
    /** Aperto gia' filtrato, per esempio sugli ordini di un cliente. */
    Registro(Raccolta x,int c,String v){this(x);campo=c;valore=v;}
    void aperta(){nome=a.nome;super.aperta();}
    void riempi(){
        righe.removeAllElements();Vector v=a.scegli(cerca,campo,valore);totale=v.size();boolean f=cerca.length()>0||campo>=0;
        if(f){metti(I.CERCA,campo>=0?T.u(a.campo(campo).nome,": ",valore):T.u("Cerco: ",cerca),T.u(voci(totale),""),"x");((Riga)righe.elementAt(0)).destra="Togli";}
        else if(a.righe.size()>5)metti(I.CERCA,T.u("Cerca fra ",voci(totale)),null,"c");
        int d=a.destra();for(int i=0;i<v.size()&&i<QUANTE;i++){String[] r=(String[])v.elementAt(i);Riga q=new Riga(-1,a.titolo(r),a.sotto(r),r);if(d>=0)q.destra=a.mostra(r,d);righe.addElement(q);}
        if(totale>QUANTE)metti(I.CERCA,T.u("Altre ",T.n(totale-QUANTE)),"Cerca una parola per trovarle","c");
        vuoto=f?"Niente con queste parole.":"Ancora nessuna voce. Tocca «+ Nuovo» per scrivere la prima.\n\nIn «Altro» puoi cambiare i campi, l'ordine e il nome.";
    }
    static String voci(int n){return n==1?"1 voce":T.u(T.n(n)," voci");}
    void scegli(Riga r){
        if(r.dato instanceof String[]){u.apri(new Modulo(a,(String[])r.dato,false));return;}
        if(((String)r.dato).equals("x")){cerca="";campo=-1;scorri=0;riempi();}else cerca();
    }
    void cerca(){u.apri(new Tastiera("Cerca",cerca,"Cerca",false){void fatto(String s){cerca=s;campo=-1;scorri=0;riempi();}});}
    void premi(int i){
        if(i==0)u.apri(new AltroArchivio(a,this));
        else if(i==1)u.apri(new Totali(a,cerca,campo,valore));
        else{String[] r=a.nuova();if(campo>=0&&a.campo(campo).tipo!=Campo.CONTO&&(a.campo(campo).tipo==Campo.LEGATO||a.campo(campo).tipo==Campo.SCELTA||a.campo(campo).tipo==Campo.TESTO))r[campo]=valore;u.apri(new Modulo(a,r,true));}
    }
}
/** Una voce da compilare. Si salva da sola a ogni modifica. */
final class Modulo extends Pagina {
    private final Raccolta a;private final String[] r;private boolean dentro,guida;private int prossimo=-1;private Object legate;
    Modulo(Raccolta x,String[] y,boolean nuova){a=x;r=y;dentro=!nuova;guida=nuova;nome=x.nome;}
    void aperta(){
        piede=dentro?new String[]{"Elimina","Fatto"}:new String[]{"Annulla","Salva"};forte=1;int s=scorri;blocchi.removeAllElements();
        for(int i=0;i<a.campi.size();i++){Campo k=a.campo(i);String v=a.mostra(r,i);
            if(k.tipo==Campo.CONTO)metti(new Blocco(Blocco.LINK,I.CALC,v.length()==0?"-":v,T.u(k.nome,", conto automatico"),new Integer(i)));
            else metti(new Blocco(Blocco.LINK,icona(k),v.length()==0?"Tocca per scrivere":v,k.nome,new Integer(i)));}
        if(dentro)collegate();ridisponi();scorri=s;impagina();
        if(guida&&prossimo<0){prossimo=0;chiedi(0);}
    }
    static int icona(Campo k){return k.tipo==Campo.NUMERO?I.CALC:k.tipo==Campo.DATA?I.TEMPO:k.tipo==Campo.SINO?I.LISTA:k.tipo==Campo.SCELTA?I.AVANTI:k.tipo==Campo.LEGATO?I.CARTELLA:k.tipo==Campo.CONTO?I.CALC:I.NOTA;}
    /** Quante voci delle altre app parlano di questa: gli ordini di un cliente, le spese di un'auto. */
    private void collegate(){
        String io=a.titolo(r);
        for(int i=0;i<u.mem.voci.size();i++){Voce v=(Voce)u.mem.voci.elementAt(i);if(v.tipo!=Voce.APP||!v.sotto.equals("gestionale")||v.titolo.equals(a.nome))continue;
            String t=u.mem.testo(v);if(t.indexOf(T.u("\t",a.nome,"\n"))<0)continue;Vector l=App.tutte(t);if(l.size()==0)continue;Raccolta x=(Raccolta)l.elementAt(0);x.v=v;x.nome=v.titolo;
            for(int c=0;c<x.campi.size();c++){Campo k=x.campo(c);if(k.tipo!=Campo.LEGATO||!k.extra.equals(a.nome))continue;Vector w=x.scegli("",c,io);int d=x.destra();String s=Registro.voci(w.size());if(d>=0&&w.size()>0)s=T.u(s,", ",Raccolta.mostra(x.somma(w,d)[1],x.campo(d).unita()));metti(new Blocco(Blocco.LINK,I.CARTELLA,x.nome,s,new Registro(x,c,io)));}}
    }
    /** Aggiorna le app collegate quando cambia il nome di una voce (o dell'app intera, con prima=null). */
    static void rinomina(Ui u,String app,String nuova,String prima,String dopo){
        Vector t=new Vector();for(int i=0;i<u.mem.voci.size();i++){Voce v=(Voce)u.mem.voci.elementAt(i);if(v.tipo==Voce.APP&&v.sotto.equals("gestionale")&&!v.titolo.equals(nuova))t.addElement(v);}
        for(int i=0;i<t.size();i++){Voce v=(Voce)t.elementAt(i);if(u.mem.testo(v).indexOf(T.u("\t",app,"\n"))<0)continue;App x=App.da(u,v);if(!(x instanceof Raccolta))continue;Raccolta y=(Raccolta)x;boolean si=false;
            for(int c=0;c<y.campi.size();c++){Campo k=y.campo(c);if(k.tipo!=Campo.LEGATO||!k.extra.equals(app))continue;if(prima==null){k.extra=nuova;si=true;}else for(int j=0;j<y.righe.size();j++)if(y.riga(j)[c].equals(prima)){y.riga(j)[c]=dopo;si=true;}}
            if(si)y.salva(u);}
    }
    private boolean piena(){for(int i=0;i<r.length;i++)if(r[i].length()>0&&a.campo(i).tipo!=Campo.DATA)return true;return false;}
    private boolean salva(){if(!dentro){if(!piena()){u.avvisa("Scrivi almeno un campo.");return false;}a.righe.addElement(r);dentro=true;}return a.salva(u);}
    private void segna(int c,String s){
        String prima=a.titolo(r);r[c]=s;if(dentro||piena()){boolean c2=dentro&&!prima.equals(a.titolo(r));salva();if(c2)rinomina(u,a.nome,a.nome,prima,a.titolo(r));}aperta();if(guida){prossimo=c+1;while(prossimo<r.length&&(a.campo(prossimo).tipo==Campo.CONTO||a.campo(prossimo).tipo==Campo.SINO||r[prossimo].length()>0))prossimo++;if(prossimo<r.length)chiedi(prossimo);else guida=false;}}
    void tocca(Blocco b){if(b.dato instanceof Vista){u.apri((Vista)b.dato);return;}guida=false;chiedi(((Integer)b.dato).intValue());}
    private void chiedi(final int c){
        final Campo k=a.campo(c);
        if(k.tipo==Campo.CONTO){u.avvisa("Si calcola da solo. La regola si cambia in Altro, Campi.");return;}
        if(k.tipo==Campo.SINO){segna(c,r[c].equals("1")?"":"1");return;}
        if(k.tipo==Campo.NUMERO)u.apri(new Cifre(k.nome,k.extra,r[c]){void fatto(double v){segna(c,v==v?Double.toString(v):"");}});
        else if(k.tipo==Campo.DATA)u.apri(new Giorno(k.nome,r[c]){void fatto(String s){segna(c,s);}});
        else if(k.tipo==Campo.SCELTA){final String[] o=T.dividi(k.extra,'|');int q=-1;for(int i=0;i<o.length;i++)if(o[i].equals(r[c]))q=i;u.apri(new Scegli(k.nome,o,null,q){void fatto(int i){segna(c,o[i]);}});}
        else if(k.tipo==Campo.LEGATO)legata(c,k);
        else u.apri(new Tastiera(k.nome,r[c],"OK",true){void fatto(String s){segna(c,s);}boolean vuoto(){return true;}});
    }
    private void legata(final int c,Campo k){
        App x=App.cerca(u,k.extra);if(!(x instanceof Raccolta)){u.avvisa(T.u("Non trovo l'app «",k.extra,"»."));return;}
        final Raccolta y=(Raccolta)x;
        u.apri(new Elenco(){
            {nome=k(c);piede=new String[]{"Nessuno","+ Nuovo"};forte=1;vuoto=T.u("«",y.nome,"» è vuota. Aggiungi qui la prima voce.");}
            void riempi(){righe.removeAllElements();Vector v=y.scegli("",-1,"");for(int i=0;i<v.size();i++){String[] q=(String[])v.elementAt(i);metti(-1,y.titolo(q),y.sotto(q),y.titolo(q));}}
            void scegli(Riga q){String s=(String)q.dato;u.indietro();Modulo.this.segna(c,s);}
            void premi(int i){if(i==0){u.indietro();Modulo.this.segna(c,"");}else u.apri(new Modulo(y,y.nuova(),true));}
        });
    }
    private String k(int c){return a.campo(c).nome;}
    void premi(int i){
        if(i==1){if(dentro||salva())u.indietro();return;}
        if(!dentro){u.indietro();return;}
        u.apri(new Conferma("Elimina",T.u("Elimino «",a.titolo(r),"»?"),"Elimina"){void fai(){a.righe.removeElement(r);a.salva(u);u.indietro();}});
    }
}
/** Tastierino che fa anche i conti: «12+5» toglie il pensiero di quanto c'era prima. */
abstract class Cifre extends Tasti {
    private final String nome,unita;private String e;private boolean nuovo=true;
    Cifre(String n,String un,String v){nome=n;unita=un;e=v.length()==0?"":piatto(v);tasti=new String[][]{{"7","8","9","canc"},{"4","5","6","×"},{"1","2","3","-"},{"0",",","C","+"},{"Annulla","OK"}};}
    abstract void fatto(double v);
    private static String piatto(String v){double d;try{d=Double.parseDouble(v);}catch(NumberFormatException x){return "";}String s=Calc.mostra(d);StringBuffer b=new StringBuffer();for(int i=0;i<s.length();i++)if(s.charAt(i)!='.')b.append(s.charAt(i));return b.toString();}
    int cima(){return 236;}
    void disegna(Graphics c){
        u.testata(c,nome);u.t.scrivi(c,"Anche un conto, come 12+5",T.GRIGIO,16,72);T f=u.num.largo(e)>u.W-32?u.g:u.num;String s=e.length()==0?"0":e;while(f.largo(s)>u.W-32)s=s.substring(1);f.scrivi(c,s,e.length()==0||nuovo?T.GRIGIO:T.BIANCO,16,f==u.num?104:122);
        double v=Raccolta.valore(e);if(v==v&&e.length()>0){String q=Raccolta.mostra(v,unita);u.g.scrivi(c,q,T.LIME,16,184);}griglia(c);
    }
    void batti(String s){
        if(s.equals("Annulla")){u.indietro();return;}
        if(s.equals("OK")){double v=Raccolta.valore(e);if(e.length()>0&&v!=v){u.avvisa("Il conto non è completo.");return;}u.indietro();fatto(v);return;}
        if(s.equals("C")){e="";nuovo=false;return;}
        if(s.equals("canc")){if(e.length()>0)e=e.substring(0,e.length()-1);nuovo=false;return;}
        boolean cifra=s.charAt(0)>='0'&&s.charAt(0)<='9'||s.equals(",");if(nuovo&&cifra)e="";nuovo=false;
        char k=e.length()==0?' ':e.charAt(e.length()-1);
        if(!cifra){if(e.length()==0&&!s.equals("-"))return;if("+-×".indexOf(k)>=0){e=e.substring(0,e.length()-1);if(e.length()==0&&!s.equals("-"))return;}}
        else if(s.equals(",")){int p=e.length()-1;while(p>=0&&"+-×".indexOf(e.charAt(p))<0){if(e.charAt(p)==',')return;p--;}if(p==e.length()-1)e=T.u(e,"0");}
        if(e.length()<30)e=T.u(e,s);
    }
}
/** Una data: oggi e dintorni con un tocco, le altre dal tastierino. */
abstract class Giorno extends Elenco {
    private final String ora;
    Giorno(String n,String o){nome=n;ora=o;}
    abstract void fatto(String s);
    void riempi(){
        righe.removeAllElements();long t=System.currentTimeMillis();String[] n={"Oggi","Ieri","Domani","Fra una settimana"};int[] d={0,-1,1,7};
        for(int i=0;i<4;i++){long k=t+d[i]*Scorta.G;metti(I.TEMPO,n[i],T.data(k,true),T.n(Scorta.oggi(k)));if(((Riga)righe.elementAt(i)).dato.equals(ora))((Riga)righe.elementAt(i)).destra="ora";}
        metti(I.NOTA,"Un altro giorno",ora.length()==8?T.u("Adesso è il ",Scorta.mostra(Integer.parseInt(ora))):"Scrivi giorno, mese e anno","w");metti(-1,"Nessuna data",null,"");
    }
    void scegli(Riga r){
        String s=(String)r.dato;if(!s.equals("w")){u.indietro();fatto(s);return;}
        u.apri(new Numero(nome,"Giorno, mese e anno: 31 03 2027"){{virgola=false;}
            String mostra(String t){StringBuffer o=new StringBuffer();for(int i=0;i<t.length();i++){if(i==2||i==4)o.append('/');o.append(t.charAt(i));}return o.toString();}
            boolean vale(String t){if(t.length()==8&&Scorta.data(t)>0)return true;u.avvisa("Data non valida. Esempio: 31 03 2027.");return false;}
            void fatto(String t){u.indietro();Giorno.this.fatto(T.n(Scorta.data(t)));}});
    }
}
/** Somme e raggruppamenti di quello che si vede nell'elenco. */
final class Totali extends Pagina {
    private final Raccolta a;private final String cerca,valore;private final int campo;private int per=-1,cosa=-1;
    Totali(Raccolta x,String q,int c,String v){a=x;cerca=q;campo=c;valore=v;nome="Totali";}
    void aperta(){
        Vector v=a.scegli(cerca,campo,valore);blocchi.removeAllElements();metti(new Blocco(Blocco.TITOLO,Registro.voci(v.size())));
        if(campo>=0)metti(new Blocco(Blocco.GRIGIO,T.u("Solo ",a.campo(campo).nome,T.u(": ",valore))));else if(cerca.length()>0)metti(new Blocco(Blocco.GRIGIO,T.u("Solo quelle con «",cerca,"»")));
        boolean num=false;int gruppi=0;
        for(int i=0;i<a.campi.size();i++){Campo k=a.campo(i);if(k.tipo==Campo.SINO||k.tipo==Campo.SCELTA||k.tipo==Campo.DATA||k.tipo==Campo.LEGATO){if(per<0)per=i;gruppi++;}if(!k.numero())continue;num=true;if(cosa<0)cosa=a.destra();if(cosa<0)cosa=i;
            double[] s=a.somma(v,i);metti(new Blocco(Blocco.CAPO,k.nome));if(s[0]==0){testo("Nessun numero.");continue;}metti(new Blocco(Blocco.TITOLO,Raccolta.mostra(s[1],k.unita())));metti(new Blocco(Blocco.GRIGIO,T.u(T.u("Media ",Raccolta.mostra(s[1]/s[0],k.unita())),T.u(", da ",Raccolta.mostra(s[2],""),T.u(" a ",Raccolta.mostra(s[3],k.unita()))))));}
        if(!num)testo("Aggiungi un campo di tipo Numero e qui vedrai somma e media.");
        if(per>=0&&v.size()>0){
            Campo p=a.campo(per);metti(new Blocco(Blocco.CAPO,T.u("Diviso per ",p.nome.toLowerCase())));if(gruppi>1)metti(new Blocco(Blocco.PULSANTE,0,"Dividi per un altro campo",null,"p"));
            Vector g=a.gruppi(v,per);for(int i=0;i<g.size()&&i<60;i++){Object[] o=(Object[])g.elementAt(i);Vector w=(Vector)o[1];String s=Registro.voci(w.size());if(cosa>=0)s=T.u(Raccolta.mostra(a.somma(w,cosa)[1],a.campo(cosa).unita()),", ",s);
                String t=(String)o[0];if(p.tipo==Campo.SINO)t=T.u(p.nome,": ",t.toLowerCase());metti(new Blocco(Blocco.LINK,Modulo.icona(p),t,s,p.tipo==Campo.DATA||t.equals("Non indicato")?null:(Object)o[0]));}
        }
    }
    void tocca(Blocco b){
        if(b.dato==null)return;if(b.tipo==Blocco.LINK){u.apri(new Registro(a,per,(String)b.dato));return;}
        Vector v=new Vector();for(int i=0;i<a.campi.size();i++){int t=a.campo(i).tipo;if(t==Campo.SINO||t==Campo.SCELTA||t==Campo.DATA||t==Campo.LEGATO)v.addElement(new Integer(i));}
        final int[] q=new int[v.size()];String[] n=new String[q.length];int o=-1;for(int i=0;i<q.length;i++){q[i]=((Integer)v.elementAt(i)).intValue();n[i]=a.campo(q[i]).nome;if(q[i]==per)o=i;}
        u.apri(new Scegli("Dividi per",n,null,o){void fatto(int i){per=q[i];Totali.this.aperta();}});
    }
}
/** Ordine, campi, nome, esportazione. */
final class AltroArchivio extends Elenco {
    private final Raccolta a;private final Registro da;
    AltroArchivio(Raccolta x,Registro r){a=x;da=r;nome=x.nome;}
    void riempi(){
        nome=a.nome;righe.removeAllElements();metti(I.CERCA,"Cerca","In tutti i campi","c");metti(I.CONV,"Ordine",a.ordine<0?"Le ultime aggiunte in alto":T.u("Per ",a.campo(a.ordine/2).nome.toLowerCase(),a.ordine%2==1?", al contrario":""),"o");
        metti(I.STRUMENTI,"Campi",T.u(T.n(a.campi.size()),": aggiungi, cambia, togli"),"k");metti(I.FILE,"Salva per Excel","File CSV sulla microSD","e");
        u.righeApp(this,a);
    }
    void scegli(Riga r){
        char k=((String)r.dato).charAt(0);
        if(k=='c'){u.indietro();da.cerca();}
        else if(k=='k')u.apri(new Campi(a));
        else if(k=='e'){u.avvisa("Salvo...");new Thread(){public void run(){try{u.avvisa(T.u("Salvato in ",u.disco.scrivi(T.u("app/",App.file(a.nome),".csv"),Disco.utf8(a.csv()))," sulla microSD."));}catch(Throwable e){u.avvisa(T.u("Non salvato: ",App.errore(e),"."));}}}.start();}
        else if(k=='o'){
            String[] n=new String[a.campi.size()*2+1];n[0]="Ultime aggiunte in alto";for(int i=0;i<a.campi.size();i++){Campo c=a.campo(i);boolean m=c.numero(),d=c.tipo==Campo.DATA;n[i*2+1]=T.u(c.nome,m?", dal più piccolo":d?", dalla più vecchia":", dalla A");n[i*2+2]=T.u(c.nome,m?", dal più grande":d?", dalla più recente":", dalla Z");}
            u.apri(new Scegli("Ordine",n,null,a.ordine+1){void fatto(int i){a.ordine=i-1;a.salva(u);AltroArchivio.this.riempi();}});
        }else u.scegliApp(a,k);
    }
}
/** I campi di un archivio. */
final class Campi extends Elenco {
    private final Raccolta a;
    Campi(Raccolta x){a=x;nome="Campi";piede=new String[]{"+ Nuovo campo"};}
    static String spiega(Raccolta a,Campo k){
        if(k.tipo==Campo.NUMERO)return k.extra.length()==0?"Numero":T.u("Numero in ",k.extra);if(k.tipo==Campo.SCELTA)return T.u("Scelta: ",k.extra.replace('|','/'));if(k.tipo==Campo.LEGATO)return T.u("Voce di «",k.extra,"»");
        if(k.tipo==Campo.CONTO){String[] p=T.dividi(k.extra,'|');return p.length<3?"Conto":T.u(T.u(pezzo(a,p[0])," ",p[1].equals("*")?"×":p[1].equals("/")?"÷":p[1])," ",pezzo(a,p[2]));}return Campo.TIPI[k.tipo];
    }
    private static String pezzo(Raccolta a,String s){if(!s.startsWith("#"))return s.replace('.',',');int i=App.intero(new String[]{s.substring(1)},0,-1);return i>=0&&i<a.campi.size()?a.campo(i).nome:"?";}
    void riempi(){righe.removeAllElements();for(int i=0;i<a.campi.size();i++){Campo k=a.campo(i);metti(Modulo.icona(k),k.nome,spiega(a,k),new Integer(i));}}
    void scegli(Riga r){u.apri(new UnCampo(a,((Integer)r.dato).intValue()));}
    void premi(int i){
        if(a.campi.size()>=Raccolta.MAX){u.avvisa(T.u("Ogni app può avere al massimo ",T.n(Raccolta.MAX)," campi."));return;}
        u.apri(new Tastiera("Nome del campo","","Avanti",false){void fatto(final String n){UnCampo.tipo(u,a,-1,new Ricevi(){public void ricevi(int t,String e){a.aggiungi(new Campo(t,n,e));a.salva(u);u.vista().aperta();}});}});
    }
}
interface Ricevi{void ricevi(int tipo,String extra);}
final class UnCampo extends Elenco {
    private final Raccolta a;private final int c;
    UnCampo(Raccolta x,int i){a=x;c=i;nome=x.campo(i).nome;}
    void riempi(){Campo k=a.campo(c);nome=k.nome;righe.removeAllElements();metti(I.NOTA,"Nome",k.nome,"n");metti(Modulo.icona(k),"Tipo",Campi.spiega(a,k),"t");if(c>0)metti(I.CONV,"Sposta in su",c==1?"Il primo campo fa da titolo":null,"s");Figure.togli(this,"Togli il campo","Con i suoi valori");}
    void scegli(Riga r){
        char q=((String)r.dato).charAt(0);final Campo k=a.campo(c);
        if(q=='n')u.apri(new Tastiera("Nome del campo",k.nome,"OK",false){void fatto(String s){k.nome=s;a.salva(u);UnCampo.this.riempi();}});
        else if(q=='s'){a.sali(c);a.salva(u);u.indietro();}
        else if(q=='t')tipo(u,a,c,new Ricevi(){public void ricevi(int t,String e){a.cambia(c,t,e);a.salva(u);UnCampo.this.riempi();}});
        else{String chi=a.usato(c);if(chi!=null)u.avvisa(T.u("Serve al conto «",chi,"». Togli prima quello."));else if(a.campi.size()==1)u.avvisa("Almeno un campo deve restare.");
            else u.apri(new Conferma("Togli",T.u("Tolgo «",k.nome,"» da tutte le voci? I valori scritti si perdono."),"Togli"){void fai(){a.togli(c);a.salva(u);u.indietro();}});}
    }
    /** Chiede il tipo e quello che serve a quel tipo. c=-1 per un campo nuovo. */
    static void tipo(final Ui u,final Raccolta a,final int c,final Ricevi r){
        final Campo k=c<0?null:a.campo(c);final int n=u.sola()?6:7;String[] t=new String[n],s=new String[n];System.arraycopy(Campo.TIPI,0,t,0,n);System.arraycopy(Campo.SPIEGA,0,s,0,n);
        u.apri(new Scegli("Che tipo di campo?",t,s,k==null?-1:k.tipo){void fatto(final int i){
            if(i==Campo.NUMERO){final String[] m={"Senza unità","€","kg","litri","pezzi","ore","km","m","%","Un'altra"};u.apri(new Scegli("Unità di misura",m,null,-1){void fatto(int j){if(j==9)u.apri(new Tastiera("Unità di misura","","OK",false){void fatto(String x){r.ricevi(i,x.replace('|',' '));}});else r.ricevi(i,j==0?"":m[j]);}});}
            else if(i==Campo.SCELTA)u.apri(new Tastiera("Le scelte, separate da una virgola",k!=null&&k.tipo==i?k.extra.replace('|',','):"","OK",false){void fatto(String x){String[] p=T.dividi(x.replace('|',',').replace('\n',','),',');StringBuffer b=new StringBuffer();for(int j=0;j<p.length;j++)if(p[j].trim().length()>0){if(b.length()>0)b.append('|');b.append(p[j].trim());}r.ricevi(i,b.toString());}});
            else if(i==Campo.CONTO)conto(u,a,c,r);
            else if(i==Campo.LEGATO){Vector v=new Vector();for(int j=0;j<u.mem.voci.size();j++){Voce x=(Voce)u.mem.voci.elementAt(j);if(x.tipo==Voce.APP&&x.sotto.equals("gestionale")&&!x.titolo.equals(a.nome))v.addElement(x.titolo);}if(v.size()==0){u.avvisa("Serve un altro gestionale da collegare: crealo prima.");return;}final String[] m=new String[v.size()];v.copyInto(m);u.apri(new Scegli("Quale app?",m,null,-1){void fatto(int j){r.ricevi(i,m[j]);}});}
            else r.ricevi(i,"");
        }});
    }
    private static void conto(final Ui u,final Raccolta a,final int c,final Ricevi r){
        operando(u,a,c,"Primo valore",new Ricevi(){public void ricevi(int z,final String x){
            final String[] o={"+","-","*","/"};u.apri(new Scegli("Che conto?",new String[]{"+  più","-  meno","×  per","÷  diviso"},null,-1){void fatto(final int i){
                operando(u,a,c,"Secondo valore",new Ricevi(){public void ricevi(int z,String y){String un=unita(a,x);if(un.length()==0||i>1&&unita(a,y).equals("€"))un=unita(a,y);r.ricevi(Campo.CONTO,T.u(T.u(x,"|",o[i]),"|",y,T.u("|",un)));}});
            }});
        }});
    }
    private static String unita(Raccolta a,String s){return s.startsWith("#")?a.campo(Integer.parseInt(s.substring(1))).unita():"";}
    private static void operando(final Ui u,final Raccolta a,int c,String titolo,final Ricevi r){
        final Vector v=new Vector();Vector n=new Vector();for(int i=0;i<a.campi.size();i++){Campo k=a.campo(i);if(!k.numero()||i==c||dipende(a,i,c,0))continue;v.addElement(T.u("#",T.n(i)));n.addElement(k.nome);}
        if(v.size()==0){u.avvisa("Prima aggiungi almeno un campo di tipo Numero.");return;}n.addElement("Un numero fisso");String[] m=new String[n.size()];n.copyInto(m);
        u.apri(new Scegli(titolo,m,null,-1){void fatto(int i){if(i<v.size()){r.ricevi(0,(String)v.elementAt(i));return;}u.apri(new Cifre("Numero fisso","",""){void fatto(double x){if(x!=x)u.avvisa("Scrivi un numero.");else r.ricevi(0,Double.toString(x));}});}});
    }
    /** Il conto i usa, anche alla lontana, il campo c? */
    private static boolean dipende(Raccolta a,int i,int c,int giri){
        if(c<0||giri>Raccolta.MAX||a.campo(i).tipo!=Campo.CONTO)return false;String[] p=T.dividi(a.campo(i).extra,'|');
        for(int j=0;j<3&&j<p.length;j+=2)if(p[j].startsWith("#")){int k=App.intero(new String[]{p[j].substring(1)},0,-1);if(k==c||k>=0&&k<a.campi.size()&&dipende(a,k,c,giri+1))return true;}return false;
    }
}
