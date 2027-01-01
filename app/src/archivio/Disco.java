import java.io.*;
import java.util.*;
import javax.microedition.io.Connector;
import javax.microedition.io.file.*;

/** microSD. Ogni apertura puo' far comparire una richiesta di permesso: se ne fanno il meno possibile. */
final class Disco {
    /** Cartella Nightfalls/ sulla microSD, con la barra finale, oppure null. */
    String radice,scheda;boolean cercata;
    void cerca(){
        try{
            String s=null;try{s=System.getProperty("fileconn.dir.memorycard");}catch(Throwable e){}
            if(s==null||!s.startsWith("file:")){
                s=null;String[] v={"E:","F:"};
                for(int i=0;i<2&&s==null;i++){Enumeration e=FileSystemRegistry.listRoots();while(e.hasMoreElements()){String x=(String)e.nextElement();if(x.toUpperCase().startsWith(v[i]))s=T.u("file:///",x);}}
            }
            if(s!=null){if(!s.endsWith("/"))s=T.u(s,"/");scheda=s;radice=T.u(s,"Nightfalls/");}
        }catch(Throwable e){}cercata=true;
    }
    static FileConnection apri(String url,int modo)throws IOException{return (FileConnection)Connector.open(url,modo);}
    static void chiudi(FileConnection c){try{if(c!=null)c.close();}catch(IOException e){}}
    /** Contenuto di una cartella; le sottocartelle finiscono con la barra. null = elenco delle memorie. */
    static Vector elenco(String url)throws IOException{
        Vector v=new Vector();Enumeration e;FileConnection c=null;
        try{
            if(url==null)e=FileSystemRegistry.listRoots();else{c=apri(url,Connector.READ);e=c.list();}
            while(e.hasMoreElements())v.addElement(e.nextElement());
        }finally{chiudi(c);}
        T.ordina(v,new Confronto(){public boolean prima(Object a,Object b){
            String x=(String)a,y=(String)b;boolean p=x.endsWith("/"),q=y.endsWith("/");return p!=q?p:x.toLowerCase().compareTo(y.toLowerCase())<0;}});
        return v;
    }
    static byte[] leggi(String url,int max)throws IOException{
        FileConnection c=apri(url,Connector.READ);DataInputStream d=null;
        try{long n=c.fileSize();if(n<0)throw new IOException("il file non esiste");if(n>max)throw new IOException(T.u("il file supera ",T.n(max/1024)," KB"));byte[] b=new byte[(int)n];d=c.openDataInputStream();d.readFully(b);return b;}
        finally{if(d!=null)d.close();chiudi(c);}
    }
    String scrivi(String nome,byte[] b)throws IOException{
        if(radice==null)throw new IOException("non trovo la microSD");
        FileConnection c=apri(radice,Connector.READ_WRITE);try{if(!c.exists())c.mkdir();}finally{chiudi(c);}
        int p=nome.indexOf('/');if(p>0){c=apri(T.u(radice,nome.substring(0,p+1)),Connector.READ_WRITE);try{if(!c.exists())c.mkdir();}finally{chiudi(c);}}
        scriviIn(T.u(radice,nome),b);return T.u("Nightfalls/",nome);
    }
    static void scriviIn(String url,byte[] b)throws IOException{
        FileConnection c=apri(url,Connector.READ_WRITE);OutputStream o=null;
        try{if(c.exists())c.truncate(0);else c.create();o=c.openOutputStream();o.write(b);o.flush();}finally{if(o!=null)o.close();chiudi(c);}
    }
    static void elimina(String url){FileConnection c=null;try{c=apri(url,Connector.READ_WRITE);if(c.exists())c.delete();}catch(Throwable e){}finally{chiudi(c);}}
    /** UTF-8 se il testo e' valido, altrimenti la codifica di Windows. */
    static String testo(byte[] b){
        int i=b.length>2&&(b[0]&255)==0xEF&&(b[1]&255)==0xBB?3:0;StringBuffer s=new StringBuffer(b.length);
        while(i<b.length){
            int c=b[i++]&255;
            if(c<128){if(c!='\r')s.append((char)c);continue;}
            int k=c>=0xF0?3:c>=0xE0?2:c>=0xC2?1:0,v=k==3?c&7:k==2?c&15:c&31;boolean ok=k>0&&i+k<=b.length;
            for(int j=0;ok&&j<k;j++){int q=b[i+j]&255;if((q&0xC0)!=0x80)ok=false;v=v<<6|q&63;}
            if(ok){i+=k;s.append(v>0xFFFF?'?':(char)v);}
            else s.append(c==0x92||c==0x91?'\u2019':c==0x93||c==0x94?'"':c==0x80?'\u20ac':c==0x85?'\u2026':c==0x96||c==0x97?'-':(char)c);
        }
        return s.toString();
    }
    static byte[] utf8(String s){
        ByteArrayOutputStream o=new ByteArrayOutputStream(s.length()+64);
        for(int i=0;i<s.length();i++){char c=s.charAt(i);if(c<128)o.write(c);else if(c<2048){o.write(192|c>>6);o.write(128|c&63);}else{o.write(224|c>>12);o.write(128|c>>6&63);o.write(128|c&63);}}
        return o.toByteArray();
    }
}
