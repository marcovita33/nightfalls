import java.util.*;

/** Quanto bastano acqua, cibo e batteria per chi e' qui, e che cosa fare oggi. Regole: CDC e FEMA (4 litri al giorno a testa, mai meno di 2, due settimane di scorta). */
final class Piano extends Pagina {
    static final int LITRI=4,MINIMO=2,META=14;
    Piano(){nome="Piano";piede=new String[]{"- Persone","+ Persone"};forte=-1;}
    static int persone(Ui u){try{return Math.max(1,Integer.parseInt(u.mem.leggi("persone")));}catch(NumberFormatException e){return 1;}}
    /** Litri d'acqua segnati nelle scorte; -1 se non ce n'e' nessuna in litri. */
    static double acqua(Vector voci,long t){double l=0;boolean c=false;for(int i=0;i<voci.size();i++){Voce v=(Voce)voci.elementAt(i);if(v.tipo!=Voce.SCORTA||T.piega(v.titolo).indexOf("acqua")<0)continue;Scorta s=Scorta.da(v);if(s.un.equals("litri")){c=true;l+=s.resta(v,t);}}return c?l:-1;}
    static String durata(double g){int n=(int)(g+.05);return g<=0?"finita":n<1?"meno di un giorno":Scorta.giorni(n);}
    private static String o(long t){return t<0?"--":T.ora(t);}
    /** Ora intera piu' vicina, in minuti dalla mezzanotte. */
    static int intera(long t){return t<0?-1:Sveglie.minuti(T.ora(t+1800000).substring(0,2))/60*60;}
    void aperta(){
        long t=System.currentTimeMillis();int p=persone(u);double a=acqua(u.mem.voci,t);blocchi.removeAllElements();
        metti(new Blocco(Blocco.TITOLO,p==1?"Per 1 persona":T.u("Per ",T.n(p)," persone")));
        // Acqua
        metti(new Blocco(Blocco.CAPO,"Acqua"));int serve=LITRI*p;
        if(a<0)metti(new Blocco(Blocco.AVVISO,T.u("Non hai segnato acqua, in litri, nelle Scorte. Servono ",T.n(serve)," litri al giorno.")));
        else{
            metti(new Blocco(Blocco.LIME,T.u(T.u("Hai ",Scorta.num(a)," litri: "),a<=0?"è finita.":T.u("bastano per ",durata(a/serve),"."))));
            testo(T.u(T.u("Usando ",T.n(serve)," litri al giorno per bere, cucinare e lavarsi. Solo per bere, "),T.u(T.n(MINIMO*p)," litri al giorno: ",T.u(durata(a/(MINIMO*p)),"."))));
            double manca=serve*META-a;if(a<serve*3)metti(new Blocco(Blocco.AVVISO,"È sotto i 3 giorni: cercare acqua viene prima di tutto. Non ridurre quella da bere."));
            if(manca>0)metti(new Blocco(Blocco.GRIGIO,T.u("Per due settimane ne mancano ",T.n((long)(manca+.99))," litri.")));
        }
        metti(new Blocco(Blocco.LINK,I.ACQUA,"Portami all'acqua","Fontanelle vicine","W"));metti(new Blocco(Blocco.LINK,I.ACQUA,"Renderla da bere","Passo per passo","potabile"));
        // Che cosa finisce prima
        metti(new Blocco(Blocco.CAPO,"Che cosa finisce prima"));Vector v=new Vector();final long ora=t;
        for(int i=0;i<u.mem.voci.size();i++){Voce x=(Voce)u.mem.voci.elementAt(i);if(x.tipo==Voce.SCORTA&&Scorta.da(x).urgenza(x,t)<Scorta.MAI)v.addElement(x);}
        T.ordina(v,new Confronto(){public boolean prima(Object x,Object y){return Scorta.da((Voce)x).urgenza((Voce)x,ora)<Scorta.da((Voce)y).urgenza((Voce)y,ora);}});
        if(v.size()==0)testo("Segna le scorte con il consumo al giorno di tutti: qui vedrai che cosa finisce prima.");
        else{StringBuffer b=new StringBuffer();for(int i=0;i<v.size()&&i<4;i++){Voce x=(Voce)v.elementAt(i);if(i>0)b.append('\n');b.append(x.titolo).append(": ").append(Scorta.da(x).breve(x,t));}metti(new Blocco(Blocco.TESTO,b.toString()));}
        metti(new Blocco(Blocco.LINK,I.SCATOLA,"Scorte","Aggiungi o correggi","scorte"));
        // Luce e telefono
        double[] q=Sole.punto(u);long[] g=Cielo.giorno(t,q[0],q[1],-.833);metti(new Blocco(Blocco.CAPO,"Luce e telefono"));
        StringBuffer b=new StringBuffer(T.u(T.u("Alba ",o(g[0]),", tramonto "),o(g[2]),"."));if(g[2]>t&&g[0]<t){int m=(int)((g[2]-t)/60000);b.append(T.u(T.u(" Restano ",T.n(m/60)," h e "),T.n(m%60)," min di luce."));}
        int c=Batteria.adesso(),h=Batteria.ore();if(c>=0){b.append("\nBatteria al ").append(c).append('%');if(h>0)b.append(", circa ").append(h).append(h==1?" ora accesa così":" ore accesa così");b.append('.');}metti(new Blocco(Blocco.TESTO,b.toString()));
        testo("Senza corrente tieni spento il telefono e accendilo solo a ore fisse, 10 minuti: ascolta la radio e scrivi nel Diario. Chi ti cerca saprà quando trovarti.");
        // Oggi
        int al=intera(g[0]),tr=intera(g[2]);if(al<0)al=420;if(tr<0)tr=1080;metti(new Blocco(Blocco.CAPO,"Ogni giorno"));
        riga(al,"Come stanno tutti? Accendi il telefono 10 minuti.");riga(al+60,"Con la luce: acqua da cercare, bollire o mettere al sole.");riga(780,"Il pasto completo. Prima il cibo che scade.");riga(tr-120,"Legna, coperte, torce, porte: si prepara finché si vede.");riga(tr,"Diario: che cosa resta, chi sta male. Telefono 10 minuti, poi spento.");
        final int mattina=al,sera=tr;metti(new Blocco(Blocco.LINK,I.TEMPO,"Ricordamelo ogni giorno",T.u(ore(al),", ",T.u(ore(tr-120)," e ",ore(tr))),new int[]{al,tr-120,tr}));
        Scheda x=u.man.scheda("senza-soccorsi");if(x!=null)metti(new Blocco(Blocco.LINK,I.MANUALI,"Se qualcuno sta male",x.titolo,x));
        metti(new Blocco(Blocco.GRIGIO,"Con il caldo, in chi allatta o è malato serve più acqua. Fonte: CDC e FEMA, scorte di acqua e cibo; Oregon State University, vivere senza corrente"));
    }
    private static String ore(int m){return T.u(T.n(m/60),":",T.due(m%60));}
    private void riga(int m,String s){metti(new Blocco(Blocco.TESTO,T.u(ore(m),"  ",s)));}
    void premi(int i){int p=persone(u)+(i==0?-1:1);if(p<1||p>99)return;u.mem.scrivi("persone",T.n(p));int s=scorri;aperta();impagina();scorri=s;limita();}
    void tocca(Blocco b){
        if(b.dato instanceof Scheda){u.apri(new Lettura((Scheda)b.dato,0));return;}
        if(b.dato instanceof int[]){int[] m=(int[])b.dato;long t=System.currentTimeMillis();String[] s={"Come stanno tutti? Telefono acceso 10 minuti.","Prepara legna, coperte e torce finché c'è luce.","Diario e scorte. Poi telefono spento."};for(int i=0;i<3;i++){Sveglie.togli(u,s[i]);Sveglie.metti(u,Sveglie.alle(m[i],t),1440,s[i]);}u.avvisa("Fatto. Le trovi in Strumenti, Sveglie.");return;}
        String s=(String)b.dato;u.apri(s.equals("W")?(Vista)new Posti('W'):s.equals("potabile")?(Vista)new Guida("potabile"):new Magazzino());
    }
}
