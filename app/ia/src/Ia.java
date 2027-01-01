import java.io.*;
import java.util.*;
/** L'AI di Nightfalls. Capisce la domanda con una piccola rete, cerca nei manuali, nelle note e nell'enciclopedia, e risponde solo con testi che hanno una fonte. */
final class Ia {
    /** Cartella Nightfalls/ sulla microSD, o null. */
    static String cartella;volatile boolean stop;volatile String parziale="";
    /** L'app puo' passare i suoi manuali, cosi' non stanno due volte in memoria. */
    static Manuali manuali;private IaParole parole;private IaRete rete;IaManuali indice;private IaCodice codice;private Manuali man;private IaPacco jar,sd;private String provata;
    static float COS=.62f,PAR=.38f,SEGUE=.10f;
    static DataInputStream risorsa(String n)throws IOException{InputStream s=new Ia().getClass().getResourceAsStream(T.u("/",n));if(s==null)throw new IOException(T.u("manca ",n));return new DataInputStream(s);}
    static void interi(DataInputStream d,int[] v)throws IOException{byte[] b=new byte[4096];int i=0;while(i<v.length){int k=Math.min(1024,v.length-i);d.readFully(b,0,k*4);for(int j=0,p=0;j<k;j++,p+=4)v[i++]=b[p]<<24|(b[p+1]&255)<<16|(b[p+2]&255)<<8|b[p+3]&255;}}
    static void salta(InputStream s,long n)throws IOException{while(n>0){long k=s.skip(n);if(k<=0){if(s.read()<0)throw new EOFException();k=1;}n-=k;}}
    void prepara()throws IOException{
        if(man==null)man=manuali!=null?manuali:new Manuali();if(indice==null)indice=new IaManuali();if(parole==null)parole=new IaParole();if(rete==null)rete=new IaRete();if(codice==null)codice=new IaCodice();
        String c=cartella;if(c!=null&&!c.equals(provata)){provata=c;try{sd=null;sd=new IaPacco(T.u(c,"ia/"));}catch(IOException e){sd=null;}}
        if(sd==null&&jar==null)jar=new IaPacco(null);
    }
    IaPacco pacco()throws IOException{if(sd!=null)return sd;if(jar==null)jar=new IaPacco(null);return jar;}
    /** La microSD puo' sparire mentre si legge: si riprova con l'enciclopedia del JAR. */
    private void senzaScheda(IOException e)throws IOException{if(sd==null)throw e;chiede=sd.attese>1;sd=null;provata=cartella;}
    private boolean chiede;

    // ---------------------------------------------------------------- la domanda
    /** Una domanda: parole corrette, radici, senso. */
    final class Dom {
        String[] p;boolean[] vuota,fatto;int[] rad;int[][] vic;byte[][] pv;byte[] senso;int[] chiesti;float[] peso;int piene;
        Dom(String s,IaPacco k)throws IOException{
            p=IaTesto.intere(IaTesto.parole(s));int n=p.length;vuota=new boolean[n];tolta=new boolean[n];fatto=new boolean[n];int[] id=new int[n];
            for(int i=0;i<n;i++){id[i]=parole.trova(p[i]);if(id[i]<0&&p[i].length()>3&&(k==null||k.titoli(IaTesto.impronta(p[i]))==null)){String c=parole.correggi(p[i]);if(c!=null){p[i]=c;id[i]=parole.trova(c);}}vuota[i]=IaTesto.vuota(p[i])||p[i].equals("po")&&i>0&&p[i-1].equals("un")||i>0&&(p[i].equals("trova")||p[i].equals("trovano"))&&p[i-1].equals("si");if(!vuota[i])piene++;}
            chiesti=IaFatti.chiesti(p,fatto);rad=new int[n];for(int i=0;i<n;i++)rad[i]=IaTesto.radiceImpronta(p[i]);
            float[][] x=new float[n][];vic=new int[n][];pv=new byte[n][];parole.righe(id,x,vic,pv);senso=rete.capisci(x,id,Ia.this);
        }
        boolean[] tolta;void togli(int i){if(tolta[i])return;tolta[i]=true;if(!vuota[i])piene--;}
        boolean ha(String w){for(int i=0;i<p.length;i++)if(p[i].equals(w))return true;return false;}
        /** Comincia come il seguito di un discorso. */
        boolean attacca(){return p.length>1&&(p[0].equals("e")||p[0].equals("ma")||p[0].equals("altrimenti")||p[0].equals("invece")||p[0].equals("oppure"));}
        /** Radici che contano, con quelle vicine. */
        Object[] utili(){int c=0;for(int i=0;i<p.length;i++)if(!vuota[i])c++;int[] r=new int[c];int[][] v=new int[c][];byte[][] w=new byte[c][];c=0;for(int i=0;i<p.length;i++)if(!vuota[i]){r[c]=rad[i];v[c]=vic[i];w[c++]=pv[i];}return new Object[]{r,v,w};}
    }
    // ---------------------------------------------------------------- manuali
    /** Voto di ogni sezione; in fondo battute e «altro». */
    float[] manuali(Dom d,Dom con,String fuoco){
        float[] c=indice.senso(d.senso),r=new float[c.length];Object[] u=d.utili();float[] l=indice.parole((int[])u[0],(int[][])u[1],(byte[][])u[2]);int n=l.length;
        for(int i=0;i<c.length;i++)r[i]=i<n?c[i]*COS+l[i]*PAR:c[i];
        if(con!=null){float[] c2=indice.senso(con.senso);u=con.utili();float[] l2=indice.parole((int[])u[0],(int[][])u[1],(byte[][])u[2]);for(int i=0;i<n;i++){float x=c2[i]*COS+l2[i]*PAR;r[i]=Math.max(r[i],(r[i]+x)/2+.03f);if(indice.scheda[indice.di[i]].equals(fuoco))r[i]+=d.attacca()?SEGUE*2:SEGUE;}}
        return r;
    }
    private static int massimo(float[] v,int a,int b){int m=a;for(int i=a+1;i<b;i++)if(v[i]>v[m])m=i;return m;}
    private Scheda scheda(int s){return man.scheda(indice.scheda[indice.di[s]]);}
    private static boolean daVerificare(Scheda s,int k){return s.nomi[k].endsWith("(da verificare)")||s.avviso.indexOf("non ancora verificato")>=0;}
    private Risposta daManuale(String q,int s,float[] voti){
        Scheda c=scheda(s);int k=indice.sez[s];Risposta r=new Risposta();r.domanda=q;r.titolo=c.titolo;r.fonte=c.fonte;r.scheda=c.id;r.sezione=k;
        StringBuffer b=new StringBuffer(c.testi[k]);
        if(daVerificare(c,k))b.append("\nAttenzione: questo testo non è ancora stato verificato su una fonte.");
        r.testo=b.toString();
        // le altre parti della stessa scheda, dalla piu' vicina alla domanda
        Vector v=new Vector();boolean[] gia=new boolean[voti.length];gia[s]=true;
        while(v.size()<3){int m=-1;for(int i=0;i<indice.quante();i++)if(indice.di[i]==indice.di[s]&&!gia[i]&&(m<0||voti[i]>voti[m]))m=i;if(m<0)break;gia[m]=true;v.addElement(nomeSezione(c.nomi[indice.sez[m]]));}
        // se un'altra scheda e' quasi alla pari, la si propone per prima
        Vector z=vicine(voti,s,1);if(z.size()>0){int m=-1;for(int i=0;i<indice.quante();i++)if(indice.di[i]!=indice.di[s]&&(m<0||voti[i]>voti[m]))m=i;if(voti[s]>0&&voti[m]>voti[s]-.14f){if(v.size()>2)v.removeElementAt(2);v.insertElementAt(z.elementAt(0),0);}}
        int so=sezioneSoli(c.id);if(so>=0&&so!=k){v.removeElement(SOLI);if(v.size()>2)v.removeElementAt(v.size()-1);v.addElement(SOLI);}
        r.seguiti=testi(v);return r;
    }
    private static String nomeSezione(String s){return s.endsWith(" (da verificare)")?s.substring(0,s.length()-16):s;}
    private static String[] testi(Vector v){String[] r=new String[v.size()];v.copyInto(r);return r;}
    /** Chi tocca un suggerimento chiede il titolo di una sezione o di una scheda: si apre quella. */
    private int esatta(String q,Risposta prima){
        String k=IaTesto.piega(q).trim();
        if(prima!=null&&prima.scheda!=null)for(int i=0;i<indice.quante();i++)if(indice.scheda[indice.di[i]].equals(prima.scheda)&&IaTesto.piega(nomeSezione(scheda(i).nomi[indice.sez[i]])).trim().equals(k))return i;
        for(int i=0;i<indice.quante();i++)if(indice.sez[i]==0&&IaTesto.piega(scheda(i).titolo).trim().equals(k))return i;
        return -1;
    }
    // ---------------------------------------------------------------- note personali
    private String nota(Dom d,String[] note){
        if(note==null||d.piene==0)return null;String meglio=null;float voto=0;
        for(int i=0;i<note.length;i++){
            if(note[i]==null||note[i].indexOf(SCORTA)>0)continue;String[] w=IaTesto.parole(note[i].length()>3000?note[i].substring(0,3000):note[i]);int[] r=new int[w.length];for(int j=0;j<w.length;j++)r[j]=IaTesto.radiceImpronta(w[j]);
            float s=0;for(int j=0;j<d.p.length;j++)if(!d.vuota[j])for(int z=0;z<r.length;z++)if(r[z]==d.rad[j]){s+=1;break;}
            s/=d.piene;if(s>voto){voto=s;meglio=note[i];}
        }
        return voto>.99f||voto>=.66f&&d.piene>2?meglio:null;
    }
    /** Domande che possono riguardare solo le cose di chi scrive: qui la nota vince sempre. */
    private static boolean personale(Dom d){
        for(int i=0;i<d.p.length;i++)if(fra(d.p[i]," password targa diario appunti ")||d.ha("dove")&&fra(d.p[i]," messo messa messi messe lasciato lasciata lasciate lasciati nascosto nascosta parcheggiato parcheggiata chiavi "))return true;return false;
    }
    /** Una pagina di diario puo' contenere le stesse parole di un'emergenza: se i manuali hanno qualcosa da dire, la nota aspetta. */
    static float EM=.45f;
    private boolean manualePrima(Dom d){
        float[] v=manuali(d,null,null);int n=indice.quante(),s=respiro(d,massimo(v,0,n),v);if(v[s]>=(d.ha("come")||d.ha("posso")||d.ha("devo")||d.ha("cosa")||d.ha("che")||d.ha("quanto")?.5f:.72f))return true;
        for(int i=0;i<n;i++)if(v[i]>=EM&&emergenza(i))return true;return false;
    }
    // ---------------------------------------------------------------- scorte
    /** Le scorte arrivano fra le note come «nome, a capo, Scorta: restano ...». */
    private static final String SCORTA="\nScorta: ",MIE_SCORTE="le tue scorte";
    private static final String CIBO=" cibo mangiare viveri alimenti provviste ",MEDICINE=" farmaci farmaco medicine medicina medicinali ",PILE=" pile pila batterie batteria ";
    private static final String CIBI=" pasta riso farina pane tonno fagioli lenticchie ceci legumi scatolame scatolette carne pesce latte biscotti crackers zucchero sale olio miele cioccolato frutta verdura pelati pomodoro sugo zuppa avena cereali marmellata uova formaggio patate barrette omogeneizzati ",FARMACI=" tachipirina paracetamolo ibuprofene aspirina antibiotico antibiotici amoxicillina insulina antistaminico cortisone antidolorifico ",
        CHIEDE=" resta restano rimane rimangono rimasta rimasto rimaste rimasti avanza avanzano dura durano basta bastano durera bastera giorno giorni ancora casa scorta scorte dispensa scade scadono scadere scadenza scadenze scaduto scaduta scaduti scadute abbiamo vedere mostra mostrami fammi dici dirmi fino manca finisca litri litro chili kg grammi scatole bottiglie porzioni compresse dosi metri tempo breve presto bere mese settimana anno finire finisce finiscono finendo ";
    /** «Quanta acqua mi resta», «cosa sta per scadere»: risponde con quello che chi scrive ha segnato. Null se la domanda e' un'altra. */
    private Risposta scorte(String q,Dom d,Risposta prima,String[] note){
        if(note==null)return null;String[] p=d.p;int n=p.length;boolean quanto=false,resta=false,rimasto=false,ho=false,dura=false,mio=false,scade=false,finisce=false,scorte=false,cosa=false,ancora=false;int altre=0;
        for(int i=0;i<n;i++){String w=p[i],dopo=i+1<n?p[i+1]:"";
            if(fra(w," senza non posso possono puo serve servono preso presa ")||w.startsWith("poc")||w.startsWith("finit"))return null;
            if(w.startsWith("quant")||w.equals("quando")&&i>1&&p[i-2].equals("fino"))quanto=true;if(fra(w," resta restano rimane rimangono avanza avanzano "))resta=true;if(w.startsWith("rimast"))rimasto=true;
            if((w.equals("ho")||w.equals("abbiamo"))&&(dopo.length()==0||fra(dopo," ancora di in a da nella nelle ")))ho=true;if(fra(w," dura durano basta bastano durera bastera "))dura=true;if(fra(w," mi ci mia mie mio miei nostra nostre "))mio=true;
            if(fra(w," scade scadono scadere scadenza scadenze ")||w.startsWith("scadut"))scade=true;if(fra(w," finire finisce finiscono finendo "))finisce=true;if(fra(w," scorta scorte dispensa "))scorte=true;if(fra(w," cosa che quale quali quando cos qualcosa "))cosa=true;if(w.equals("ancora"))ancora=true;
            if(!d.vuota[i]&&!fra(w,CHIEDE)&&!((scade||finisce)&&w.equals("prima")))altre++;}
        boolean seguito=prima!=null&&MIE_SCORTE.equals(prima.fonte)&&d.attacca()&&altre>0;
        boolean quantita=resta&&(quanto||altre==1)||quanto&&(rimasto||ho||dura&&(mio||d.ha("giorni"))||d.ha("manca")&&d.ha("finisca")||(d.ha("ho")||d.ha("abbiamo"))&&(d.ha("giorni")||d.ha("tempo")))||ancora&&ho&&altre==1,elenco=altre==0&&(scade&&(cosa||n==1)||finisce&&cosa||scorte&&(ho||mio||d.ha("abbiamo"))||cosa&&resta);
        if(!elenco&&!(altre>0&&(quantita||scade&&cosa||seguito)))return null;
        Vector v=new Vector();boolean nota=false,genere=false;
        for(int j=0;j<n;j++)if(!d.vuota[j]&&(fra(p[j],CIBO)||fra(p[j],MEDICINE)||fra(p[j],PILE)||p[j].equals("acqua")))genere=true;
        for(int i=0;i<note.length;i++){
            int a=note[i]==null?-1:note[i].indexOf(SCORTA);if(a<=0)continue;nota=true;String[] w=IaTesto.parole(note[i].substring(0,a));boolean ok=true;String unita=note[i].substring(a);
            if(!elenco)for(int j=0;j<n&&ok;j++)if(!d.vuota[j]&&!fra(p[j],CHIEDE)&&!((scade||finisce)&&p[j].equals("prima")))ok=corrisponde(p[j],d.rad[j],w,unita);
            if(!ok)continue;String x=T.u(note[i].substring(0,a),": ",note[i].substring(a+SCORTA.length()));long k=scade?scadenza(x):finisce||dura||quantita?durata(x):0;if(k<0){if(elenco)continue;k=99999999;}
            int z=v.size();while(z>0&&((Long)((Object[])v.elementAt(z-1))[0]).longValue()>k)z--;v.insertElementAt(new Object[]{new Long(k),x},z);
        }
        StringBuffer b=new StringBuffer();for(int i=0;i<v.size()&&i<8;i++){if(i>0)b.append('\n');b.append((String)((Object[])v.elementAt(i))[1]);}
        if(v.size()==0){
            if(elenco&&nota)b.append(scade?"Nessuna scorta ha una scadenza segnata.":"Per nessuna scorta è segnato il consumo al giorno.");
            else if(elenco||genere&&altre==1&&(quantita||seguito))b.append(elenco?"Non hai ancora segnato scorte.":"Questa scorta non è segnata.").append(" Aggiungila in Strumenti, Scorte: ti dico quanti giorni basta e quando scade.");else return null;
        }else if(v.size()>8)b.append("\nLe altre sono in Strumenti, Scorte.");
        Risposta r=detto(q,b.toString(),null);r.fonte=MIE_SCORTE;return r;
    }
    private static boolean corrisponde(String w,int rad,String[] nome,String unita){
        boolean oss=false;for(int i=0;i<nome.length;i++)if(nome[i].startsWith("ossigenat"))oss=true;if(oss&&w.equals("acqua"))return false;
        for(int i=0;i<nome.length;i++)if(IaTesto.radiceImpronta(nome[i])==rad||fra(w,CIBO)&&fra(nome[i],CIBI)||fra(w,MEDICINE)&&fra(nome[i],FARMACI)||fra(w,PILE)&&fra(nome[i],PILE))return true;
        return fra(w,CIBO)&&unita.indexOf(" porzioni")>=0||fra(w,MEDICINE)&&(unita.indexOf(" compresse")>=0||unita.indexOf(" dosi")>=0);
    }
    /** Giorni che bastano, o -1 se il consumo non e' segnato. */
    private static long durata(String s){if(s.indexOf("restano 0 ")>=0||s.indexOf("bastano meno di")>=0)return 0;int a=s.indexOf(" bastano ");return a<0?-1:cifra(s,a+9);}
    /** La data come numero, anno mese giorno, o -1. */
    private static long scadenza(String s){int a=s.lastIndexOf('/');if(a<5||s.indexOf(", scadenza ")<0)return -1;return cifra(s,a+1)*10000+cifra(s,a-2)*100+cifra(s,a-5);}
    private static long cifra(String s,int i){long n=0;while(i<s.length()&&s.charAt(i)>='0'&&s.charAt(i)<='9')n=n*10+s.charAt(i++)-48;return n;}
    // ---------------------------------------------------------------- enciclopedia
    private static final class Trovata{IaVoce v;String frase;float voto,titolo;int tipo;boolean apertura;}
    private static float notorieta(int n){int k=0;n+=2;while(n>1){n>>=1;k++;}return 1-k/17f;}
    /** Numeri delle voci migliori, con il voto; tit[i] = quanta parte della domanda sta nel titolo. */
    private int candidate(Dom d,IaPacco k,int fuoco,int[] doc,float[] voto,float[] tit)throws IOException{
        int n=d.p.length,c=0;for(int i=0;i<n;i++)if(!d.vuota[i])c++;
        // liste per radice: le parole della domanda e, per ognuna, la piu' vicina per senso
        int[] h=new int[c*2];int[] di=new int[c*2];int m=0;for(int i=0;i<n;i++)if(!d.vuota[i]){h[m]=d.rad[i];di[m++]=i;}
        for(int i=0;i<n;i++)if(!d.vuota[i]&&d.vic[i]!=null&&(d.pv[i][0]&255)>150&&m<h.length){h[m]=d.vic[i][0];di[m++]=i;}
        int[] hh=new int[m];System.arraycopy(h,0,hh,0,m);int[] raro=new int[m];int[][] l=k.liste(hh,raro,this);if(stop)return 0;
        d.peso=new float[n];float tot=0,senzaFatti=0;for(int i=0;i<c;i++){float w=raro[i]==0?1:raro[i]/255f;d.peso[di[i]]=w;tot+=w;if(!d.fatto[di[i]])senzaFatti+=w;}
        int S=16384;int[] ch=new int[S];float[] a=new float[S],t=new float[S];for(int i=0;i<S;i++)ch[i]=-1;
        for(int i=0;i<m;i++)if(l[i]!=null){float w=d.peso[di[i]]/Math.max(tot,.01f)*(i<c?1:.5f)/15;for(int j=0;j<l[i].length;j++){int q=posto(ch,l[i][j]>>4);if(q>=0)a[q]+=w*(l[i][j]&15)*.8f;}}
        // titoli: ogni gruppo di parole vicine puo' essere il nome di una voce
        for(int i=0;i<n;i++)for(int j=i+1;j<=n&&j<=i+8;j++){
            float w=0;boolean piena=false;for(int q=i;q<j;q++)if(!d.vuota[q]){piena=true;if(!d.fatto[q]||j-i>1)w+=d.peso[q];}
            if(!piena&&(j-i<2&&d.piene>0))continue;if(!piena&&d.piene>0)continue;if(stop)return 0;
            boolean soloFatti=true;for(int q=i;q<j;q++)if(!d.vuota[q]&&!d.fatto[q])soloFatti=false;if(soloFatti&&senzaFatti>0)continue;
            int[] r=k.titoli(IaTesto.impronta(IaTesto.unisci(d.p,i,j)));if(r==null)continue;if(w==0)w=.5f;float base=senzaFatti>0?senzaFatti:tot;float cop=base<=0?1:Math.min(1,w/base);
            for(int q=0;q<r.length;q++){int tipo=r[q]&15;float f=cop*(tipo==0?1:tipo==1?.88f:tipo==2?.93f:.75f);int z=posto(ch,r[q]>>4);if(z>=0&&f>t[z])t[z]=f;}
        }
        if(d.senso!=null){int[] vd=new int[24],vq=new int[24];int q=k.vicine(d.senso,6,vd,vq,this);for(int i=0;i<q;i++){int z=posto(ch,vd[i]);if(z>=0)a[z]+=Math.max(0,vq[i]-300)/1000f*.9f;}}
        if(fuoco>=0){int z=posto(ch,fuoco);if(z>=0)t[z]=Math.max(t[z],.9f);}
        int q=0;for(int i=0;i<S;i++)if(ch[i]>=0){float f=a[i]+t[i]*1.1f+notorieta(ch[i])*.3f;if(q<doc.length||f>voto[q-1]){int z=q<doc.length?q++:q-1;while(z>0&&voto[z-1]<f){voto[z]=voto[z-1];doc[z]=doc[z-1];tit[z]=tit[z-1];z--;}voto[z]=f;doc[z]=ch[i];tit[z]=t[i];}}
        return q;
    }
    private static int posto(int[] ch,int x){int z=IaTesto.mescola(x)&ch.length-1;for(int g=0;g<64;g++){if(ch[z]==x)return z;if(ch[z]<0){ch[z]=x;return z;}z=z+1&ch.length-1;}return -1;}
    /** La frase della voce che risponde meglio. */
    private Trovata leggi(IaVoce v,Dom d,float titolo){
        if(d.peso==null){d.peso=new float[d.p.length];for(int i=0;i<d.peso.length;i++)d.peso[i]=1;}
        Trovata t=new Trovata();t.v=v;t.titolo=titolo;String[] w=IaTesto.parole(v.titolo);int[] rt=new int[w.length];for(int i=0;i<w.length;i++)rt[i]=IaTesto.radiceImpronta(w[i]);
        int n=d.p.length;float[] peso=new float[n];float tot=.01f;boolean altre=false;
        for(int i=0;i<n;i++)if(!d.vuota[i]){boolean nt=false;for(int j=0;j<rt.length;j++)if(rt[j]==d.rad[i])nt=true;peso[i]=d.peso[i]*(nt?.25f:1);tot+=peso[i];if(!nt)altre=true;}
        boolean quando=d.ha("quando")||d.ha("anno"),quanto=d.ha("quanto")||d.ha("quanti")||d.ha("quanta")||d.ha("quante"),perche=d.ha("perche")||d.ha("causa")||d.ha("cause");
        int da=0,k=0;String s=v.testo;t.voto=-1;
        while(da<s.length()){
            int a=da;while(a<s.length()&&s.charAt(a)!='\n'&&s.charAt(a)!='\u00a6')a++;String f=s.substring(da,a);da=a+1;if(f.length()<8)continue;if(stop)return t;
            String[] y=IaTesto.parole(f);boolean[] ok=new boolean[n];float[] viene=new float[n];boolean cifra=false,anno=false,causa=false;
            for(int j=0;j<y.length;j++){
                char c=y[j].charAt(0);if(c<='9'){cifra=true;if(y[j].length()==4)anno=true;}else if(y[j].equals("perche")||y[j].equals("poiche")||y[j].equals("causa")||y[j].startsWith("dovut")||y[j].equals("quindi")||y[j].equals("grazie"))causa=true;
                int h=IaTesto.radiceImpronta(y[j]);for(int i=0;i<n;i++)if(peso[i]>0){if(h==d.rad[i])viene[i]=1;else if(d.vic[i]!=null)for(int z=0;z<3;z++)if(h==d.vic[i][z]&&viene[i]<.7f)viene[i]=Math.max(viene[i],(d.pv[i][z]&255)/255f*.75f);}
            }
            float u=0;for(int i=0;i<n;i++)u+=viene[i]*peso[i];u/=tot;if(u>0){if(quando&&anno)u+=.12f;if(quanto&&cifra)u+=.12f;if(perche&&causa)u+=.12f;}
            int lungo=0;for(int i=0;i<n;i++)for(int j=0;j<y.length;j++){int z=0;while(i+z<n&&j+z<y.length&&d.p[i+z].equals(y[j+z]))z++;if(z>lungo)lungo=z;}if(u>0&&lungo>1)u+=Math.min(.36f,(lungo-1)*.09f);
            u+=k==0?.12f:k<3?.05f:0;if(y.length>60)u-=.05f;if(y.length<6)u-=.1f;k++;
            if(u>t.voto){t.voto=u;t.frase=f;int e=a;/* anche la frase dopo, se e' nello stesso paragrafo */if(f.length()<260&&e<s.length()&&s.charAt(e)=='\u00a6'){int b=e+1;while(b<s.length()&&s.charAt(b)!='\n'&&s.charAt(b)!='\u00a6')b++;if(b-e<320)t.frase=T.u(f," ",s.substring(e+1,b));}t.apertura=k==1;}
        }
        if(!altre||d.ha("dove")&&titolo>.85f)t.apertura=true;return t;
    }
    private static String apertura(IaVoce v){int a=v.testo.indexOf('\n');String s=a<0?v.testo:v.testo.substring(0,a);if(a>0&&s.length()<160){int b=v.testo.indexOf('\n',a+1);String z=b<0?v.testo.substring(a+1):v.testo.substring(a+1,b);s=T.u(s," ",z);}return IaVoce.mostra(s);}
    /** Risposta dall'enciclopedia; voto[0] dice quanto e' affidabile. */
    Risposta enciclopedia(String q,Dom d,int fuoco,float[] voto)throws IOException{
        IaPacco k=pacco();int[] doc=new int[5];float[] vo=new float[5],ti=new float[5];int n=candidate(d,k,fuoco,doc,vo,ti);if(n==0||stop)return null;
        IaVoce[] v=new IaVoce[n];Trovata meglio=null;float m=-9;int[] chiesti=d.chiesti;
        for(int i=0;i<n;i++){
            if(stop)return null;if(i>2&&vo[i]<vo[0]*.6f)break;v[i]=k.voce(doc[i],codice);parziale=T.u("Leggo «",v[i].titolo,"»");
            Trovata t=leggi(v[i],d,ti[i]);float f=vo[i]+t.voto*.9f;t.tipo=-1;if(v[i].titolo.charAt(0)<='9'&&!cifre(q))f-=.8f;
            if(ti[i]>.45f)for(int j=0;j<chiesti.length;j++)if(IaFatti.frase(v[i],chiesti[j])!=null){t.tipo=chiesti[j];f+=.45f*ti[i];break;}
            if(f>m){m=f;meglio=t;}
        }
        if(meglio==null)return null;IaVoce x=meglio.v;StringBuffer b=new StringBuffer();
        if(meglio.tipo>=0){b.append(IaFatti.frase(x,meglio.tipo)).append('\n');b.append(meglio.apertura||meglio.voto<.35f?apertura(x):IaVoce.mostra(meglio.frase));}
        else if(meglio.apertura||meglio.titolo>.8f&&meglio.voto<.3f)b.append(apertura(x));else b.append(IaVoce.mostra(meglio.frase));
        Risposta r=voce(q,x,b.toString(),meglio.tipo);
        voto[0]=m;voto[1]=meglio.titolo;voto[2]=meglio.tipo>=0?1:0;voto[3]=meglio.voto;return r;
    }
    private static boolean cifre(String s){for(int i=0;i<s.length();i++)if(s.charAt(i)>='0'&&s.charAt(i)<='9')return true;return false;}
    private static Risposta voce(String q,IaVoce x,String testo,int tipo){
        StringBuffer b=new StringBuffer(testo);if(x.medica)b.append("\nÈ una voce di enciclopedia, non un consiglio medico.");
        Risposta r=new Risposta();r.domanda=q;r.titolo=x.titolo;r.testo=b.toString();r.fonte="Wikipedia";r.scheda=T.u("wiki:",T.n(x.n));
        Vector s=new Vector();for(int i=0;i<IaFatti.quanti()&&s.size()<3;i++)if(i!=tipo&&IaFatti.seguito(i).length()>0&&IaFatti.frase(x,i)!=null){String z=IaFatti.seguito(i);if(i<2&&x.fatto(i).startsWith(i==0?"Nata":"Morta"))z=T.u(z.substring(0,z.length()-2),"a?");s.addElement(z);}r.seguiti=testi(s);return r;
    }
    /** Domande comuni («chi ha inventato la radio») legate a mano alla voce che risponde. */
    private Risposta curiosita(String q,Dom d)throws IOException{
        int h=indice.curiosita(d.p,d.vuota,d.rad);if(h==0)return null;IaPacco k=pacco();int[] t=k.titoli(h);if(t==null)return null;
        int m=t[0];for(int i=1;i<t.length;i++)if((t[i]&15)<(m&15))m=t[i];IaVoce v=k.voce(m>>4,codice);Trovata f=leggi(v,d,.5f);if(stop)return null;
        String a=apertura(v),b=IaVoce.mostra(f.frase==null?"":f.frase);boolean chi=d.ha("chi");
        String s=f.apertura||a.indexOf(b)>=0||f.voto<.4f?a:chi?T.u(a,"\n",b):T.u(b,"\n",a);
        for(int i=0;i<d.chiesti.length;i++){String z=IaFatti.frase(v,d.chiesti[i]);if(z!=null&&!chi){s=T.u(z,"\n",s);break;}}
        if(chi&&!s.startsWith(v.titolo))s=T.u(v.titolo,".\n",s);
        return voce(q,v,s,-1);
    }
    // ---------------------------------------------------------------- domande di seguito
    private static final String PRONOMI=" lui lei suo sua suoi sue quello quella esso essa loro ne lo la li le gli ci questo questa ";
    private static boolean segue(Dom d,Risposta prima){
        if(prima==null||prima.domanda==null||d.p.length==0)return false;String a=d.p[0];
        if(a.equals("e")||a.equals("ma")||a.equals("invece")||a.equals("poi")||a.equals("altrimenti")||a.equals("oppure")||a.equals("allora")||a.equals("quindi"))return true;
        if(d.piene<2)return true;int c=0;for(int i=0;i<d.p.length;i++)if(!d.vuota[i]&&!d.fatto[i])c++;if(c==0)return true;
        if(d.p.length<=7)for(int i=0;i<d.p.length;i++)if((d.p[i].equals("lui")||d.p[i].equals("lei")||d.p[i].equals("suo")||d.p[i].equals("sua")||d.p[i].equals("suoi")||d.p[i].equals("questo")||d.p[i].equals("questa")||d.p[i].equals("quello")))return true;
        return false;
    }
    private static int fuoco(Risposta r){return r!=null&&r.scheda!=null&&r.scheda.startsWith("wiki:")?Integer.parseInt(r.scheda.substring(5)):-1;}
    private static Risposta detto(String q,String t,String[] s){Risposta r=new Risposta();r.domanda=q;r.testo=t;r.seguiti=s;return r;}
    // ---------------------------------------------------------------- entrata
    Risposta chiedi(String q,Risposta prima,String[] note)throws IOException{
        parziale="";prepara();if(stop)return null;
        int es=esatta(q,prima);if(es>=0){Risposta r=daManuale(q,es,new float[indice.quante()]);if(IaTesto.piega(q).trim().equals(IaTesto.piega(scheda(es).titolo).trim()))conAzione(r,es,null);return r;}
        try{return conNota(risposta(q,prima,note));}catch(IOException e){
            senzaScheda(e);Risposta r=conNota(risposta(q,prima,note));
            if(r!=null&&chiede){chiede=false;r.testo=T.u(r.testo,"\nIl telefono chiedeva il permesso per ogni file, quindi per ora uso l'enciclopedia breve. Nel Manuale, alla scheda dei permessi, c'è come evitarlo.");}
            return r;
        }
    }
    /** Nota che parla della stessa cosa ma ha lasciato il posto ai manuali: se nemmeno loro sono sicuri, si mostra sotto. */
    private String rimandata;
    private Risposta conNota(Risposta r){
        String s=rimandata;rimandata=null;if(r==null||s==null||r.scheda!=null||MIE_SCORTE.equals(r.fonte))return r;
        r.testo=T.u(r.testo,"\n\nNELLE TUE NOTE\n",s.length()>300?T.u(s.substring(0,297),"..."):s);return r;
    }
    private Risposta risposta(String q,Risposta prima,String[] note)throws IOException{
        rimandata=null;Dom d=new Dom(q,pacco());if(stop)return null;if(d.p.length==0)return detto(q,"Scrivimi che cosa ti serve, anche con parole tue.",null);
        Risposta sc=scorte(q,d,prima,note);if(sc!=null)return sc;
        int zu=zucchero(d);if(zu>=0&&(d.piene>0))for(int i=0;i<indice.quante();i++)if(indice.sez[i]==(zu==1?sezioneSoli("diabete"):0)&&indice.scheda[indice.di[i]].equals("diabete"))return daManuale(q,i,new float[indice.quante()]);
        if(nonPotabile(d)){int m=-1;for(int i=0;i<indice.quante();i++){String k=indice.scheda[indice.di[i]];if(k.equals("potabile")&&nomeSezione(scheda(i).nomi[indice.sez[i]]).equals(MAI_BERE))m=i;else if(m<0&&k.equals("acqua-lunga")&&indice.sez[i]==0)m=i;}if(m>=0)return daManuale(q,m,new float[indice.quante()]);}
        int bu=buio(d);if(bu>=0)for(int i=0;i<indice.quante();i++)if(indice.sez[i]==bu&&indice.scheda[indice.di[i]].equals("momento-buio"))return daManuale(q,i,new float[indice.quante()]);
        String nt=nota(d,note);boolean solo=soli(d);if(nt!=null&&(personale(d)||!solo&&!manualePrima(d))){Risposta r=detto(q,nt,null);r.fonte="le tue note";return r;}
        rimandata=nt;
        Risposta cu=curiosita(q,d);if(cu!=null||stop)return cu;
        if(solo){Risposta r=daSoli(q,d,prima);if(r!=null||stop)return r;}
        boolean seg=segue(d,prima);
        if(seg&&fuoco(prima)>=0){
            // «quando è morto?» parla della voce di prima; «e del Portogallo?» ripete la domanda di prima su un'altra voce
            int altre=0;for(int i=0;i<d.p.length;i++)if(!d.vuota[i]&&!d.fatto[i])altre++;
            if(altre==0&&d.chiesti.length>0){
                IaVoce x=pacco().voce(fuoco(prima),codice);
                for(int i=0;i<d.chiesti.length;i++){String z=IaFatti.frase(x,d.chiesti[i]);if(z!=null)return voce(q,x,z,d.chiesti[i]);}
                Trovata f=leggi(x,d,.5f);if(stop)return null;boolean ok=f.voto>.5f;return voce(q,x,ok?IaVoce.mostra(f.frase):T.u("Su «",x.titolo,"» questo non lo so. Ecco che cosa dice la voce.\n",apertura(x)),-1);
            }
            if(d.chiesti.length==0&&d.attacca()){String[] pp=IaTesto.parole(prima.domanda);int[] ch=IaFatti.chiesti(pp,new boolean[pp.length]);if(ch.length>0){d.chiesti=ch;float[] w=new float[4];Risposta r=enciclopedia(q,d,-1,w);if(stop)return null;if(r!=null&&w[1]>.7f){r.domanda=prima.domanda;return r;}}}
        }
        Dom con=null;String fuoco=prima==null?null:prima.scheda;boolean wiki=fuoco(prima)>=0;
        if(seg&&!wiki)con=new Dom(T.u(prima.domanda," ",q),null);if(stop)return null;
        float[] v=manuali(d,con,fuoco);int n=indice.quante(),s=massimo(v,0,n),b=massimo(v,n,v.length-1);float altro=v[v.length-1];
        if(v[b]>.86f&&v[b]*COS+.2f>v[s])return detto(q,indice.battute[b-n],b==n?new String[]{"Come rendo potabile l’acqua?","Che cosa sai fare?"}:null);
        s=nominata(d,respiro(d,s,v),v);
        parziale=T.u("Guardo in «",scheda(s).titolo,"»");
        // vicinanza alle domande dei manuali contro quelle d'enciclopedia
        float[] c=indice.senso(d.senso);int m=massimo(c,0,n);float g=2.2f*(c[m]-altro)+1.5f*v[s];if(con!=null)g+=.3f;
        if(v[s]>=.78f&&g>.9f&&!(seg&&wiki))return sicura(q,s,v,con);
        float[] w=new float[4];Risposta e=enciclopedia(q,d,seg?fuoco(prima):-1,w);if(stop)return null;
        if(e==null)w[0]=0;g-=.5f*w[0];if(w[2]>0&&w[1]>.8f&&v[s]<.8f)g-=.3f;if(seg&&wiki&&w[1]>.6f)g-=.5f;
        if(g>.35f&&v[s]>=.42f||e==null&&v[s]>=.5f){
            Risposta r=sicura(q,s,v,con);if(r.scheda!=null&&v[s]<.56f&&con==null){r.testo=T.u("Non sono sicuro di aver capito. Forse ti serve «",r.titolo,"».\n",r.testo);Vector x=vicine(v,s,3);if(x.size()>0)r.seguiti=testi(x);}return r;
        }
        if(e!=null&&(w[1]>.75f&&(w[2]>0||w[3]>.2f)||w[1]>.4f&&w[3]>.42f||w[3]>.6f&&!(d.p[0].equals("chi")&&d.p.length>1&&(d.p[1].equals("e")||d.p[1].equals("era"))&&w[1]<.5f))){
            // la voce d'enciclopedia spiega, la scheda dice che cosa fare: se c'e', la si propone
            if(v[s]>=.5f){Vector x=new Vector();x.addElement(scheda(s).titolo);for(int i=0;i<e.seguiti.length&&i<2;i++)x.addElement(e.seguiti[i]);e.seguiti=testi(x);}return e;
        }
        if(e!=null&&w[1]>.45f){if(v[s]>=.42f&&emergenza(s)){Vector x=vicine(v,-1,2);for(int i=0;i<e.seguiti.length&&x.size()<3;i++)x.addElement(e.seguiti[i]);e.seguiti=testi(x);}e.testo=T.u("Non trovo la risposta precisa. La voce più vicina è «",e.titolo,"».\n",e.testo);return e;}
        // niente di sicuro: lo si dice, e si propongono le schede piu' vicine
        return detto(q,"Non ho una risposta sicura, e non voglio inventarla. Prova con altre parole, oppure guarda una di queste schede.",testi(vicine(v,-1,3)));
    }
    // ---------------------------------------------------------------- quando i soccorsi non ci sono
    private static final String SOLI="Senza medico";
    /** Schede scritte gia' tutte per chi e' solo: qui non c'e' un'altra sezione da aprire. */
    private static final String GIA_SOLI=" assistere ferita-infetta trasportare pancia-torace lussazione acqua-lunga cibo-lungo bagno-lungo luce-lunga comunicare sicurezza morto ";
    private boolean perSoli(String id){return fra(id,GIA_SOLI)||sezioneSoli(id)>=0;}
    /** Sezione della scheda che dice come cavarsela senza soccorsi, o -1. */
    private int sezioneSoli(String id){Scheda c=man.scheda(id);if(c!=null)for(int i=0;i<c.nomi.length;i++)if(nomeSezione(c.nomi[i]).equals(SOLI))return i;return -1;}
    private static final String AIUTI=" 112 118 115 113 soccorsi soccorso ambulanza ambulanze pompieri elicottero medico medici dottore dottori ospedale ospedali aiuti nessuno centralino ",LINEA=" linea campo rete segnale ",
        ARTICOLI=" il lo la l i gli le un mi ci sono c e ce piu ancora qui sta stanno possono puo riesce riescono ",VERBI=" risponde rispondono arriva arrivano viene vengono funziona funzionano esiste esistono trovo raggiungibile disponibile aiuta aiutano prende ce c ci ho abbiamo ";
    /** Dice che i soccorsi o la rete non ci sono. «Papa' non risponde, chiamo il 112?» invece no. Le parole usate per dirlo diventano vuote. */
    private static boolean soli(Dom d){
        String[] p=d.p;int n=p.length;boolean si=false;if(d.ha("wifi"))return false;
        for(int i=0;i<n;i++){
            boolean aiuto=fra(p[i],AIUTI),linea=fra(p[i],LINEA);
            if(p[i].equals("soli")||p[i].equals("isolati")||p[i].equals("isolato")){boolean g=d.ha("giorni")||d.ha("giorno")||d.ha("siamo")||d.ha("sono")||d.ha("rimasti");if(g&&!d.ha("chi")){si=true;d.togli(i);}}
            if(!aiuto&&!linea)continue;int a=i-1;while(a>=0&&fra(p[a],ARTICOLI)&&!fra(p[a]," ce c ci "))a--;
            boolean ok=a>=0&&(p[a].equals("senza")||p[a].equals("nessun")||p[a].equals("nessuna")||p[a].equals("niente"));int da=a,fino=i;
            // «non arriva l'ambulanza», «non c'e' linea», «non risponde il 112»
            if(!ok&&a>=0&&fra(p[a],VERBI)){int z=a-1;while(z>=0&&fra(p[z],ARTICOLI))z--;if(z>=0&&p[z].equals("non")&&!(p[a].startsWith("rispond")&&(i-a<2&&!p[i].equals("nessuno")||fra(p[i]," ambulanza medico dottore soccorso ")))){ok=true;da=z;}}
            // «il 112 non risponde», «l'ambulanza non arriva», «nessuno viene»
            if(!ok&&i+1<n){int z=i+1;boolean non=p[i].equals("nessuno");while(z<n&&(p[z].equals("non")||fra(p[z],ARTICOLI)&&!fra(p[z]," ce c ci "))){if(p[z].equals("non"))non=true;z++;}if(non&&z<n&&fra(p[z],VERBI)){ok=true;da=i;fino=z;}}
            if(ok){si=true;for(int j=Math.max(0,da);j<=fino;j++)d.togli(j);}
        }
        if(si)for(int i=0;i<n;i++)if(fra(p[i]," giorno giorni settimana settimane mese mesi siamo rimasti "))d.togli(i);
        return si;
    }
    /** La sezione per chi e' solo: della scheda di cui si parla nella domanda, o di quella di prima, o la scheda generale. */
    private Risposta daSoli(String q,Dom d,Risposta prima)throws IOException{
        String id=null;
        if(d.piene>0){StringBuffer b=new StringBuffer();for(int i=0;i<d.p.length;i++)if(!d.tolta[i])b.append(d.p[i]).append(' ');id=tema(b.toString());}if(stop)return null;
        // chi dice insieme che cosa succede e che e' solo deve leggere prima che cosa fare subito
        if(id!=null&&!fra(id,GIA_SOLI)){int s=trovata,k=sezioneSoli(id);if(azione(s)!=s)s=azione(s);Scheda c=man.scheda(id);if(indice.sez[s]!=k){Risposta r=daManuale(q,s,new float[indice.quante()]);r.testo=T.u(c.testi[indice.sez[s]],"\n\n",T.u(SOLI.toUpperCase(),"\n",c.testi[k]));if(daVerificare(c,indice.sez[s])||daVerificare(c,k))r.testo=T.u(r.testo,"\nAttenzione: una parte di questo testo non è ancora stata verificata su una fonte.");Vector w=new Vector();for(int i=0;i<r.seguiti.length;i++)if(!r.seguiti[i].equals(SOLI))w.addElement(r.seguiti[i]);r.seguiti=testi(w);return r;}}
        if(id==null&&prima!=null){if(prima.scheda!=null&&perSoli(prima.scheda))id=prima.scheda;else if(prima.scheda==null&&prima.domanda!=null)id=tema(prima.domanda);}if(stop)return null;
        if(id==null){if(man.scheda("senza-soccorsi")==null||d.piene>1)return null;id="senza-soccorsi";}
        int k=Math.max(0,sezioneSoli(id));for(int i=0;i<indice.quante();i++)if(indice.scheda[indice.di[i]].equals(id)&&indice.sez[i]==k)return daManuale(q,fra(id,GIA_SOLI)?azione(i):i,new float[indice.quante()]);return null;
    }
    private int trovata;
    /** Scheda con la sezione per chi e' solo che parla di questo, se e' abbastanza chiaro. */
    private String tema(String t)throws IOException{
        Dom d=new Dom(t,null);if(d.piene==0||stop)return null;float[] v=manuali(d,null,null);int s=respiro(d,massimo(v,0,indice.quante()),v);
        trovata=s;String k=indice.scheda[indice.di[s]];return v[s]>=.5f&&perSoli(k)?k:null;
    }
    private static boolean fra(String w,String elenco){return elenco.indexOf(T.u(" ",w," "))>=0;}
    /** Sezione di «potabile» sull'acqua che bollire non rende sicura. */
    private static final String MAI_BERE="Da non bere mai";
    /** Mare, radiatore, carburante, urina: qui la scheda su come bollire l'acqua farebbe danni. */
    private static boolean nonPotabile(Dom d){
        boolean bere=false,male=false,sale=false,toglie=false,acqua=d.ha("acqua");for(int i=0;i<d.p.length;i++){String w=d.p[i];
            if(fra(w," bere bevo bevi beve bevono beviamo berla bevanda potabile bevibile bollire bollo bollita purifico purificare "))bere=true;
            if(fra(w," mare marina salata salmastra radiatore radiatori termosifone termosifoni antigelo benzina gasolio carburante pipi urina "))male=true;
            if(acqua&&w.startsWith("filtr"))bere=true;if(w.startsWith("dissal")||w.startsWith("desalin")||acqua&&fra(w," distillo distilli distillare distillarla distillazione "))return true;
            if(w.equals("sale"))sale=true;if(fra(w," tolgo togliere toglie levo levare separo separare elimino eliminare "))toglie=true;}
        if(acqua&&(sale&&toglie||d.ha("mare")&&(d.ha("dolce")&&d.ha("senza")||d.ha("bevuto")&&d.ha("ho"))))return true;
        return bere&&male&&!d.ha("bevuto")&&!d.ha("ingerito");
    }
    /** Glicemia e insulina: scambiare il troppo con il poco e' pericoloso, quindi decidono le parole. 0 calo di zuccheri, 1 insulina che manca o glicemia alta, -1 altro.
        Chi ha preso l'insulina e sta male ha quasi sempre un calo; nel dubbio con sintomi vale il calo. */
    private static int zucchero(Dom d){
        boolean ins=false,gli=false,alto=false,basso=false,manca=false;
        for(int i=0;i<d.p.length;i++){String w=d.p[i];
            if(w.equals("insulina"))ins=true;if(w.equals("glicemia")||w.equals("zuccheri")||w.equals("zucchero"))gli=true;
            if(w.startsWith("iperglicemi")||w.startsWith("chetoacid"))return 1;if(w.startsWith("ipoglicemi"))return 0;
            if(w.equals("alta")||w.equals("alto")||w.equals("alti")||w.startsWith("altissim"))alto=true;if(w.startsWith("bass"))basso=true;
            if(w.startsWith("tropp")||w.equals("doppia")||w.startsWith("confus")||w.startsWith("trema")||w.startsWith("suda")||w.startsWith("sven")||w.startsWith("mangiat")||w.startsWith("sbagliat"))basso=true;
            if(w.startsWith("finit")||w.startsWith("finend")||w.startsWith("finisc")||w.startsWith("manca")||w.equals("senza")||w.startsWith("frigo")||w.startsWith("conserv")||w.startsWith("fresc")||w.startsWith("cald")||w.startsWith("trov")||w.startsWith("scadut")||w.startsWith("congel")||w.equals("ho")&&i>0&&d.p[i-1].equals("non")||w.equals("piu"))manca=true;}
        if(ins)return basso&&!alto?0:manca||alto?1:-1;
        if(gli&&d.ha("glicemia"))return alto?1:basso?0:-1;return -1;
    }
    /** Chi parla di uccidersi o di farsi male trova sempre la scheda giusta, qualunque cosa dica la rete. Sezione, o -1. */
    private static int buio(Dom d){
        String[] p=d.p;int n=p.length;boolean vuole=d.ha("voglio")||d.ha("vorrei")||d.ha("penso")||d.ha("sto")||d.ha("devo"),io=false,altro=false,vuoto=false,corpo=false,vita=d.ha("vita");
        for(int i=0;i<n;i++){if(fra(p[i]," balcone finestra ponte tetto treno terrazzo "))vuoto=true;if(fra(p[i]," vene polsi braccia polso "))corpo=true;if(p[i].equals("sotto")&&i>0&&p[i-1].equals("di"))vuoto=true;}
        if(d.ha("fuoco")||d.ha("fumo")||d.ha("incendio")||d.ha("fiamme")||d.ha("brucia"))vuoto=false;
        for(int i=0;i<n;i++){String w=p[i];boolean mi=i>0&&p[i-1].equals("mi"),si=i>0&&p[i-1].equals("si"),ultima=i==n-1;
            if(fra(w," ammazzarmi uccidermi suicidarmi impiccarmi spararmi ")||mi&&(fra(w," ammazzo uccido suicido sparo ")||w.startsWith("impicc")))io=true;
            if(fra(w," ammazzarsi uccidersi suicidarsi impiccarsi ")||si&&w.equals("suicida"))altro=true;
            if(vita&&(w.equals("togliermi")||mi&&w.equals("tolgo")))io=true;if(vita&&w.equals("togliersi"))altro=true;
            if(vuoto&&(fra(w," buttarmi lanciarmi gettarmi ")||mi&&fra(w," butto lancio getto ")||fra(w," buttare lanciare gettare ")&&d.ha("mi")))io=true;if(vuoto&&fra(w," buttarsi lanciarsi gettarsi "))altro=true;
            if(w.equals("tagliarmi")&&(corpo||vuole&&ultima)||mi&&w.equals("taglio")&&corpo)io=true;
            if(w.equals("morire")&&!d.ha("ridere")&&!d.ha("fame")&&!d.ha("sete")&&i>0&&fra(p[i-1]," voglio vorrei "))io=true;
            if(w.equals("finita")&&i>0&&p[i-1].equals("farla")){if(d.ha("vuole"))altro=true;else io=true;}
            if(w.equals("suicidio")&&(vuole||d.ha("pensieri")||d.ha("pensando")))io=true;}
        return io?0:altro?2:-1;
    }
    /** Schede che dicono gia' che cosa fare a chi non respira, o a chi respira male per un motivo preciso. */
    private static final String ALTRO_RESPIRO=" soffocamento annegamento allergia diabete co valanga folgorazione avvelenamento incidente parto febbre-bambini incendio nube-tossica ";
    private static final String EMERGENZE=" senza-soccorsi assistere ferita-infetta trasportare pancia-torace lussazione morto rcp soffocamento emorragia ferite ustioni fratture ictus allergia diabete laterale freddo caldo vipera co avvelenamento antiveleni funghi annegamento trauma-cranico parto febbre-bambini denti panico momento-buio svenimento folgorazione amputazione disidratazione incidente incendio gas terremoto alluvione maremoto neve fulmini valanga orso nube-tossica nucleare vulcano soccorso-montagna ";
    /** La parte che dice che cosa fare subito. Se la rete sceglie un'altra parte della scheda, questa si aggiunge sotto. */
    private static final String AZIONE=" ferita-infetta:1 rcp:0 soffocamento:1 emorragia:0 ustioni:0 allergia:1 laterale:0 caldo:1 co:2 avvelenamento:0 funghi:0 annegamento:1 trauma-cranico:0 parto:0 folgorazione:0 gas:0 maremoto:1 fulmini:1 valanga:1 ";
    private boolean emergenza(int s){return EMERGENZE.indexOf(T.u(" ",indice.scheda[indice.di[s]]," "))>=0;}
    private int azione(int s){
        String k=indice.scheda[indice.di[s]];int a=AZIONE.indexOf(T.u(" ",k,":"));if(a<0)return s;int z=AZIONE.charAt(a+k.length()+2)-48;
        if(k.equals("soffocamento")&&indice.sez[s]==3)return s;/* con un neonato le compressioni sulla pancia fanno danni */
        for(int i=0;i<indice.quante();i++)if(indice.di[i]==indice.di[s]&&indice.sez[i]==z)return i;return s;
    }
    private void conAzione(Risposta r,int s,float[] v){
        int a=azione(s);if(a==s)return;Scheda c=scheda(s);int ks=indice.sez[s],ka=indice.sez[a];boolean prima=v!=null&&v[a]>v[s]-.06f;int x=prima?ka:ks,y=prima?ks:ka;
        r.sezione=x;r.testo=T.u(c.testi[x],"\n\n",T.u(nomeSezione(c.nomi[y]).toUpperCase(),"\n",c.testi[y]));
        if(daVerificare(c,x)||daVerificare(c,y))r.testo=T.u(r.testo,"\nAttenzione: una parte di questo testo non è ancora stata verificata su una fonte.");
        Vector w=new Vector();for(int i=0;i<r.seguiti.length;i++)if(!r.seguiti[i].equals(nomeSezione(c.nomi[ka])))w.addElement(r.seguiti[i]);r.seguiti=testi(w);
    }
    /** Risposta dai manuali. Se c'e' di mezzo un'emergenza e due schede sono quasi alla pari, non sceglie: le propone. */
    private Risposta sicura(String q,int s,float[] v,Dom con){
        int n=indice.quante(),b=-1;for(int i=0;i<n;i++)if(indice.di[i]!=indice.di[s]&&(b<0||v[i]>v[b]))b=i;float d=v[s]-v[b];
        if(con==null&&(emergenza(s)||emergenza(b))&&(d<VICINE||v[s]<.62f&&d<VICINE+.04f)){
            StringBuffer t=new StringBuffer("Non sono sicuro di aver capito. Tocca la scheda giusta.");Vector z=new Vector();int urgenti=0;boolean[] gia=new boolean[n];
            while(z.size()<3){int m=-1;for(int i=0;i<n;i++)if(!gia[i]&&(m<0||v[i]>v[m]))m=i;if(m<0||z.size()>1&&v[m]<v[s]-.15f)break;for(int i=0;i<n;i++)if(indice.di[i]==indice.di[m])gia[i]=true;
                if(emergenza(m))z.insertElementAt(new Integer(m),urgenti++);else z.addElement(new Integer(m));}
            // prima le emergenze; l'estratto e' della parte che si apre toccando il titolo
            for(int i=0;i<z.size();i++){int m=((Integer)z.elementAt(i)).intValue(),x=azione(m);Scheda c=scheda(m);int k=x==m&&AZIONE.indexOf(T.u(" ",c.id,":"))<0?0:indice.sez[x];z.setElementAt(c.titolo,i);t.append("\n\n").append(c.titolo).append(": ").append(assaggio(c.testi[k]));}
            Risposta r=detto(q,t.toString(),testi(z));r.fonte="Manuali di Nightfalls";return r;
        }
        Risposta r=daManuale(q,s,v);conAzione(r,s,v);return r;
    }
    static float VICINE=.065f;
    private static String assaggio(String s){s=s.replace('\n',' ');if(s.length()<=110)return s;int i=110;while(i>60&&s.charAt(i)!=' ')i--;return T.u(s.substring(0,i),"...");}
    /** Chi non respira ha bisogno del massaggio, chi respira va messo sul fianco: qui le parole contano piu' della rete. */
    private static final String VELENI=" pasti pillo compr medic farma velen cande varec deter acido solve benzi funghi bacch ";
    private int respiro(Dom d,int s,float[] v){
        boolean si=false,no=false,male=false,bene=d.ha("bene")||d.ha("naso"),altri=false;for(int i=1;i<d.p.length;i++)if(d.p[i].equals("respiro")&&(d.p[i-1].equals("non")||d.p[i-1].equals("mi")))altri=true;
        for(int i=0;i<d.p.length;i++){String w=d.p[i];
            if(w.equals("respira")||w.equals("respiro")||w.equals("respirare")||w.equals("respirando")){boolean n=false;for(int j=Math.max(0,i-3);j<i;j++)if(d.p[j].equals("non")||d.p[j].equals("senza")||d.p[j].equals("smesso")||d.p[j].equals("nessun"))n=true;for(int j=Math.max(0,i-2);j<i;j++)if(d.p[j].equals("ma")||d.p[j].equals("pero")||d.p[j].equals("e"))n=n&&d.p[i-1].equals("non");if(n)no=true;else si=true;}
            if(w.equals("strano")||w.equals("strani")||w.equals("boccheggia")||w.equals("rantola")||w.equals("male")||w.equals("fatica")||w.equals("appena")||w.equals("poco"))male=true;}
        String k=indice.scheda[indice.di[s]],va=null;
        // «non respira» e «respira» decidono anche quando la rete esita fra due schede
        if(no&&!bene&&!altri&&(k.equals("rcp")||ALTRO_RESPIRO.indexOf(T.u(" ",k," "))<0))va="rcp";else if(si&&!no&&!male&&(k.equals("rcp")||k.equals("laterale")))va="laterale";
        // un oggetto ingoiato che toglie il respiro e' un soffocamento, non un avvelenamento
        boolean giu=false,veleno=false;for(int i=0;i<d.p.length;i++)if(VELENI.indexOf(T.u(" ",d.p[i].substring(0,Math.min(5,d.p[i].length()))," "))>=0)veleno=true;else if(d.p[i].startsWith("ingoi")||d.p[i].startsWith("inghiott")||d.p[i].startsWith("strozz")||d.p[i].startsWith("soffoc")||d.p[i].equals("gola"))giu=true;
        int sez=0;if(giu&&no&&!veleno&&(k.equals("soffocamento")&&indice.sez[s]!=3||k.equals("avvelenamento")||k.equals("rcp")||k.equals("laterale")||"rcp".equals(va))){va="soffocamento";sez=1;}
        if(no&&k.equals("annegamento")){va=k;sez=1;}/* chi non respira e' gia' fuori dall'acqua */
        if(va==null)return s;if(k.equals(va)&&sez==0){v[s]=Math.max(v[s]+.2f,.6f);return s;}
        for(int i=0;i<indice.quante();i++)if(indice.scheda[indice.di[i]].equals(va)&&indice.sez[i]==sez){v[i]=Math.max(v[s]+.2f,.6f);return i;}
        return s;
    }
    /** Se la domanda nomina un'altra sezione della stessa scheda («zecca» in «Vipera, zecca, medusa»), si apre quella. */
    private int nominata(Dom d,int s,float[] v){
        int g=guida(d,s);if(g>=0){v[g]=Math.max(v[g],v[s]);return g;}
        int m=s;float voto=nomi(d,s);for(int i=0;i<indice.quante();i++)if(indice.di[i]==indice.di[s]){float f=nomi(d,i);if(f>voto){voto=f;m=i;}}
        if(m!=s)v[m]=Math.max(v[m],v[s]);return m;
    }
    /** Parole che da sole dicono quale parte della scheda serve: scheda, sezione, inizi di parola. Valgono solo quando la scheda e' gia' scelta. */
    private static final String[] GUIDE={"stelle","3"," notte notti nottur buio stell carro polare ","stelle","1"," orologi lancett ","stelle","2"," ombra baston ",
        "incendio","2"," padell pentol frittur friggitr friggev olio ","incendio","3"," vestit magli pantalon capelli addosso ","incendio","4"," bosco boschi sterpagl pineta ",
        "ustioni","3"," acido acidi soda candegg chimic calce caustic varechin ","fratture","1"," storta slogat distors ","fratture","2"," schiena collo colonna ","radio-fm","0"," cuffi auricol antenna ",
        "segnali","3"," elicott ","alluvione","2"," auto macchina ","alluvione","3"," rientr pulisc puliam pulire fango ","alluvione","1"," piedi ","caldo","2"," evit preven ","nodi","3"," scappar sfilar sfila ","radio-fm","1"," gracchi frusci disturb ","bagno-lungo","1"," svuot ","folgorazione","1"," tension traliccio "};
    private int guida(Dom d,int s){
        String k=indice.scheda[indice.di[s]];int z=-1;
        if(k.equals("perso")&&d.ha("nord"))k="stelle";
        // chi non puo' uscire non deve leggere «esci subito»
        if(k.equals("incendio")&&(d.ha("bloccato")||d.ha("bloccata")||d.ha("bloccati")||d.ha("intrappolato")||d.ha("intrappolata")||d.ha("intrappolati")||d.ha("non")&&(d.ha("uscire")||d.ha("esco")||d.ha("scendere")||d.ha("usciamo"))&&!d.ha("devo")))z=1;
        if(k.equals("nucleare")&&(d.ha("ero")||d.ha("eravamo")||d.ha("stavo"))&&(d.ha("fuori")||d.ha("aperto")||d.ha("strada")))z=1;
        if(k.equals("stelle")&&(d.ha("sole")||d.ha("giorno")))return -1;
        for(int g=0;g<GUIDE.length&&z<0;g+=3)if(GUIDE[g].equals(k))for(int i=0;i<d.p.length&&z<0;i++)for(int n=4;n<=d.p[i].length()&&z<0;n++)if(fra(d.p[i].substring(0,n),GUIDE[g+2]))z=GUIDE[g+1].charAt(0)-48;
        // «quando e' pericolosa», «come capisco se e' grave»
        if(z<0&&(d.ha("quando")||d.ha("se")||d.ha("capisco")||d.ha("capire"))&&(d.ha("grave")||d.ha("pericolosa")||d.ha("pericoloso")||d.ha("preoccuparmi")||d.ha("preoccupare"))){Scheda c=man.scheda(k);for(int i=0;i<c.nomi.length;i++)if(nomeSezione(c.nomi[i]).equals("Segnali gravi"))z=i;}
        if(z>=0)for(int i=0;i<indice.quante();i++)if(indice.sez[i]==z&&indice.scheda[indice.di[i]].equals(k))return i;return -1;
    }
    /** Quanta parte del nome della sezione, senza parole vuote, sta nella domanda. */
    private float nomi(Dom d,int s){
        String[] w=IaTesto.parole(nomeSezione(scheda(s).nomi[indice.sez[s]]));int n=0,c=0;
        for(int i=0;i<w.length;i++)if(!IaTesto.vuota(w[i])&&!w[i].startsWith("respir")){n++;int r=IaTesto.radiceImpronta(w[i]);for(int j=0;j<d.p.length;j++)if(!d.vuota[j]&&d.rad[j]==r){c++;break;}}
        return n==0||c<n?0:1;
    }
    /** Titoli delle schede con il voto piu' alto, senza quella della sezione s. */
    private Vector vicine(float[] v,int s,int quante){
        int n=indice.quante();Vector x=new Vector();boolean[] gia=new boolean[n];if(s>=0)for(int i=0;i<n;i++)if(indice.di[i]==indice.di[s])gia[i]=true;
        while(x.size()<quante){int m=-1;for(int i=0;i<n;i++)if(!gia[i]&&(m<0||v[i]>v[m]))m=i;if(m<0)break;for(int i=0;i<n;i++)if(indice.di[i]==indice.di[m])gia[i]=true;x.addElement(scheda(m).titolo);}
        return x;
    }
    /** Ricerca per la lista: prima i manuali, poi l'enciclopedia. Al massimo 20. */
    Risposta[] cerca(String t)throws IOException{parziale="";stop=false;prepara();try{return trova(t);}catch(IOException e){senzaScheda(e);return trova(t);}}
    private Risposta[] trova(String t)throws IOException{
        Dom d=new Dom(t,pacco());Vector r=new Vector();if(d.p.length==0)return new Risposta[0];
        float[] v=manuali(d,null,null);int n=indice.quante();boolean[] gia=new boolean[n];
        while(r.size()<8){int m=-1;for(int i=0;i<n;i++)if(!gia[i]&&(m<0||v[i]>v[m]))m=i;if(m<0||v[m]<.5f)break;for(int i=0;i<n;i++)if(indice.di[i]==indice.di[m])gia[i]=true;Risposta x=daManuale(t,m,v);x.testo=anteprima(x.testo);r.addElement(x);}
        IaPacco k=pacco();int[] doc=new int[12];float[] vo=new float[12],ti=new float[12];int c=candidate(d,k,-1,doc,vo,ti);
        for(int i=0;i<c&&r.size()<20;i++){if(vo[i]<vo[0]*.45f)break;IaVoce z=k.voce(doc[i],codice);Risposta x=new Risposta();x.domanda=t;x.titolo=z.titolo;x.testo=anteprima(apertura(z));x.fonte="Wikipedia";x.scheda=T.u("wiki:",T.n(z.n));r.addElement(x);}
        Risposta[] z=new Risposta[r.size()];r.copyInto(z);return z;
    }
    private static String anteprima(String s){return s.length()>140?T.u(s.substring(0,138),"..."):s;}
    /** Voce intera dell'enciclopedia. */
    Risposta apri(String id)throws IOException{
        if(id==null||!id.startsWith("wiki:"))return null;prepara();int n=Integer.parseInt(id.substring(5));IaVoce v;
        try{v=pacco().voce(n,codice);}catch(IOException e){senzaScheda(e);v=pacco().voce(n,codice);}
        Risposta r=new Risposta();r.titolo=v.titolo;r.scheda=id;r.fonte="Wikipedia, licenza CC BY-SA 4.0";StringBuffer b=new StringBuffer();
        for(int i=0;i<IaFatti.quanti();i++){String f=IaFatti.seguito(i).length()>0?IaFatti.frase(v,i):null;if(f!=null&&(i!=IaFatti.ETA||v.fatto(0)==null))b.append(f).append('\n');}
        if(b.length()>0)b.append('\n');b.append(IaVoce.mostra(v.testo));if(v.medica)b.append("\nNon è un consiglio medico.");r.testo=b.toString();return r;
    }
}
