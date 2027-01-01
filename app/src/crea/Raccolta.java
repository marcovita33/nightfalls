import java.util.*;

/** Un campo di un archivio. extra: unita' di misura, scelte separate da |, conto «#0|*|#2|unita'» oppure nome dell'archivio collegato. */
final class Campo {
    static final int TESTO=0,NUMERO=1,DATA=2,SINO=3,SCELTA=4,CONTO=5,LEGATO=6;
    static final String[] TIPI={"Testo","Numero","Data","Sì o no","Scelta da un elenco","Conto automatico","Voce di un'altra app"};
    static final String[] SPIEGA={"Nomi, note, telefoni","Quantità, soldi, misure: fa i totali","Con il giorno di oggi già pronto","Si cambia con un tocco","Le scelte le decidi tu","Per esempio quantità × prezzo","Per esempio il cliente di un ordine"};
    int tipo;String nome,extra;
    Campo(int t,String n,String e){tipo=t;nome=n;extra=e;}
    boolean numero(){return tipo==NUMERO||tipo==CONTO;}
    String unita(){if(tipo==NUMERO)return extra;if(tipo!=CONTO)return "";String[] a=T.dividi(extra,'|');return a.length>3?a[3]:"";}
}
/** Gestionale: campi scelti da chi lo crea, voci, ricerca, ordine e totali. Le voci sono String[] con i valori grezzi: numeri con il punto, date aaaammgg, sì=1. */
final class Raccolta extends App {
    static final int MAX=16;
    final Vector campi=new Vector(),righe=new Vector();
    /** -1: ultime aggiunte in alto; altrimenti campo*2, piu' 1 se al contrario. */
    int ordine=-1;
    String tipo(){return "gestionale";}
    Campo campo(int i){return (Campo)campi.elementAt(i);}
    String[] riga(int i){return (String[])righe.elementAt(i);}
    String[] nuova(){String[] r=new String[campi.size()];for(int i=0;i<r.length;i++)r[i]=campo(i).tipo==Campo.DATA?T.n(Scorta.oggi(System.currentTimeMillis())):"";return r;}
    void corpo(StringBuffer b,boolean dati){
        riga(b,new String[]{"ordine",T.n(ordine)});for(int i=0;i<campi.size();i++){Campo c=campo(i);riga(b,new String[]{"campo",T.n(c.tipo),c.nome,c.extra});}
        for(int i=0;dati&&i<righe.size();i++){String[] r=riga(i),a=new String[r.length+1];a[0]="voce";System.arraycopy(r,0,a,1,r.length);riga(b,a);}
    }
    void leggi(String[] a){
        if(a[0].equals("ordine"))ordine=intero(a,1,-1);
        else if(a[0].equals("campo")){int t=intero(a,1,0);if(campi.size()<MAX)campi.addElement(new Campo(t<0||t>6?0:t,pezzo(a,2),pezzo(a,3)));}
        else if(a[0].equals("voce")){String[] r=new String[campi.size()];for(int i=0;i<r.length;i++)r[i]=pezzo(a,i+1);righe.addElement(r);}
    }
    void fine(){if(campi.size()==0)campi.addElement(new Campo(Campo.TESTO,"Nome",""));if(ordine>=campi.size()*2)ordine=-1;}
    // ---- valori
    double numero(String[] r,int c){return numero(r,c,0);}
    private double numero(String[] r,int c,int giri){
        Campo k=campo(c);
        if(k.tipo==Campo.NUMERO){if(r[c].length()==0)return Double.NaN;try{return Double.parseDouble(r[c]);}catch(NumberFormatException e){return Double.NaN;}}
        if(k.tipo!=Campo.CONTO||giri>MAX)return Double.NaN;
        String[] a=T.dividi(k.extra,'|');if(a.length<3)return Double.NaN;double x=pezzo(r,a[0],giri),y=pezzo(r,a[2],giri);char o=a[1].length()>0?a[1].charAt(0):'+';
        // In somme e differenze quello che manca vale zero, nei prodotti il risultato non si conosce.
        if(o=='+'||o=='-'){if(x!=x&&y!=y)return Double.NaN;if(x!=x)x=0;if(y!=y)y=0;return o=='+'?x+y:x-y;}
        double z=o=='*'?x*y:y==0?Double.NaN:x/y;return z;
    }
    private double pezzo(String[] r,String s,int giri){
        try{if(s.startsWith("#")){int i=Integer.parseInt(s.substring(1));return i<campi.size()?numero(r,i,giri+1):Double.NaN;}return Double.parseDouble(s);}catch(NumberFormatException e){return Double.NaN;}
    }
    static String mostra(double v,String unita){
        if(v!=v||Double.isInfinite(v))return "";boolean euro=unita.equals("€");double p=euro?100:1000,a=Math.floor(Math.abs(v)*p+.5+1e-9)/p;String s=Calc.mostra(v<0?-a:a);
        if(euro&&s.indexOf(',')>0&&s.length()-s.indexOf(',')==2)s=T.u(s,"0");return unita.length()==0?s:T.u(s," ",unita);
    }
    String mostra(String[] r,int c){
        Campo k=campo(c);if(k.numero())return mostra(numero(r,c),k.unita());String s=r[c];
        if(k.tipo==Campo.DATA)return s.length()==8?Scorta.mostra(App.intero(new String[]{s},0,0)):"";if(k.tipo==Campo.SINO)return s.equals("1")?"Sì":"No";return s;
    }
    String titolo(String[] r){for(int i=0;i<campi.size();i++){String s=mostra(r,i);if(s.length()>0&&campo(i).tipo!=Campo.SINO)return s.replace('\n',' ');}return "Senza nome";}
    /** Il numero da mostrare a destra nell'elenco: l'ultimo conto, altrimenti il primo numero. */
    int destra(){int d=-1;for(int i=1;i<campi.size();i++){int t=campo(i).tipo;if(t==Campo.CONTO)d=i;else if(t==Campo.NUMERO&&d<0)d=i;}return d;}
    String sotto(String[] r){
        StringBuffer b=new StringBuffer();int d=destra(),n=0;
        for(int i=1;i<campi.size()&&n<3;i++){if(i==d)continue;Campo k=campo(i);String s=k.tipo==Campo.SINO?r[i].equals("1")?k.nome:"":mostra(r,i);if(s.length()==0)continue;if(n++>0)b.append(", ");b.append(s.replace('\n',' '));}
        return b.toString();
    }
    // ---- ricerca, ordine, totali
    boolean trova(String[] r,String q){
        if(q.length()==0)return true;StringBuffer b=new StringBuffer();for(int i=0;i<campi.size();i++)b.append(mostra(r,i)).append(' ');String s=T.piega(b.toString());String[] p=T.dividi(T.piega(q),' ');
        for(int i=0;i<p.length;i++)if(p[i].length()>0&&s.indexOf(p[i])<0)return false;return true;
    }
    /** Voci che contengono le parole cercate e, se campo>=0, con quel valore mostrato. */
    Vector scegli(String q,int campo,String valore){
        Vector v=new Vector();for(int i=righe.size()-1;i>=0;i--){String[] r=riga(i);if((campo<0||mostra(r,campo).equals(valore))&&trova(r,q))v.addElement(r);}
        if(ordine>=0){int c=ordine/2;Object[] a=new Object[v.size()];v.copyInto(a);String[] t=new String[a.length];double[] d=new double[a.length];boolean n=campo(c).numero();
            for(int i=0;i<a.length;i++){String[] r=(String[])a[i];if(n)d[i]=numero(r,c);else t[i]=T.piega(campo(c).tipo==Campo.DATA?r[c]:mostra(r,c));}
            int[] p=new int[a.length],q2=new int[a.length];for(int i=0;i<p.length;i++)p[i]=i;fondi(p,q2,0,p.length,n?d:null,t,ordine%2==1);for(int i=0;i<p.length;i++)v.setElementAt(a[p[i]],i);}
        return v;
    }
    private static boolean dopo(int a,int b,double[] d,String[] t,boolean giu){
        // I valori mancanti stanno sempre in fondo.
        if(d!=null){boolean x=d[a]!=d[a],y=d[b]!=d[b];if(x||y)return x&&!y;return giu?d[a]<d[b]:d[a]>d[b];}
        boolean x=t[a].length()==0,y=t[b].length()==0;if(x||y)return x&&!y;int k=t[a].compareTo(t[b]);return giu?k<0:k>0;
    }
    private static void fondi(int[] p,int[] q,int a,int b,double[] d,String[] t,boolean giu){
        if(b-a<2)return;int m=(a+b)/2;fondi(p,q,a,m,d,t,giu);fondi(p,q,m,b,d,t,giu);int i=a,j=m,k=a;while(i<m||j<b)q[k++]=j>=b||i<m&&!dopo(p[i],p[j],d,t,giu)?p[i++]:p[j++];System.arraycopy(q,a,p,a,b-a);
    }
    /** quante, somma, minimo, massimo dei valori presenti. */
    double[] somma(Vector v,int c){double[] s={0,0,Double.NaN,Double.NaN};for(int i=0;i<v.size();i++){double x=numero((String[])v.elementAt(i),c);if(x!=x)continue;s[0]++;s[1]+=x;if(!(s[2]<=x))s[2]=x;if(!(s[3]>=x))s[3]=x;}return s;}
    /** Valori diversi di un campo, con le voci di ognuno; le date vanno per mese. */
    Vector gruppi(Vector v,int c){
        Vector g=new Vector();Hashtable h=new Hashtable();boolean data=campo(c).tipo==Campo.DATA;
        for(int i=0;i<v.size();i++){String[] r=(String[])v.elementAt(i);String k=data?r[c].length()==8?T.u(T.MESI[Math.max(0,Math.min(11,Integer.parseInt(r[c].substring(4,6))-1))]," ",r[c].substring(0,4)):"":mostra(r,c);if(k.length()==0)k="Non indicato";Object[] o=(Object[])h.get(k);if(o==null){o=new Object[]{k,new Vector(),data?r[c]:""};h.put(k,o);g.addElement(o);}((Vector)o[1]).addElement(r);}
        if(data)T.ordina(g,new Confronto(){public boolean prima(Object a,Object b){return ((String)((Object[])a)[2]).compareTo((String)((Object[])b)[2])>0;}});
        else T.ordina(g,new Confronto(){public boolean prima(Object a,Object b){return ((Vector)((Object[])a)[1]).size()>((Vector)((Object[])b)[1]).size();}});
        return g;
    }
    // ---- struttura
    /** null se si puo' togliere, altrimenti perche' no. */
    String usato(int c){for(int i=0;i<campi.size();i++){if(campo(i).tipo!=Campo.CONTO)continue;String[] a=T.dividi(campo(i).extra,'|');String k=T.u("#",T.n(c));if(a[0].equals(k)||a.length>2&&a[2].equals(k))return campo(i).nome;}return null;}
    void aggiungi(Campo k){campi.addElement(k);for(int i=0;i<righe.size();i++){String[] r=riga(i),n=new String[r.length+1];System.arraycopy(r,0,n,0,r.length);n[r.length]="";righe.setElementAt(n,i);}}
    void togli(int c){
        campi.removeElementAt(c);for(int i=0;i<righe.size();i++){String[] r=riga(i),n=new String[r.length-1];System.arraycopy(r,0,n,0,c);System.arraycopy(r,c+1,n,c,n.length-c);righe.setElementAt(n,i);}
        int[] m=new int[campi.size()+1];for(int i=0;i<m.length;i++)m[i]=i>c?i-1:i;rimappa(m);if(ordine>=0&&ordine/2==c)ordine=-1;else if(ordine/2>c)ordine-=2;
    }
    /** Sposta un campo in su di un posto. */
    void sali(int c){
        if(c<1)return;Object o=campi.elementAt(c);campi.setElementAt(campi.elementAt(c-1),c);campi.setElementAt(o,c-1);for(int i=0;i<righe.size();i++){String[] r=riga(i);String s=r[c];r[c]=r[c-1];r[c-1]=s;}
        int[] m=new int[campi.size()];for(int i=0;i<m.length;i++)m[i]=i==c?c-1:i==c-1?c:i;rimappa(m);if(ordine>=0)ordine=m[ordine/2]*2+ordine%2;
    }
    /** Tiene le voci di prima: i campi si riconoscono dal nome, quelli che qui non ci sono piu' vanno in fondo. */
    void eredita(Raccolta p){
        righe.removeAllElements();int[] m=new int[p.campi.size()];boolean[] preso=new boolean[campi.size()];int[] tipi=new int[m.length];
        for(int i=0;i<m.length;i++){m[i]=-1;for(int j=0;j<preso.length&&m[i]<0;j++)if(!preso[j]&&campo(j).nome.equals(p.campo(i).nome)){m[i]=j;preso[j]=true;}
            if(m[i]<0&&p.campo(i).tipo!=Campo.CONTO){m[i]=campi.size();campi.addElement(new Campo(p.campo(i).tipo,p.campo(i).nome,p.campo(i).extra));}if(m[i]>=0)tipi[i]=campo(m[i]).tipo;}
        for(int i=0;i<m.length;i++)if(m[i]>=0&&tipi[i]!=p.campo(i).tipo)p.cambia(i,tipi[i],campo(m[i]).extra);
        for(int j=0;j<p.righe.size();j++){String[] r=new String[campi.size()],v=p.riga(j);for(int i=0;i<r.length;i++)r[i]="";for(int i=0;i<m.length;i++)if(m[i]>=0)r[m[i]]=v[i];righe.addElement(r);}
    }
    private void rimappa(int[] m){
        for(int i=0;i<campi.size();i++){Campo k=campo(i);if(k.tipo!=Campo.CONTO)continue;String[] a=T.dividi(k.extra,'|');if(a.length<3)continue;for(int j=0;j<3;j+=2)if(a[j].startsWith("#")){int n=intero(new String[]{a[j].substring(1)},0,0);if(n<m.length)a[j]=T.u("#",T.n(m[n]));}
            k.extra=T.u(T.u(a[0],"|",a[1]),"|",a[2],T.u("|",a.length>3?a[3]:""));}
    }
    /** Cambia tipo a un campo, salvando i valori che hanno ancora senso. */
    void cambia(int c,int tipo,String extra){
        Campo k=campo(c);int prima=k.tipo;if(prima!=tipo)for(int i=0;i<righe.size();i++){String[] r=riga(i);String s=mostra(r,c),n="";
            if(tipo==Campo.TESTO||tipo==Campo.SCELTA||tipo==Campo.LEGATO)n=s;else if(tipo==Campo.NUMERO){if(prima==Campo.CONTO){double x=numero(r,c);n=x==x?Double.toString(x):"";}else{double x=valore(s);n=x==x?Double.toString(x):"";}}else if(tipo==Campo.SINO)n=T.piega(s).startsWith("si")?"1":"";
            r=(String[])riga(i);nuovi.addElement(new Object[]{r,n});}
        for(int i=0;i<nuovi.size();i++){Object[] o=(Object[])nuovi.elementAt(i);((String[])o[0])[c]=(String)o[1];}nuovi.removeAllElements();k.tipo=tipo;k.extra=extra;
    }
    private final Vector nuovi=new Vector();
    /** «12», «-3,5» o un conto come «12+5». */
    static double valore(String s){s=s.trim();if(s.length()==0)return Double.NaN;double v=Calc.conto(s);return Double.isInfinite(v)?Double.NaN:v;}
    /** Per Excel e simili: punto e virgola, virgola decimale, testo fra virgolette. */
    String csv(){
        StringBuffer b=new StringBuffer("\uFEFF");for(int i=0;i<campi.size();i++){if(i>0)b.append(';');cella(b,campo(i).unita().length()>0?T.u(campo(i).nome," (",campo(i).unita(),")"):campo(i).nome);}b.append("\r\n");
        for(int j=0;j<righe.size();j++){String[] r=riga(j);for(int i=0;i<campi.size();i++){if(i>0)b.append(';');if(campo(i).numero()){double x=numero(r,i);if(x==x)b.append(piatto(mostra(x,"")));}else cella(b,mostra(r,i));}b.append("\r\n");}
        return b.toString();
    }
    private static String piatto(String s){StringBuffer b=new StringBuffer();for(int i=0;i<s.length();i++)if(s.charAt(i)!='.')b.append(s.charAt(i));return b.toString();}
    private static void cella(StringBuffer b,String s){b.append('"');for(int i=0;i<s.length();i++){char c=s.charAt(i);if(c=='"')b.append('"');b.append(c);}b.append('"');}
    // ---- «Clienti: nome, telefono, debito, pagato»
    private static final String[] EURO={"prezzo","costo","importo","spesa","debito","credito","euro","incasso","paga","guadagno","entrata","uscita","saldo","stipendio","acconto","soldi","tariffa"};
    private static final String[] DATE={"data","giorno","scadenza","nascita","nato","consegna","inizio","fine","arrivo","partenza"};
    private static final String[] SI={"pagato","pagata","fatto","fatta","consegnato","consegnata","pronto","pronta","finito","finita","restituito","restituita","attivo","attiva","disponibile","presente","urgente","venduto","venduta","riparato","riparata","vaccinato","vaccinata","chiuso","chiusa","spedito","spedita","pieno","piena","rotto","rotta","letto","letta"};
    private static final String[][] NUM={{"quantita",""},{"pezzi",""},{"litri","litri"},{"peso","kg"},{"chili","kg"},{"kg","kg"},{"km","km"},{"chilometri","km"},{"ore","ore"},{"minuti","min"},{"eta","anni"},{"metri","m"},{"altezza","cm"},{"temperatura","°C"},{"punti",""},{"voto",""},{"numero",""}};
    /** Da soli non dicono di chi o di che cosa si parla: davanti serve un nome. */
    private static final String[] CONTORNO={"telefono","cellulare","indirizzo","note","nota","dove","via","citta","email","mail","telefoni"};
    private static final String[] VIA={"voglio","vorrei","fammi","crea","creami","un","una","uno","il","lo","la","i","gli","le","gestionale","archivio","elenco","lista","registro","app","tabella","per","di","dei","degli","delle","del","della","mio","miei","mie","mia","gestire","segnare","tenere","conto","tengo"};
    private static boolean fra(String s,String[] a){for(int i=0;i<a.length;i++)if(a[i].equals(s))return true;return false;}
    static Raccolta parole(String s){
        Raccolta a=new Raccolta();s=s.replace('\n',',').trim();int p=s.indexOf(':'),n=1;if(p<0){p=T.piega(s).indexOf(" con ");n=5;}String testa=p<0?s:s.substring(0,p),resto=p<0?"":s.substring(p+n);
        String[] w=T.dividi(testa.trim(),' ');int i=0;while(i<w.length&&fra(apostrofo(T.piega(w[i])),VIA))i++;StringBuffer b=new StringBuffer();for(;i<w.length;i++)if(w[i].length()>0){if(b.length()>0)b.append(' ');b.append(w[i]);}
        a.nome=b.length()==0?"Archivio":maiuscola(b.toString());if(a.nome.length()>30)a.nome=a.nome.substring(0,30).trim();
        Vector v=new Vector();int par=0;StringBuffer q=new StringBuffer();resto=T.u(resto,",");
        for(i=0;i<resto.length();i++){char c=resto.charAt(i);if(c=='(')par++;if(c==')'&&par>0)par--;if(par==0&&(c==','||c==';')){v.addElement(q.toString().trim());q.setLength(0);}else if(par==0&&c==' '&&resto.length()>i+3&&resto.substring(i,i+3).equals(" e ")){v.addElement(q.toString().trim());q.setLength(0);i+=2;}else q.append(c);}
        for(i=0;i<v.size()&&a.campi.size()<MAX;i++){String f=(String)v.elementAt(i);if(f.length()>0)a.campi.addElement(capisci(f));}
        if(a.campi.size()==0){a.campi.addElement(new Campo(Campo.TESTO,"Nome",""));a.campi.addElement(new Campo(Campo.TESTO,"Note",""));}
        else if(a.campo(0).tipo!=Campo.TESTO){int t=-1;for(i=0;i<a.campi.size()&&t<0;i++)if(a.campo(i).tipo==Campo.TESTO)t=i;if(t<0)a.campi.insertElementAt(new Campo(Campo.TESTO,"Nome",""),0);else while(t>0)a.sali(t--);}
        if(a.campi.size()<MAX&&fra(T.dividi(T.piega(a.campo(0).nome),' ')[0],CONTORNO))a.campi.insertElementAt(new Campo(Campo.TESTO,"Nome",""),0);
        // «totale» con quantita' e prezzo diventa un conto
        int qu=-1,pr=-1,to=-1;for(i=0;i<a.campi.size();i++){String k=T.piega(a.campo(i).nome);if(k.startsWith("quantita")||k.startsWith("pezzi"))qu=i;else if(k.startsWith("prezzo")||k.startsWith("costo"))pr=i;else if(k.startsWith("totale"))to=i;}
        if(qu>=0&&pr>=0&&to>=0){a.campo(to).tipo=Campo.CONTO;a.campo(to).extra=T.u(T.u("#",T.n(qu),"|*|#"),T.n(pr),"|€");}
        return a;
    }
    private static String apostrofo(String s){return s.startsWith("l ")||s.startsWith("d ")?s.substring(2):s;}
    static String maiuscola(String s){return s.length()==0?s:T.u(s.substring(0,1).toUpperCase(),s.substring(1));}
    private static Campo capisci(String f){
        int p=f.indexOf('(');if(p>0){String d=f.substring(p+1);if(d.endsWith(")"))d=d.substring(0,d.length()-1);d=d.replace('/',',').replace(';',',').replace('|',',');String[] o=T.dividi(d,',');if(o.length>1){StringBuffer b=new StringBuffer();for(int i=0;i<o.length;i++)if(o[i].trim().length()>0){if(b.length()>0)b.append('|');b.append(maiuscola(o[i].trim()));}return new Campo(Campo.SCELTA,maiuscola(f.substring(0,p).trim()),b.toString());}}
        String n=maiuscola(f.trim());if(n.length()>30)n=n.substring(0,30).trim();String k=T.piega(f.trim()),w=T.dividi(k,' ')[0];
        if(k.indexOf("telefon")>=0||k.indexOf("cellular")>=0||k.indexOf("targa")>=0)return new Campo(Campo.TESTO,n,"");
        if(fra(w,SI))return new Campo(Campo.SINO,n,"");if(fra(w,DATE))return new Campo(Campo.DATA,n,"");if(fra(w,EURO)||w.equals("totale"))return new Campo(Campo.NUMERO,n,"€");
        for(int i=0;i<NUM.length;i++)if(w.equals(NUM[i][0]))return new Campo(Campo.NUMERO,n,NUM[i][1]);return new Campo(Campo.TESTO,n,"");
    }
}
