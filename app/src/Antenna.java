import java.io.*;
import java.util.*;
import javax.microedition.io.Connector;
import javax.microedition.io.file.*;

/** Legge i satelliti da «Nightfalls GPS», il programma nativo in nativo/satelliti: a differenza di Java li riceve anche prima della prima posizione.
    I due si parlano con due file sulla microSD: qui si crea RICHIESTA, il programma riscrive RISPOSTA ogni secondo. */
final class Antenna {
    static final String RISPOSTA="satelliti.txt",RICHIESTA="satelliti.chiedi";private static final int RINNOVO=1200000,MUTO=8000;
    /** Stati scritti dal programma: 0 a riposo, 1 in ricerca, 2 posizione trovata, negativi per gli errori di Symbian. */
    int stato,usati;Vector visti=new Vector();private int numero=-1;private long cambio;
    /** Una riga: NF1;numero;stato;usati;id,elevazione,azimut,segnale;...;numero. Il numero ripetuto in fondo scarta le letture a meta'. */
    synchronized boolean leggi(String s,long adesso){
        String[] v=T.dividi(s.trim(),';');
        try{
            if(v.length<5||!v[0].equals("NF1")||!v[1].equals(v[v.length-1]))return false;
            int n=Integer.parseInt(v[1]),st=Integer.parseInt(v[2]),us=Integer.parseInt(v[3]);if(n==numero)return true;
            Vector k=new Vector();for(int i=4;i<v.length-1;i++){String[] c=T.dividi(v[i],',');if(c.length<4)return false;k.addElement(new int[]{Integer.parseInt(c[0]),Integer.parseInt(c[1]),Integer.parseInt(c[2]),Integer.parseInt(c[3])});}
            T.ordina(k,new Confronto(){public boolean prima(Object a,Object b){return ((int[])a)[3]>((int[])b)[3];}});
            // La prima lettura puo' essere rimasta da una volta precedente: il programma e' vivo solo se il numero cambia.
            if(numero>=0)cambio=adesso;numero=n;stato=st;usati=us;visti=k;return true;
        }catch(NumberFormatException e){return false;}
    }
    synchronized boolean viva(long adesso){return cambio>0&&adesso-cambio<MUTO;}
    /** Gira finche' il GPS e' acceso con la ricerca p. Torna subito se il programma non e' mai stato aperto. */
    void segui(Gps g,Object p){
        String r=null;FileConnection c=null;boolean chiesto=false;
        try{
            for(int i=0;i<20&&!g.ui.disco.cercata;i++)Thread.sleep(500);
            r=g.ui.disco.radice;if(r==null||!g.usa(p))return;
            c=Disco.apri(T.u(r,RISPOSTA),Connector.READ);if(!c.exists())return;
            long scritto=0,inizio=System.currentTimeMillis();
            while(g.usa(p)){
                long t=System.currentTimeMillis();
                if(t-scritto>RINNOVO||scritto==0){Disco.scriviIn(T.u(r,RICHIESTA),Disco.utf8(T.n(t)));chiesto=true;scritto=t;}
                InputStream f=null;try{f=c.openInputStream();byte[] b=new byte[1024];int n=0,k;while(n<b.length&&(k=f.read(b,n,b.length-n))>0)n+=k;leggi(new String(b,0,n),t);}catch(IOException e){}finally{if(f!=null)try{f.close();}catch(IOException e){}}
                g.aiuto(this,viva(t),t-inizio>MUTO+4000);Thread.sleep(1000);
            }
        }catch(Throwable e){}
        finally{Disco.chiudi(c);if(chiesto&&!g.acceso)Disco.elimina(T.u(r,RICHIESTA));}
    }
}
