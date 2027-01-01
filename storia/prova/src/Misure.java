import java.util.*;
import java.io.*;
import javax.microedition.io.Connector;
import javax.microedition.io.file.*;
import javax.microedition.lcdui.*;

/** Prove che non chiedono la posizione. Ogni riga del rapporto è breve per stare in una foto. */
final class Misure {
    final Schermo ui;
    static int somma;static float sommaF;
    Misure(Schermo s){ui=s;}
    static String prop(String k){try{String s=System.getProperty(k);return s==null?"no":s;}catch(Throwable t){return "vietato";}}

    // Milioni di moltiplicazioni al secondo, per dieci.
    static long interi(int righe,int colonne){
        byte[] a=new byte[righe*colonne];int[] q=new int[colonne];
        for(int i=0;i<a.length;i++)a[i]=(byte)(i*31);for(int i=0;i<colonne;i++)q[i]=i*97-4000;
        long t0=System.currentTimeMillis(),t;long fatte=0;int tot=0;
        do{
            int p=0;
            for(int j=0;j<righe;j++){
                int s=0;
                for(int i=0;i<colonne;i+=8){
                    s+=a[p]*q[i]+a[p+1]*q[i+1]+a[p+2]*q[i+2]+a[p+3]*q[i+3]
                      +a[p+4]*q[i+4]+a[p+5]*q[i+5]+a[p+6]*q[i+6]+a[p+7]*q[i+7];p+=8;
                }
                tot+=s;
            }
            fatte+=a.length;t=System.currentTimeMillis()-t0;
        }while(t<1500);
        somma=tot;return fatte/100/t;
    }
    static long virgola(){
        float[] a=new float[4096],b=new float[4096];
        for(int i=0;i<4096;i++){a[i]=i*.001f;b[i]=1-i*.0001f;}
        long t0=System.currentTimeMillis(),t,fatte=0;float s=0;
        do{for(int i=0;i<4096;i++)s+=a[i]*b[i];fatte+=4096;t=System.currentTimeMillis()-t0;}while(t<1200);
        sommaF=s;return fatte/100/t;
    }
    void telefono(){
        Vector r=new Vector();
        r.addElement(Testo.u("Tel ",prop("microedition.platform")));
        r.addElement(new StringBuffer("Posizione ").append(prop("microedition.location.version")).append("  File ").append(prop("microedition.io.file.FileConnection.version")).append("  Sensori ").append(prop("microedition.sensor.version")).toString());
        r.addElement(new StringBuffer("Batteria ").append(prop("com.nokia.mid.batterylevel")).append("  Rete ").append(prop("com.nokia.mid.networksignal")).toString());
        ui.stato("Velocità di calcolo");
        long piccola=interi(192,64),grande=interi(512,512);
        r.addElement(new StringBuffer("Calcolo ").append(Testo.dec(piccola)).append(" / ").append(Testo.dec(grande)).append(" M/s").toString());
        r.addElement(new StringBuffer("Virgola ").append(Testo.dec(virgola())).append(" M/s").toString());
        ui.stato("Disegno delle mappe");
        try{mappe(r);}catch(Throwable t){r.addElement(Testo.u("Mappe errore ",t.toString()));}
        ui.stato("Memoria disponibile");
        Runtime rt=Runtime.getRuntime();System.gc();
        long tot=rt.totalMemory(),lib=rt.freeMemory();
        byte[][] pezzi=new byte[128][];int n=0;
        try{while(n<128){pezzi[n]=new byte[262144];n++;}}catch(Throwable t){}
        long dopo=rt.totalMemory();
        for(int i=0;i<128;i++)pezzi[i]=null;pezzi=null;System.gc();
        r.addElement(new StringBuffer("Memoria ").append(Testo.dec(n*10L/4)).append(n==128?" MB o più":" MB").append("  heap ").append(tot/1024).append('>').append(dopo/1024).append(" libera ").append(lib/1024).toString());
        ui.righe[0]=r;
    }
    void mappe(Vector r)throws IOException{
        long t0=System.currentTimeMillis(),t;int k=0;
        do{Image.createImage("/tessera.png");k++;t=System.currentTimeMillis()-t0;}while(t<1200);
        long png=t*10/k;
        Image tess=Image.createImage("/tessera.png"),fuori=Image.createImage(360,640);Graphics g=fuori.getGraphics();
        t0=System.currentTimeMillis();k=0;
        do{for(int y=0;y<640;y+=256)for(int x=0;x<360;x+=256)g.drawImage(tess,x,y,Graphics.TOP|Graphics.LEFT);k++;t=System.currentTimeMillis()-t0;}while(t<1000);
        long blit=t*10/k;
        Random z=new Random(5230);int[] p=new int[2000];for(int i=0;i<2000;i++)p[i]=Math.abs(z.nextInt())%360;
        g.setColor(0xB9FF00);t0=System.currentTimeMillis();k=0;
        do{for(int i=0;i<1996;i+=2)g.drawLine(p[i],p[i+1],(p[i]+p[i+2]%24),(p[i+1]+p[i+3]%24));k+=998;t=System.currentTimeMillis()-t0;}while(t<1000);
        r.addElement(new StringBuffer("Mappe tessera ").append(Testo.dec(png)).append(" ms  schermo ").append(Testo.dec(blit)).append(" ms").toString());
        r.addElement(new StringBuffer("Linee ").append(k*1000L/t).append("/s  Fluidità ").append(ui.fluidita()).append(" fps").toString());
    }

    static String cartella;
    static FileConnection apri(String url,int modo)throws IOException{return (FileConnection)Connector.open(url,modo);}
    static void chiudi(FileConnection c){try{if(c!=null)c.close();}catch(IOException e){}}
    static String scheda(){
        String s=prop("fileconn.dir.memorycard");if(s.startsWith("file:"))return s;
        Enumeration e=FileSystemRegistry.listRoots();
        while(e.hasMoreElements()){String x=(String)e.nextElement();if(x.toUpperCase().startsWith("E:"))return Testo.u("file:///",x);}
        return null;
    }
    static void prepara()throws IOException{
        if(cartella!=null)return;
        String s=scheda();if(s==null)throw new IOException("nessuna microSD trovata");
        String dir=Testo.u(s,"Nightfalls/");FileConnection c=apri(dir,Connector.READ_WRITE);
        try{if(!c.exists())c.mkdir();}finally{chiudi(c);}
        cartella=dir;
    }
    void microsd(){
        Vector r=new Vector();FileConnection c=null;
        try{
            ui.stato("Cerco la microSD");prepara();r.addElement(Testo.u("Scheda ",cartella.substring(8)));
            ui.stato("Scrittura e lettura");
            c=apri(Testo.u(cartella,"prova.bin"),Connector.READ_WRITE);
            if(c.exists())c.delete();
            r.addElement(new StringBuffer("Spazio ").append(c.availableSize()/1048576).append(" liberi su ").append(c.totalSize()/1048576).append(" MB").toString());
            c.create();byte[] b=new byte[32768];for(int i=0;i<b.length;i++)b[i]=(byte)i;
            long t0=System.currentTimeMillis();OutputStream o=c.openOutputStream();
            try{for(int i=0;i<64;i++)o.write(b);o.flush();}finally{o.close();}
            long scr=Math.max(1,System.currentTimeMillis()-t0);
            t0=System.currentTimeMillis();InputStream in=c.openInputStream();int n=0,x;
            try{while((x=in.read(b))>0)n+=x;}finally{in.close();}
            long let=Math.max(1,System.currentTimeMillis()-t0);
            r.addElement(new StringBuffer("Scrive ").append(2048000L/scr).append("  legge ").append(n/1024*1000L/let).append(" KB/s").toString());
            ui.stato("Ricerca nell'archivio");
            t0=System.currentTimeMillis();boolean giusto=true;
            for(int i=0;i<10;i++){
                in=c.openInputStream();
                try{long da=200000L*i+77,resta=da;while(resta>0){long s=in.skip(resta);if(s<=0)throw new IOException("salto");resta-=s;}
                    int v=in.read();if(v!=((int)(da%32768)&255))giusto=false;}finally{in.close();}
            }
            r.addElement(new StringBuffer("Salto ").append((System.currentTimeMillis()-t0)/10).append(" ms ").append(giusto?"ok":"ERRATO").toString());
        }catch(SecurityException e){r.addElement("microSD permesso negato");}
        catch(Throwable e){r.addElement(Testo.u("microSD errore ",e.toString()));}
        finally{try{if(c!=null&&c.exists())c.delete();}catch(Throwable e){}chiudi(c);}
        ui.righe[1]=r;
    }
    String salva(String testo){
        FileConnection c=null;
        try{
            prepara();String nome="prova-nightfalls.txt";c=apri(Testo.u(cartella,nome),Connector.READ_WRITE);
            if(c.exists())c.truncate(0);else c.create();
            OutputStream o=c.openOutputStream();try{o.write(testo.getBytes("UTF-8"));o.flush();}finally{o.close();}
            return Testo.u("Salvato: ",Testo.u(cartella.substring(8),nome));
        }catch(Throwable e){return "Non salvato. Fotografa questa schermata.";}
        finally{chiudi(c);}
    }
}
