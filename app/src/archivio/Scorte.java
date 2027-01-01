import java.util.*;
import javax.microedition.lcdui.*;

final class Magazzino extends Elenco {
    Magazzino(){nome="Scorte";piede=new String[]{"+ Nuova scorta"};vuoto="Segna acqua, cibo, farmaci e pile. Ti dico quanti giorni bastano e cosa scade prima.";}
    void riempi(){
        final long t=System.currentTimeMillis();righe.removeAllElements();Vector v=new Vector();for(int i=0;i<u.mem.voci.size();i++){Voce x=(Voce)u.mem.voci.elementAt(i);if(x.tipo==Voce.SCORTA)v.addElement(x);}
        T.ordina(v,new Confronto(){public boolean prima(Object a,Object b){return Scorta.da((Voce)a).urgenza((Voce)a,t)<Scorta.da((Voce)b).urgenza((Voce)b,t);}});
        for(int i=0;i<v.size();i++){Voce x=(Voce)v.elementAt(i);Scorta s=Scorta.da(x);Riga r=new Riga(I.SCATOLA,x.titolo,s.riga(x,t),x);r.destra=s.breve(x,t);r.allarme=s.urgenza(x,t)<=3;righe.addElement(r);}
    }
    void scegli(Riga r){u.apri(new Dispensa((Voce)r.dato));}
    void premi(int i){
        u.apri(new Tastiera("Che cosa?","","Avanti",false){void fatto(final String nome){
            final String p=T.piega(nome);final String un=p.indexOf("acqua")>=0||p.indexOf("latte")>=0||p.indexOf("olio")>=0?"litri":p.indexOf("pasta")>=0||p.indexOf("riso")>=0||p.indexOf("farina")>=0?"kg":"pezzi";
            u.apri(new Numero(T.u("Quanti ",un,"?"),"L'unità si cambia dopo"){void fatto(String s){
                Voce v=new Voce(Voce.SCORTA);v.titolo=nome;Scorta k=new Scorta();k.q=Calc.numero(s);k.un=un;v.sotto=k.scrivi();String e=u.mem.salva(v,"");if(e!=null){u.avvisa(e);return;}u.apri(new Dispensa(v));
            }});
        }});
    }
}
final class Dispensa extends Pagina {
    static final String[] UNITA={"pezzi","litri","kg","grammi","scatole","bottiglie","porzioni","pile","compresse","dosi","metri","ore"};
    private final Voce v;
    Dispensa(Voce x){v=x;nome="Scorta";piede=new String[]{"Elimina","- Togli","+ Metti"};forte=1;}
    void aperta(){
        long t=System.currentTimeMillis();Scorta s=Scorta.da(v);int n=s.giorni(v,t),k=Scorta.allaScadenza(s.scade,t);blocchi.removeAllElements();
        metti(new Blocco(Blocco.TITOLO,v.titolo));
        if(n==0)metti(new Blocco(Blocco.AVVISO,s.resta(v,t)<=0?"Finita.":"Basta per meno di un giorno."));else if(n<Scorta.MAI)metti(new Blocco(Blocco.LIME,T.u(n==1?"Basta per ":"Bastano per ",Scorta.giorni(n),", fino al ",T.data(t+n*Scorta.G,false))));
        else metti(new Blocco(Blocco.GRIGIO,"Segna il consumo al giorno e ti dico quanto dura."));
        if(s.resta(v,t)>0&&k<0)metti(new Blocco(Blocco.AVVISO,T.u("Scadenza passata da ",Scorta.giorni(-k),". Prima di usarla o buttarla leggi la scheda qui sotto.")));
        else if(n>0&&k<Scorta.MAI&&k<n&&s.c>0)metti(new Blocco(Blocco.AVVISO,T.u(T.u("Scade prima di finire: a questo ritmo ne avanzano ",Scorta.num(s.resta(v,t)-s.c*k)," "),s.un,".")));
        metti(new Blocco(Blocco.LINK,I.SCATOLA,T.u(Scorta.num(s.resta(v,t))," ",s.un),"Quantità adesso","q"));metti(new Blocco(Blocco.LINK,I.TEMPO,s.c>0?T.u(Scorta.num(s.c)," ",s.un," al giorno"):"Non segnato","Consumo di tutti, al giorno","c"));
        metti(new Blocco(Blocco.LINK,I.SOLE,s.scade>0?Scorta.mostra(s.scade):"Nessuna scadenza",k<0||k==Scorta.MAI?"Scadenza più vicina":k==0?"Scade oggi":T.u("Scade fra ",Scorta.giorni(k)),"s"));metti(new Blocco(Blocco.LINK,I.CONV,s.un,"Unità di misura","u"));metti(new Blocco(Blocco.LINK,I.NOTA,"Cambia nome",null,"n"));
        String id=s.un.equals("litri")?"acqua-lunga":"cibo-lungo";Scheda x=u.man.scheda(id);if(x!=null)metti(new Blocco(Blocco.LINK,I.MANUALI,x.titolo,"Manuale",x));
        metti(new Blocco(Blocco.GRIGIO,T.u("Il consumo si scala da solo ogni giorno. Ultimo aggiornamento: ",T.quando(v.data))));
    }
    /** Prima di ogni modifica si fissa quanto resta adesso, poi si riparte da qui. */
    private void salva(Scorta s){v.data=System.currentTimeMillis();v.sotto=s.scrivi();String e=u.mem.salva(v,"");if(e!=null)u.avvisa(e);}
    private Scorta ora(){Scorta s=Scorta.da(v);s.q=s.resta(v,System.currentTimeMillis());return s;}
    void tocca(Blocco b){
        if(b.dato instanceof Scheda){u.apri(new Lettura((Scheda)b.dato,0));return;}if(b.dato==null)return;final char k=((String)b.dato).charAt(0);
        if(k=='q'||k=='c')u.apri(new Numero(k=='q'?"Quantità adesso":"Consumo al giorno",Scorta.da(v).un){void fatto(String t){Scorta s=ora();if(k=='q')s.q=Calc.numero(t);else s.c=Calc.numero(t);salva(s);u.vista().aperta();}});
        else if(k=='s')u.apri(new Numero("Scadenza","Giorno mese anno, o solo mese e anno. Vuoto: nessuna"){
            {virgola=false;}
            String mostra(String t){StringBuffer o=new StringBuffer();boolean corta=t.length()==6&&Scorta.data(t)>0;for(int i=0;i<t.length();i++){if(i==2||i==4&&!corta)o.append('/');o.append(t.charAt(i));}return o.toString();}
            boolean vale(String t){if(t.length()==0||Scorta.data(t)>0)return true;u.avvisa("Data non valida. Esempio: 31 03 2027, oppure 03 2027.");return false;}
            void fatto(String t){Scorta s=ora();s.scade=t.length()==0?0:Scorta.data(t);salva(s);u.vista().aperta();}});
        else if(k=='u')u.apri(new Elenco(){{nome="Unità di misura";}void riempi(){righe.removeAllElements();for(int i=0;i<UNITA.length;i++)metti(-1,UNITA[i],null,UNITA[i]);}void scegli(Riga r){Scorta s=ora();s.un=(String)r.dato;salva(s);u.indietro();}});
        else u.apri(new Tastiera("Nome",v.titolo,"OK",false){void fatto(String s){v.titolo=s;salva(ora());u.vista().aperta();}});
    }
    void premi(final int i){
        if(i==0){u.apri(new Conferma("Elimina",T.u("Elimino la scorta «",v.titolo,"»?"),"Elimina"){void fai(){u.mem.elimina(v);u.indietro();}});return;}
        u.apri(new Numero(i==1?"Quanto hai usato?":"Quanto aggiungi?",Scorta.da(v).un){void fatto(String t){Scorta s=ora();s.q=Math.max(0,s.q+(i==1?-1:1)*Calc.numero(t));salva(s);u.vista().aperta();}});
    }
}
