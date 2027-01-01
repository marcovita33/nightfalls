import java.util.*;

/** Una scorta: quantita' all'ultimo aggiornamento, consumo al giorno e scadenza. Sta compatta in Voce.sotto. */
final class Scorta {
    static final long G=86400000L;static final int MAI=99999;
    double q,c;int scade;String un="pezzi";
    static Scorta da(Voce v){
        Scorta s=new Scorta();try{String[] a=T.dividi(v.sotto,'|');s.q=Double.parseDouble(a[0]);s.un=a[1];s.c=Double.parseDouble(a[2]);s.scade=Integer.parseInt(a[3]);}catch(RuntimeException e){}return s;
    }
    String scrivi(){return T.u(T.u(Double.toString(q),"|",un,"|"),Double.toString(c),"|",T.n(scade));}
    /** Quanto ne resta adesso. Se l'orologio e' tornato indietro non si inventa niente. */
    double resta(Voce v,long t){return Math.max(0,q-c*Math.max(0,t-v.data)/G);}
    /** Giorni interi. Un decimo di tolleranza: 12 litri a 4 al giorno restano 3 giorni anche un'ora dopo. */
    int giorni(Voce v,long t){double r=resta(v,t);return r<=0?0:c<=0?MAI:(int)Math.min(MAI,r/c+.1);}
    /** Giorni interi alla scadenza: 0 oggi, negativi se e' passata. */
    static int allaScadenza(int d,long t){return d==0?MAI:(int)((mezzogiorno(d)-mezzogiorno(oggi(t))+(mezzogiorno(d)>=mezzogiorno(oggi(t))?G/2:-G/2))/G);}
    static int oggi(long t){Calendar k=Calendar.getInstance();k.setTime(new Date(t));return k.get(Calendar.YEAR)*10000+(k.get(Calendar.MONTH)+1)*100+k.get(Calendar.DAY_OF_MONTH);}
    private static long mezzogiorno(int d){Calendar k=Calendar.getInstance();k.set(Calendar.DAY_OF_MONTH,1);k.set(Calendar.YEAR,d/10000);k.set(Calendar.MONTH,d/100%100-1);k.set(Calendar.DAY_OF_MONTH,d%100);k.set(Calendar.HOUR_OF_DAY,12);k.set(Calendar.MINUTE,0);k.set(Calendar.SECOND,0);k.set(Calendar.MILLISECOND,0);return k.getTime().getTime();}
    /** «12032027» oppure «032027», che vale fino a fine mese. 0 se la data non esiste. */
    static int data(String s){
        int n;try{n=Integer.parseInt(s);}catch(NumberFormatException e){return 0;}
        if(s.length()!=8&&s.length()!=6)return 0;int a=n%10000,m=n/10000%100,g=s.length()==8?n/1000000:0;
        if(a<2000||a>2099||m<1||m>12)return 0;int max=m==2?(a%4==0?29:28):m==4||m==6||m==9||m==11?30:31;if(s.length()==6)g=max;
        return g<1||g>max?0:a*10000+m*100+g;
    }
    static String mostra(int d){return T.u(T.due(d%100),"/",T.u(T.due(d/100%100),"/",T.n(d/10000)));}
    static String num(double v){String s=T.dec(v,v<10?2:v<100?1:0);if(s.indexOf(',')>0){while(s.endsWith("0"))s=s.substring(0,s.length()-1);if(s.endsWith(","))s=s.substring(0,s.length()-1);}return s;}
    static String giorni(int n){return n==1?"1 giorno":T.u(T.n(n)," giorni");}
    /** Fra quanti giorni bisogna occuparsene: fine o scadenza, quella che viene prima. */
    int urgenza(Voce v,long t){return Math.min(giorni(v,t),allaScadenza(scade,t));}
    String breve(Voce v,long t){int k=allaScadenza(scade,t),n=giorni(v,t);return resta(v,t)<=0?"finita":n==0&&k>=0?"meno di 1 giorno":k<0?"scaduta":k==0?"scade oggi":Math.min(k,n)==MAI?"":giorni(Math.min(k,n));}
    String riga(Voce v,long t){String s=T.u(num(resta(v,t))," ",un);return scade>0&&allaScadenza(scade,t)<=giorni(v,t)?T.u(s,", scade ",mostra(scade)):c>0?T.u(s,", ",num(c)," al giorno"):s;}
    /** Per l'AI e per il file esportato. */
    static String testo(Voce v){
        long t=System.currentTimeMillis();Scorta s=da(v);int n=s.giorni(v,t);StringBuffer b=new StringBuffer("Scorta: restano ");b.append(num(s.resta(v,t))).append(' ').append(s.un);
        if(s.c>0)b.append(", con ").append(num(s.c)).append(" al giorno bastano ").append(n==0?"meno di 1 giorno":giorni(n));if(s.scade>0)b.append(s.allaScadenza(s.scade,t)<0?", scadenza passata il ":", scadenza ").append(mostra(s.scade));
        return b.append('.').toString();
    }
    /** Una riga su cosa sta per finire o scadere, oppure null. */
    static String avviso(Memoria m){
        long t=System.currentTimeMillis();int n=0,min=MAI;Voce p=null;
        for(int i=0;i<m.voci.size();i++){Voce v=(Voce)m.voci.elementAt(i);if(v.tipo!=Voce.SCORTA)continue;int g=da(v).urgenza(v,t);if(g>3)continue;n++;if(p==null||g<min){min=g;p=v;}}
        if(p==null)return null;String s=T.u("Scorte: ",p.titolo,", ",da(p).breve(p,t));return n==1?T.u(s,"."):T.u(s,n==2?". Controlla anche un'altra voce.":T.u(". Controlla anche altre ",T.n(n-1)," voci."));
    }
}
