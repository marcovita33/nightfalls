import java.util.*;
/** Fatti brevi delle voci (date, altezze, capitali) e parole con cui si chiedono. L'ordine e' lo stesso di train/ia/indici.py. */
final class IaFatti {
    /** nome=come si presenta=domanda di seguito=parole che lo chiedono (+ unisce parole che servono insieme). */
    private static final String[] VOCI={
        "nato==Quando è nato?=nato nata nacque nascita nasceva nascere nati+quando nati+dove",
        "morto==Quando è morto?=morto morta mori morte scomparso scomparsa moriva deceduto morire",
        "eta==Quanti anni ha?=quanti+anni eta",
        "attività===",
        "capitale=Capitale=Qual è la capitale?=capitale capoluogo",
        "abitanti=Abitanti=Quanti abitanti ha?=abitanti popolazione quanta+gente quante+persone abitano popoloso",
        "superficie=Superficie=Quanto è grande?=superficie quanto+grande quanto+estesa estensione quanto+esteso quanti+quadrati",
        "altezza=Altezza=Quanto è alto?=alto alta altezza altitudine quota",
        "lunghezza=Lunghezza=Quanto è lungo?=lungo lunga lunghezza chilometri",
        "profondità=Profondità=Quanto è profondo?=profondo profonda profondita",
        "portata=Portata=Qual è la portata?=portata",
        "valuta=Moneta=Che moneta si usa?=moneta valuta soldi monete",
        "lingua=Lingua=Che lingua si parla?=lingua lingue parla+si parlano",
        "continente=Continente=In che continente è?=continente",
        "confini=Confina con=Con chi confina?=confina confinano confini confinanti",
        "governo=Forma di governo=Che governo ha?=governo repubblica+monarchia",
        "presidente=Capo di Stato o presidente=Chi è il presidente?=presidente re+chi comanda governa",
        "sindaco=Sindaco=Chi è il sindaco?=sindaco sindaca",
        "patrono=Patrono=Chi è il patrono?=patrono patrona protettore",
        "festivo=Festa patronale=Quando è la festa patronale?=festa+patronale festa+patrono quando+patrono",
        "nome abitanti=Gli abitanti si chiamano=Come si chiamano gli abitanti?=come+chiamano+abitanti come+abitanti",
        "prefisso=Prefisso telefonico=Qual è il prefisso?=prefisso",
        "cap=Codice postale=Qual è il CAP?=cap codice+postale",
        "fondazione=Fondazione=Quando è stata fondata?=fondata fondato fondazione nasce+azienda nata+azienda quando+nata quando+nato quando+fondarono indipendenza",
        "fondatore=Fondatore=Chi l'ha fondata?=fondatore fondatori chi+fondato chi+fondata chi+creato chi+fondo",
        "sede=Sede=Dove ha sede?=sede",
        "settore=Settore=Di cosa si occupa?=settore occupa produce",
        "regista=Regia=Chi è il regista?=regista regia diretto girato",
        "uscita=Anno=Quando è uscito?=uscito uscita anno quando+scritto quando+pubblicato",
        "attori=Attori=Chi sono gli attori?=attori attore cast recita recitano interpreti",
        "autore=Autore=Chi è l'autore?=autore autrice scritto scrisse dipinto dipinse scolpito scolpi composto compose realizzato creato",
        "dove=Dove=Dove si trova?=dove luogo",
        "architetto=Progetto di=Chi l'ha progettato?=architetto progettato progettista progetto costruito+chi",
        "costruzione=Costruzione=Quando è stato costruito?=costruito costruita costruzione",
        "formula=Formula=Qual è la formula?=formula",
        "data=Data=Quando è successo?=quando data anno",
        "esito=Esito=Come è finita?=vinto vinse vincitore esito finita fini vittoria",
        "nasce=Nasce da=Dove nasce?=nasce sorgente sorgenti",
        "sfocia=Sfocia in=Dove sfocia?=sfocia foce",
        "bacino==",
        "affluenti=Affluenti=Quali sono gli affluenti?=affluenti affluente",
        "stadio=Stadio=In che stadio gioca?=stadio gioca+dove",
        "colori=Colori=Che colori ha?=colori colore maglia",
        "allenatore=Allenatore=Chi è l'allenatore?=allenatore allena mister",
        "ricorrenza=Si festeggia=Quando si festeggia?=festeggia onomastico ricorrenza festa",
        "protettore=Patrono di=Di chi è patrono?=patrono protettore protegge",
        "predecessore=Prima di lui=Chi c'era prima?=predecessore prima+chi",
        "successore=Dopo di lui=Chi è venuto dopo?=successore dopo+chi",
        "padre=Padre=Chi era il padre?=padre genitori",
        "madre=Madre=Chi era la madre?=madre genitori",
        "coniuge=Sposato con=Con chi era sposato?=moglie marito sposato sposata sposo coniuge",
        "figli=Figli=Aveva figli?=figli figlio figlia",
        "regno=Regno=Quando ha regnato?=regno regnato regnava",
        "velocità=Velocità=A che velocità va?=velocita veloce veloci",
        "peso=Peso=Quanto pesa?=pesa peso pesano pesante",
        "ingredienti=Ingredienti=Quali sono gli ingredienti?=ingredienti ingrediente ricetta prepara",
        "inno=Inno=Qual è l'inno?=inno",
        "fusione=Punto di fusione=A quanto fonde?=fonde fusione scioglie",
        "ebollizione=Punto di ebollizione=A quanto bolle?=bolle ebollizione",
        "simbolo=Simbolo=Qual è il simbolo?=simbolo+chimico simbolo",
        "numero atomico=Numero atomico=Qual è il numero atomico?=atomico",
        "vittime=Vittime=Quante vittime ci furono?=vittime morti",
        "genere==",
        "religione=Religione=Che religione c'è?=religione religioni",
        "catena=Catena montuosa=In che catena è?=catena",
        "prima salita=Prima salita=Quando è stato scalato?=scalato scalata salito salita",
        "detentore=Vincitore o detentore=Chi ha vinto?=vinto detentore campione vincitore",
        "gruppo==",
        "carica==","massa==","diametro=Diametro==diametro","periodo orbitale=="};
    static int quanti(){return VOCI.length;}
    private static String campo(int i,int k){String s=VOCI[i];int a=0;for(;k>0;k--)a=s.indexOf('=',a)+1;int b=s.indexOf('=',a);return b<0?s.substring(a):s.substring(a,b);}
    static String nome(int i){return campo(i,1);}
    static String seguito(int i){return campo(i,2);}
    /** Fatti chiesti dalla domanda, prima quelli chiesti con piu' parole. usate[i] diventa vero per le parole che li chiedono. */
    static int[] chiesti(String[] p,boolean[] usate){
        int[] r=new int[12];int n=0;
        for(int giro=3;giro>0;giro--)for(int i=0;i<VOCI.length&&n<r.length;i++){
            String t=campo(i,3);int a=0;boolean si=false;
            while(a<t.length()){
                int e=t.indexOf(' ',a);if(e<0)e=t.length();String g=t.substring(a,e);a=e+1;int k=1;for(int j=0;j<g.length();j++)if(g.charAt(j)=='+')k++;if(k!=giro)continue;
                int[] dove=new int[k];boolean ok=true;int b=0;
                for(int j=0;j<k&&ok;j++){int f=g.indexOf('+',b);if(f<0)f=g.length();String w=g.substring(b,f);b=f+1;dove[j]=-1;for(int q=0;q<p.length;q++)if(p[q].equals(w))dove[j]=q;ok=dove[j]>=0;}
                if(ok){si=true;for(int j=0;j<k;j++)usate[dove[j]]=true;}
            }
            if(si){boolean gia=false;for(int j=0;j<n;j++)if(r[j]==i)gia=true;if(!gia)r[n++]=i;}
        }
        int[] z=new int[n];System.arraycopy(r,0,z,0,n);return z;
    }
    static final int ETA=2;
    /** Il fatto in una frase, o null. */
    static String frase(IaVoce v,int i){
        String x=v.fatto(i);if(x==null)return null;
        if(i==ETA){
            Calendar c=Calendar.getInstance();c.setTime(new Date());int a=c.get(Calendar.YEAR),m=c.get(Calendar.MONTH)+1,g=c.get(Calendar.DAY_OF_MONTH);
            int na=Integer.parseInt(x.substring(0,4)),nm=Integer.parseInt(x.substring(4,6)),ng=Integer.parseInt(x.substring(6));int e=a-na-(m*100+g<nm*100+ng?1:0);if(e<0||e>125)return null;
            String n=v.fatto(0);return new StringBuffer("Ha ").append(e).append(" anni, se è ancora in vita. ").append(n==null?"":n).toString().trim();
        }
        String n=nome(i);if(n.length()==0){int k=x.indexOf(" a A");return i<2&&k>0&&k<6?T.u(x.substring(0,k)," ad ",x.substring(k+3)):x;}StringBuffer b=new StringBuffer(n).append(n.endsWith("con")||n.endsWith("chiamano")||n.endsWith(" in")||n.endsWith(" da")||n.endsWith(" di")?" ":": ").append(x);
        return (x.endsWith(".")?b:b.append('.')).toString();
    }
}
