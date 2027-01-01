import java.io.*;
import javax.microedition.io.Connector;
import javax.microedition.io.file.*;

/** Comanda la radio FM con «Nightfalls GPS» (nativo/satelliti/radio.cpp): Java non ha il sintonizzatore, il programma nativo si'.
    Qui si scrive RICHIESTA, un comando alla volta con un numero sempre nuovo; il programma riscrive RISPOSTA piu' volte al secondo.
    Frequenze: centinaia di Hz verso l'app, Hz nei file. */
final class RadioNativa implements Sintonia {
    private static final String RISPOSTA="radio.txt",RICHIESTA="radio.chiedi";private static final int CERCA=1,VAI=2,VOLUME=3,SENZA_AURICOLARI=-12056,FUORI_LINEA=-12058;
    private final Disco disco;private int numero=(int)(System.currentTimeMillis()/1000%100000000)*10;private boolean chiesto;
    int stato,fatto,esito,frequenza,forza,minima,massima;String nome="";
    RadioNativa(Disco d){disco=d;}
    /** NFR1;giro;stato;antenna;fatto;esito;frequenza;segnale;minima;massima;suona;nome;giro. Il numero ripetuto in fondo scarta le letture a meta'. */
    boolean leggi(String s){
        String[] v=T.dividi(s.trim(),';');
        try{
            if(v.length!=13||!v[0].equals("NFR1")||!v[1].equals(v[12]))return false;
            int st=Integer.parseInt(v[2]),fa=Integer.parseInt(v[4]),es=Integer.parseInt(v[5]),fr=Integer.parseInt(v[6]),fo=Integer.parseInt(v[7]),mi=Integer.parseInt(v[8]),ma=Integer.parseInt(v[9]);
            stato=st;fatto=fa;esito=es;frequenza=fr;forza=fo;minima=mi;massima=ma;nome=v[11].trim();return true;
        }catch(NumberFormatException e){return false;}
    }
    private boolean leggi()throws IOException{
        FileConnection c=Disco.apri(T.u(disco.radice,RISPOSTA),Connector.READ);InputStream f=null;
        try{if(!c.exists())return false;f=c.openInputStream();byte[] b=new byte[256];int n=0,k;while(n<b.length&&(k=f.read(b,n,b.length-n))>0)n+=k;return leggi(new String(b,0,n));}
        finally{if(f!=null)f.close();Disco.chiudi(c);}
    }
    static String riga(int numero,int comando,int valore){return T.u(T.u(T.n(numero),";",T.n(comando),";"),T.u(T.n(valore),";",T.n(numero),";"));}
    private void scrivi(int comando,int valore)throws Exception{
        numero++;byte[] b=Disco.utf8(riga(numero,comando,valore));
        // Il programma potrebbe stare leggendo proprio adesso: si riprova.
        for(int i=0;;i++)try{Disco.scriviIn(T.u(disco.radice,RICHIESTA),b);chiesto=true;return;}catch(IOException e){if(i==4)throw e;Thread.sleep(120);}
    }
    /** Aspetta che il comando sia concluso. false = tempo scaduto. */
    private boolean aspetta(int secondi)throws Exception{
        long fine=System.currentTimeMillis()+secondi*1000L;
        while(System.currentTimeMillis()<fine){Thread.sleep(250);try{if(leggi()&&fatto==numero)return true;}catch(IOException e){}}
        return false;
    }
    public void apri()throws Exception{
        for(int i=0;i<20&&!disco.cercata;i++)Thread.sleep(500);
        if(disco.radice==null)throw new IOException("manca la microSD");
        FileConnection c=Disco.apri(T.u(disco.radice,Antenna.RISPOSTA),Connector.READ);try{if(!c.exists())throw new IOException("manca Nightfalls GPS");}finally{Disco.chiudi(c);}
        scrivi(0,0);if(aspetta(10))return;
        // Lo stato conta solo se il programma sta scrivendo adesso: un file vecchio puo' contenere un errore di ieri.
        if(!viva())throw new IOException("il programma non risponde");
        if(stato==SENZA_AURICOLARI)throw new IllegalStateException("Collega gli auricolari");
        if(stato==FUORI_LINEA)throw new IllegalStateException("Togli il profilo Offline");
        throw new IOException(T.n(stato));
    }
    private boolean viva()throws Exception{
        String a=giro();for(int i=0;i<8;i++){Thread.sleep(250);if(!a.equals(giro()))return leggi();}return false;
    }
    private String giro()throws IOException{byte[] b;try{b=Disco.leggi(T.u(disco.radice,RISPOSTA),1024);}catch(IOException e){return "";}return new String(b);}
    public int minima(){return minima>0?minima/100:875000;} public int massima(){return massima>0?massima/100:1080000;}
    public int cerca(int da)throws Exception{scrivi(CERCA,da*100);if(!aspetta(40))throw new IOException("tempo scaduto");return esito==0?frequenza/100:0;}
    public int vai(int f){try{scrivi(VAI,f*100);return aspetta(10)&&esito==0?frequenza/100:0;}catch(Exception e){return 0;}}
    public int segnale(){try{leggi();}catch(IOException e){}return forza;}
    public String nome(){try{leggi();}catch(IOException e){}return nome;}
    public boolean volume(int p){try{scrivi(VOLUME,p);return aspetta(5)&&esito==0;}catch(Exception e){return false;}}
    public void chiudi(){if(chiesto)Disco.elimina(T.u(disco.radice,RICHIESTA));chiesto=false;}
}
