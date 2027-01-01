import java.util.*;

/** Una app creata sul telefono. Si salva come testo, una riga per cosa, con i pezzi separati da tabulazioni: lo stesso testo va in Memoria, sulla microSD e via Bluetooth. */
abstract class App {
    static final String INIZIO="NIGHTFALLS-APP";
    Voce v;String nome="",dis=Figure.VUOTA;
    abstract String tipo();
    /** Righe proprie del tipo. Se per e' false si tolgono i dati personali (voci di un archivio, record). */
    abstract void corpo(StringBuffer b,boolean dati);
    abstract void leggi(String[] a);
    void fine(){}
    String scrivi(boolean dati){
        StringBuffer b=new StringBuffer();riga(b,new String[]{INIZIO,"1",tipo()});riga(b,new String[]{"nome",nome});riga(b,new String[]{"figura",dis});corpo(b,dati);riga(b,new String[]{"fine"});return b.toString();
    }
    static void riga(StringBuffer b,String[] a){
        for(int i=0;i<a.length;i++){if(i>0)b.append('\t');String s=a[i];for(int k=0;k<s.length();k++){char c=s.charAt(k);if(c=='\\')b.append("\\\\");else if(c=='\t')b.append("\\t");else if(c=='\n')b.append("\\n");else if(c!='\r')b.append(c);}}
        b.append('\n');
    }
    private static String togli(String s){
        if(s.indexOf('\\')<0)return s;StringBuffer b=new StringBuffer();
        for(int i=0;i<s.length();i++){char c=s.charAt(i);if(c=='\\'&&i+1<s.length()){c=s.charAt(++i);b.append(c=='t'?'\t':c=='n'?'\n':c);}else b.append(c);}
        return b.toString();
    }
    static int intero(String[] a,int i,int d){try{return i<a.length?Integer.parseInt(a[i]):d;}catch(NumberFormatException e){return d;}}
    static String pezzo(String[] a,int i){return i<a.length?a[i]:"";}
    /** Tutte le app scritte in un testo. Un testo che non c'entra da' un elenco vuoto; una app tagliata a meta' si scarta. */
    static Vector tutte(String s){
        Vector v=new Vector();App x=null;int p=0,n=s.length();
        while(p<n){
            int q=s.indexOf('\n',p);if(q<0)q=n;String r=s.substring(p,q);p=q+1;if(r.endsWith("\r"))r=r.substring(0,r.length()-1);if(r.length()==0)continue;
            String[] a=T.dividi(r,'\t');for(int i=0;i<a.length;i++)a[i]=togli(a[i]);
            if(a[0].equals(INIZIO)){String k=pezzo(a,2);x=k.equals("gioco")?(App)new Gioco():k.equals("gestionale")?(App)new Raccolta():null;}
            else if(x==null)continue;
            else if(a[0].equals("nome"))x.nome=pezzo(a,1).trim();
            else if(a[0].equals("figura"))x.dis=Figure.buona(pezzo(a,1));
            else if(a[0].equals("fine")){x.fine();if(x.nome.length()>0)v.addElement(x);x=null;}
            else x.leggi(a);
        }
        return v;
    }
    static App da(Ui u,Voce v){Vector l=tutte(u.mem.testo(v));if(l.size()==0)return null;App a=(App)l.elementAt(0);a.v=v;a.nome=v.titolo;return a;}
    /** Cerca per nome fra quelle salvate. */
    static App cerca(Ui u,String nome){for(int i=0;i<u.mem.voci.size();i++){Voce v=(Voce)u.mem.voci.elementAt(i);if(v.tipo==Voce.APP&&v.titolo.equals(nome))return da(u,v);}return null;}
    boolean salva(Ui u){
        if(v==null)v=new Voce(Voce.APP);v.titolo=nome;v.sotto=tipo();v.data=System.currentTimeMillis();
        String e;try{e=u.mem.salva(v,scrivi(true));}catch(OutOfMemoryError x){e="Troppi dati per la memoria del telefono: non ho salvato.";}
        if(e!=null)u.avvisa(e);return e==null;
    }
    /** Nome di file che va bene ovunque. */
    static String file(String s){String p=T.piega(s);StringBuffer b=new StringBuffer();for(int i=0;i<p.length()&&b.length()<24;i++){char c=p.charAt(i);if(c>='a'&&c<='z'||c>='0'&&c<='9')b.append(i<s.length()&&p.length()==s.length()&&s.charAt(i)<128?s.charAt(i):c);else if(b.length()>0&&b.charAt(b.length()-1)!='-')b.append('-');}while(b.length()>0&&b.charAt(b.length()-1)=='-')b.setLength(b.length()-1);return b.length()==0?"app":b.toString();}
    static String errore(Throwable e){return e instanceof SecurityException?"permesso negato":e instanceof OutOfMemoryError?"memoria piena":e.getMessage()==null?e.toString():e.getMessage();}
    /** «Spese», poi «Spese 2» se il nome e' gia' preso. */
    static String libero(Ui u,String s){
        String r=s;int n=2;boolean c=true;
        while(c){c=false;for(int i=0;i<u.mem.voci.size();i++){Voce v=(Voce)u.mem.voci.elementAt(i);if(v.tipo==Voce.APP&&v.titolo.equals(r)){c=true;r=T.u(s," ",T.n(n++));break;}}}
        return r;
    }
}
