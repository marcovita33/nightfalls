import java.util.Vector;

/** Compact passage ranker. Trained coefficients are shared with the desktop training harness. */
final class Rank {
    static final String STOP=" a ad al alla alle ai agli all dei degli delle della dello di da d del dal dalla da dell il le i gli la lo l o ed e in per come che cosa quale quali quando chi era erano sono si essere me mi ci a con un una uno ho ha sul sulla su nel nella ne perche spiega spiegami dimmi sai sai cerca vorrei sapere puoi potrei devo si fa faccio fare questo questa quanto quanti quante quanta dove posso serve servono usare funziona funziona funziona vuoi mio mia mia tuo tua sto significato definisci dei tra c senza se da non un altro usare c cos aiuta qual posso fatto informazione informazioni puoi c spiegare ecco mio e stato rispondi del qual quale cui trova trovato ho salvato sta stanno andare ";
    static String stem(String w){
        if(w.startsWith("auricolar")||w.startsWith("cuffi"))return "auricolar";
        if(w.startsWith("satellit"))return "satellit";
        if(w.startsWith("agganc")||w.startsWith("ricev")||w.startsWith("ricezion"))return "ricezion";
        if(w.startsWith("tacch")||w.startsWith("barr"))return "barr";
        if(w.startsWith("connett")||w.startsWith("conness"))return "conness";
        if(w.startsWith("trasfer")||w.startsWith("inviar")||w.startsWith("invio"))return "trasfer";
        if(w.startsWith("mapp")||w.startsWith("cartografi"))return "mapp";
        if(w.startsWith("accurat")||w.startsWith("precisi"))return "precis";
        if(w.equals("auto")||w.equals("macchina")||w.equals("automobile"))return "macchin";
        if(w.equals("computer"))return "pc";
        if(w.equals("chiavi")||w.equals("chiave"))return "chiav";
        int n=w.length();
        return n>=4&&"aeio".indexOf(w.charAt(n-1))>=0?w.substring(0,n-1):w;
    }
    static String[] terms(String text){
        String[] in=Book.tokens(text);Vector v=new Vector();
        for(int i=0;i<in.length;i++){
            String w=in[i];if(STOP.indexOf(ReaderUI.cat(ReaderUI.cat(" ",w)," "))>=0)continue;
            String z=stem(w);if(!v.contains(z))v.addElement(z);
        }
        String[] out=new String[v.size()];v.copyInto(out);return out;
    }
    static String blob(String t){
        String[] words=Book.tokens(t);StringBuffer out=new StringBuffer(" ");
        for(int i=0;i<words.length;i++)out.append(stem(words[i])).append(' ');
        return out.toString();
    }
    static int[] features(String[] q,String inDoc,String inTitle,String p,boolean own,boolean quantity){
        int score=0,doc=0,title=0,any=0,miss=0,order=0,prev=-1;
        for(int i=0;i<q.length;i++){
            String w=ReaderUI.cat(ReaderUI.cat(" ",q[i])," ");
            int idx=p.indexOf(w);boolean d=inDoc.indexOf(w)>=0,h=inTitle.indexOf(w)>=0;
            if(d)doc++;
            if(h)title++;
            if(idx>=0){score++;if(prev>=0&&idx>prev&&idx-prev<48)order++;prev=idx;}
            if(idx>=0||d||h)any++;
            else miss++;
        }
        int n=Math.max(1,q.length);
        boolean number=false;
        if(quantity){
            for(int i=0;i<p.length();i++)if(p.charAt(i)>='0'&&p.charAt(i)<='9'){number=true;break;}
            if(!number&& (p.indexOf(" quattro ")>=0||p.indexOf(" tre ")>=0||p.indexOf(" due ")>=0))number=true;
        }
        return new int[]{score*100/n,doc*100/n,title*100/n,any*100/n,Math.min(3,score)*50,order>0?100:0,own?100:0,number?100:0,miss==0?100:0};
    }
    static int weighted(int[] x){
        int[] weights={43,12,27,83,5,15,11,7,-30};
        int r=-7341;for(int i=0;i<x.length;i++)r+=x[i]*weights[i];
        return r;
    }
}
