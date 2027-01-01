import java.io.*;

/** UI-independent inference controller. No file, network, location or note access. */
final class N1 {
    Transformer model;
    String last="",status="",saved="";
    int lastMode;
    volatile String live="";
    volatile int made=0,read=0,need=0;
    volatile boolean stop;
    long ms,loadTime,mem,firstTime;
    ReaderUI screen;
    int[] trace=new int[64];
    N1(ReaderUI owner){screen=owner;}
    void clear(){model=null;live="";last="";saved="";status="";made=0;mem=0;loadTime=0;}
    void init()throws IOException {
        if(model!=null)return;
        Runtime rt=Runtime.getRuntime();
        long t=System.currentTimeMillis(),before=rt.totalMemory()-rt.freeMemory();
        model=new Transformer();
        loadTime=System.currentTimeMillis()-t;mem=rt.totalMemory()-rt.freeMemory()-before;
    }
    void redraw(){if(screen!=null)screen.repaint();}
    static boolean has(String q,String t){return q.indexOf(t)>=0;}
    static boolean asksAI(String s){
        return s.startsWith("ia ")||s.startsWith("ia:")||s.startsWith("n1 ")||s.startsWith("genera ")||
          s.startsWith("racconto ")||s.startsWith("scrivi un messaggio ")||s.startsWith("scrivi una storia ")||
          s.startsWith("scrivi un racconto ");
    }
    static int choose(String p){
        String s=p.toLowerCase();
        if(has(s,"raccont")||has(s,"storia")||has(s,"storiell")||has(s,"favola"))return Transformer.START_STORY;
        if(has(s,"messagg")||has(s,"sms")||has(s,"bozza")||has(s,"scrivi")||has(s,"biglietto"))return Transformer.START_MSG;
        return Transformer.START_Q;
    }
    static String strip(String s,int mode){
        s=s.toLowerCase().trim();
        if(s.startsWith("ia ")||s.startsWith("ia:")||s.startsWith("n1 "))s=s.substring(3).trim();
        if(s.startsWith("genera "))s=s.substring(7).trim();
        if(mode==Transformer.START_MSG){
            String[] labels={"messaggio","sms","bozza","biglietto","scrivi"};
            for(int i=0;i<labels.length;i++){
                int k=s.indexOf(labels[i]);
                if(k>=0){s=s.substring(k+labels[i].length()).trim();break;}
            }
        }
        if(mode==Transformer.START_STORY){
            String[] labels={"racconto","storia","storiella","favola","racconta"};
            for(int i=0;i<labels.length;i++){
                int k=s.indexOf(labels[i]);if(k>=0){s=s.substring(k+labels[i].length()).trim();break;}
            }
        }
        return s;
    }
    static String[] meaning(String text,int mode){
        String[] parts=Book.tokens(text);
        if(mode!=2)return parts;
        for(int i=0;i<parts.length;i++){
            String w=parts[i];
            if(w.equals("cartina")||w.equals("piantina"))parts[i]="mappa";
            else if(w.equals("cartine"))parts[i]="mappe";
            else if(w.equals("vuoto")||w.equals("bianco"))parts[i]="vuota";
            else if(w.equals("navigatore"))parts[i]="gps";
            else if(w.equals("auricolare"))parts[i]="auricolari";
            else if(w.equals("cuffia"))parts[i]="cuffie";
            else if(w.equals("cellulare"))parts[i]="telefono";
            else if(w.equals("caricamento")||w.equals("attendo"))parts[i]="attesa";
            else if(w.equals("cartografia"))parts[i]="mappa";
            else if(w.equals("batterie"))parts[i]="batteria";
            else if(w.equals("acchiappa")||w.equals("prendono"))parts[i]="prende";
            else if(w.equals("importare")||w.equals("inserisco"))parts[i]="importo";
        }
        // Normalize variants of the two colloquial reception problems.
        String s=Brain.join(parts,0,parts.length);
        if((has(s,"non trova")||has(s,"non aggancia")||has(s,"non vedo")||has(s,"non rileva"))&&has(s,"satellit"))
            return Book.tokens("non trovo i satelliti");
        if(has(s,"mappa")&&(has(s,"vuot")||has(s,"bianc")||has(s,"non vedo")||has(s,"non appare")))
            return Book.tokens("mappa vuota");
        return parts;
    }
    static boolean inScope(String[] v,int mode){
        String tags=mode==2?" gps satellite satelliti mappa mappe strade cartografia ovi antenna ricezione coordinate posizione segnale precisione tacche barre luogo cielo luna batteria autonomia energia carica blackout corrente radio fm fruscio cuffie auricolari bluetooth file txt documento documenti pdf manuale manuali symbian microsd scheda ram memoria appunti nota note operativo posizione neurale generativa generativo modello testo linguistico intelligente bici parcheggiato sms ":
            (mode==3?" ritardo tardi traffico bus minuti arrivo arrivero chiamare chiami chiamarmi richiamami richiamarmi sentirti ricarica batteria scarico scarica campo rete segnale prende arrivato rientrato casa posizione vediamo perso rimandare rimanda appuntamento aiuto grazie ringrazia ringraziamento ringraziare venire domani trovo ":
                " radio segnale frequenza messaggio antenna luna base lunare spazio satellite orbita astronauta terra mare faro porto nave spiaggia costa blackout citta fine mondo notte corrente buio cyberpunk nokia telefono futuro memoria gps ");
        String s=Brain.join(v,0,v.length);
        if(mode==2&&(s.equals("ciao")||s.equals("chi sei")||s.equals("come funzioni")||s.equals("presentati")||s.equals("come ti chiami")||s.equals("cosa sai fare")))return true;
        for(int i=0;i<v.length;i++)if(tags.indexOf(ReaderUI.cat(ReaderUI.cat(" ",v[i])," "))>=0)return true;
        return false;
    }
    static String display(String word){
        if(word.equals("sim")||word.equals("gps")||word.equals("fm")||word.equals("ram")||word.equals("txt"))return word.toUpperCase();
        if(word.equals("nokia")||word.equals("symbian")||word.equals("luna")||word.equals("terra")||word.equals("bluetooth")||word.equals("internet"))return upper(word);
        return word;
    }
    static String upper(String s){
        if(s.length()==0)return s;
        return ReaderUI.cat(s.substring(0,1).toUpperCase(),s.substring(1));
    }
    static boolean punct(char c){return ",.!?:;'".indexOf(c)>=0;}
    static void append(StringBuffer s,String word){
        int n=s.length();char prev=n==0?' ':s.charAt(n-1);
        boolean cap=n==0||prev=='.'||prev=='!'||prev=='?';
        if(n>0&&!punct(word.charAt(0))&&(prev!='\''||(n>2&&s.charAt(n-2)=='o'&&s.charAt(n-3)=='p')))s.append(' ');
        String w=display(word);
        s.append(cap?upper(w):w);
    }
    static String speed(int n,long time){
        if(time<=0)return "tempo non misurabile";
        long rate=10000L*n/time;
        if(rate==0)return "< 0,1 token/s";
        return new StringBuffer().append(rate/10).append(',').append(rate%10).append(" token/s").toString();
    }
    Reply info(){
        StringBuffer s=new StringBuffer("Transformer italiano a due strati. Genera un token per volta. Conosce pochi temi e può ripetersi o sbagliare.\n\n164.096 parametri\n738 token nel vocabolario\n64 token di contesto\n175 KiB su disco");
        if(status.length()>0){
            s.append("\n\nUltima prova\n").append(status).append("\nPrimo token dopo ").append(firstTime).append(" ms\nCaricamento iniziale ").append(loadTime).append(" ms");
            if(mem>0)s.append("\nVariazione heap al carico circa ").append(mem/1024).append(" KiB");
        }
        s.append("\n\nProva con il GPS, la radio, la memoria o Symbian. Per una bozza scrivi «messaggio ritardo 15 minuti». Per una storia scrivi «racconto sul mare».\n\nUsa Chiedi per documenti e calcoli. Dopo una domanda, Archivio ripete la ricerca nei testi e nelle schede. Con Variante puoi chiedere un altro testo e con Modifica puoi salvarlo come nota. La rete non legge i tuoi file.");
        return new Reply("Modello N1",s.toString(),"IA locale");
    }
    Reply generate(String prompt,int mode)throws IOException{
        if(mode<2||mode>4)mode=choose(prompt);
        String clean=strip(prompt,mode);
        String[] parts=meaning(clean,mode);
        if(mode==2){
            String q=Brain.join(parts,0,parts.length);
            if(q.equals("che modello hai")||q.equals("che modello sei")||q.equals("quanti parametri hai")||
               q.equals("quale modello usi")||q.equals("che modello usi")||q.equals("stato di n1"))return info();
        }
        if(!inScope(parts,mode)){
            if(mode!=2)return new Reply("Tema non previsto",mode==3?"Prova «messaggio sono in ritardo», «messaggio ho poca batteria» o «messaggio grazie per l’aiuto».":"Prova «racconto sulla radio», «racconto sulla Luna» o «racconto sul blackout».","N1 · Guida");
            return new Reply("Fuori dai temi di N1","Prova una domanda su GPS, mappe, radio o memoria. Per un testo scrivi «messaggio ritardo 15 minuti» o «racconto sulla Luna».\n\nPer una domanda tocca Archivio e cercala nelle schede e nei documenti. Per una nuova richiesta usa Genera.","N1 · Guida");
        }
        init();
        int[] tokens=new int[20];int n=1;tokens[0]=mode;
        String num=null;
        for(int i=0;i<parts.length;i++){
            String w=parts[i];int start=0,end=w.length();
            if(end==0)continue;
            boolean digit=true;
            for(int k=0;k<end;k++)if(w.charAt(k)<'0'||w.charAt(k)>'9')digit=false;
            if(digit){
                if(mode!=3)continue;
                if(num!=null||w.length()>3||w.startsWith("0")||w.equals("1")){
                    return new Reply("Una durata sola","Per un messaggio di ritardo indica un solo numero intero di minuti, da 2 a 999.","N1 · Guida");
                }
                num=w;
            }
            int id=digit?model.numeric:model.id(w);
            if(id==1){
                // Accent-aware retry with the unmodified letters of a word.
                if(w.equals("e"))id=model.id("è");
                if(w.equals("perche"))id=model.id("perché");
                if(w.equals("citta"))id=model.id("città");
            }
            if(id==1&&n>1&&tokens[n-1]==1)continue;
            if(n>=19)return new Reply("Domanda lunga","Usa al massimo 18 parole per la prova neurale.","N1 · Guida");
            tokens[n++]=id;
        }
        if(num!=null&&clean.indexOf("minut")<0)return new Reply("Indica i minuti","N1 usa un numero solo per i minuti di ritardo. Prova «messaggio arrivo tra 15 minuti».","N1 · Guida");
        tokens[n++]=Transformer.ANSWER;
        need=n;read=0;made=0;live="";
        long t0=System.currentTimeMillis();
        for(int i=0;i<n&&!stop;i++){
            model.forward(tokens[i],i,i==n-1);read=i+1;if((i&1)==0)redraw();
        }
        StringBuffer reply=new StringBuffer();boolean numberUsed=false;
        int previous=-1,repeat=0;
        while(!stop&&made<43&&n+made<64){
            int id=model.next(mode,num!=null&&!numberUsed,made);
            if(id==Transformer.EOS)break;
            if(id==previous)repeat++;else repeat=0;
            if(repeat>2)break;previous=id;
            String value=model.words[id];
            if(id==model.numeric){value=num;numberUsed=true;}
            trace[made]=id;
            append(reply,value);made++;
            live=reply.toString();if(made==1)firstTime=System.currentTimeMillis()-t0;
            redraw();
            if(!stop)model.forward(id,n+made-1,true);
        }
        if(stop)return null;
        ms=System.currentTimeMillis()-t0;
        status=new StringBuffer().append(made).append(" token generati in ").append(ms).append(" ms\n").append(speed(made,ms)).append(" inclusa la domanda").toString();
        last=prompt;lastMode=mode;
        String text=reply.toString().trim();
        if(text.length()<3||(num!=null&&!numberUsed))return new Reply("Generazione incerta","La bozza è incompleta. Prova con una frase più breve.","N1 · Guida");
        saved=text;
        Reply r=new Reply(mode==3?"Bozza di messaggio":mode==4?"Racconto":"Risposta di N1",text,"N1 · Testo generato");
        r.generated=true;
        r.meter=new StringBuffer().append(made).append(" token  /  ").append(speed(made,ms)).toString();
        return r;
    }
}
