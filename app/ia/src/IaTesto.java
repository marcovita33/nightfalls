import java.util.Vector;
/** Parole, radici e impronte. train/ia/indici.py fa gli stessi passi: se cambia qui, va cambiato anche la'. */
final class IaTesto {
    private static final String LAT="aaaaaaaceeeeiiiidnooooo ouuuuypsaaaaaaaceeeeiiiidnooooo ouuuuypy";
    static String piega(String s){
        StringBuffer b=new StringBuffer(s.length());
        for(int i=0;i<s.length();i++){char c=s.charAt(i);if(c>='A'&&c<='Z')c+=32;else if(c>=192&&c<256)c=LAT.charAt(c-192);else if(!(c>='a'&&c<='z'||c>='0'&&c<='9'))c=' ';b.append(c);}
        return b.toString();
    }
    /** Sequenze di sole lettere o sole cifre. */
    static String[] parole(String s){
        s=piega(s);Vector v=new Vector();int i=0,n=s.length();
        while(i<n){char c=s.charAt(i);if(c==' '){i++;continue;}boolean d=c<='9';int k=i+1;while(k<n&&s.charAt(k)!=' '&&(s.charAt(k)<='9')==d)k++;v.addElement(s.substring(i,k));i=k;}
        String[] r=new String[v.size()];v.copyInto(r);return r;
    }
    private static final String[] CORTE={"nn","non","nnn","non","xke","perche","xche","perche","xk","perche","perke","perche","ke","che","cmq","comunque","cn","con","sn","sono","tt","tutto","qnd","quando","qnt","quanto","dv","dove","qlc","qualcosa","qlcn","qualcuno","nnt","niente","kosa","cosa","x","per"};
    /** Scioglie le abbreviazioni dei messaggini: senza, «nn respira» perderebbe il «non». Vale solo per le domande. */
    static String[] intere(String[] p){
        for(int i=0;i<p.length;i++)for(int j=0;j<CORTE.length;j+=2)if(p[i].equals(CORTE[j])&&!(j==CORTE.length-2&&(p.length<3||i>0&&p[i-1].charAt(0)<='9'))){p[i]=CORTE[j+1];break;}
        return p;
    }
    static int impronta(String s){return mescola(s.hashCode());}
    static int mescola(int h){h^=h>>>15;h*=0x2c1b3c6d;h^=h>>>12;return h;}
    private static final String[] FINALI={"amente","azione","azioni","amento","amenti","imento","imenti","mente","zione","zioni","atore","atori","atura","trice","trici","ando","endo","ante","anti","ente","enti","ista","iste","isti","iamo","arsi","ersi","irsi","arlo","arla","erlo","erla","ato","ata","ati","ate","ito","ita","iti","ite","uto","uta","uti","ute","are","ere","ire","ava","eva","iva","ano","ono","ore","ori"};
    static String radice(String w){
        int n=w.length();if(n<4||w.charAt(0)<='9')return w;
        for(int i=0;i<FINALI.length;i++){String f=FINALI[i];if(n-f.length()>=4&&w.endsWith(f))return w.substring(0,n-f.length());}
        if(vocale(w.charAt(n-1))){n--;if(n>3&&w.charAt(n-1)=='i')n--;if(n>3&&w.charAt(n-1)=='h')n--;}
        return w.substring(0,n);
    }
    private static boolean vocale(char c){return c=='a'||c=='e'||c=='i'||c=='o'||c=='u';}
    static int radiceImpronta(String w){return impronta(radice(w));}
    private static final String VUOTE=" a ad agli ai al alla alle allo anche ancora avere aveva c ce che chi ci cio cioe co col come con cosa cos cui d da dagli dai dal dalla dalle dallo de degli dei del dell della delle dello di dove dov e ed era erano essere fa fai fare fatto fu gli ha hai hanno ho i il in io l la le lei li lo loro lui m ma me mi mia mio miei mie ne nei nel nella nelle nello noi non nostro o oppure per perche piu poi posso puo puoi pure qual quale quali qualcosa quando quanta quante quanti quanto quell quella quelle quelli quello quest questa queste questi questo s sa sai se sei si sia siamo sono sta stai stanno stata stati stato sto su sua sue sugli sui sul sulla sulle sullo suo suoi t ti tra fra tu tua tuo tuoi un una uno v va vai ve vi voi dimmi dammi parlami parla spiegami spiega raccontami conosci sapere sapresti vorrei voglio vuoi devo dobbiamo chiama chiamano chiamava chiamato significa vuol dire cose cosi tipo circa ovvero mai gia sempre solo molto poco tutto tutti tutte tutta allora adesso ora quindi pero ah eh ok per favore grazie scusa ciao esattamente parole detto ";
    static boolean vuota(String w){return VUOTE.indexOf(new StringBuffer(" ").append(w).append(' ').toString())>=0;}
    static String unisci(String[] p,int a,int b){StringBuffer s=new StringBuffer();for(int i=a;i<b;i++){if(i>a)s.append(' ');s.append(p[i]);}return s.toString();}
}
