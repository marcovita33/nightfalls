import java.util.Vector;
import java.util.Enumeration;
import java.io.*;
import javax.microedition.io.Connector;
import javax.microedition.io.file.*;
import javax.microedition.rms.*;

/** File import and export use a user-selected file or destination folder. */
final class Files {
    static boolean ok(String name) {
        String s=name.toLowerCase();
        return name.endsWith("/")||s.endsWith(".txt")||s.endsWith(".md")||s.endsWith(".csv");
    }
    static Vector scan(String folder)throws IOException {
        Vector files=new Vector();FileConnection c=null;
        try{
            Enumeration e;
            if(folder.length()==0)e=FileSystemRegistry.listRoots();
            else{
                c=(FileConnection)Connector.open(ReaderUI.cat("file:///",folder),Connector.READ);
                e=c.list();
            }
            while(e.hasMoreElements()){
                String name=(String)e.nextElement();
                if(ok(name))files.addElement(name);
            }
        }finally{if(c!=null)c.close();}
        return files;
    }
    static String export(Book b,int doc,String folder)throws IOException{
        if(folder.length()==0||!folder.endsWith("/")||doc<0||doc>=b.docs.length)throw new IOException("Scegli una cartella.");
        String filename=new StringBuffer().append("Blackout-").append(System.currentTimeMillis()).append(".txt").toString();
        String full=ReaderUI.cat(folder,filename);
        FileConnection c=(FileConnection)Connector.open(ReaderUI.cat("file:///",full),Connector.READ_WRITE);
        try{
            if(c.exists())throw new IOException("Il file esiste già. Riprova.");
            c.create();OutputStream os=c.openOutputStream();
            try{
                if(b.ids[doc]==0)os.write(ReaderUI.cat(b.docs[doc],"\r\n\r\n").getBytes("UTF-8"));
                for(int i=b.first[doc];i<b.first[doc+1];i++){
                    if(i>b.first[doc])os.write("\r\n\r\n".getBytes("UTF-8"));
                    if(b.ids[doc]==0)os.write(ReaderUI.cat(b.title[i],"\r\n").getBytes("UTF-8"));
                    if(b.docs[doc].startsWith("Luogo · "))os.write(ReaderUI.cat(b.docs[doc],"\r\n").getBytes("UTF-8"));
                    os.write(b.body[i].getBytes("UTF-8"));
                }
                if(b.ids[doc]==0)os.write(ReaderUI.cat("\r\n\r\n",b.source[doc]).getBytes("UTF-8"));
                os.flush();
            }finally{os.close();}
        }finally{c.close();}
        return full;
    }
    static String read(String path)throws IOException{
        FileConnection c=(FileConnection)Connector.open(ReaderUI.cat("file:///",path),Connector.READ);
        try{
            long n=c.fileSize();if(n<1||n>163840)throw new IOException("Scegli un file da 1 byte a 160 KiB.");
            byte[] data=new byte[(int)n];
            DataInputStream d=c.openDataInputStream();
            try{d.readFully(data);}finally{d.close();}
            String s=new String(data,"UTF-8");
            if(s.indexOf('\u0000')>=0||s.indexOf('\ufffd')>=0)throw new IOException("Usa testo semplice in UTF-8.");
            if(s.length()>0&&s.charAt(0)=='\ufeff')s=s.substring(1);
            return s;
        }finally{c.close();}
    }
}
final class Personal {
    static final String STORE="testi1";
    static final int CAP=491520;
    static String clean(String s){
        StringBuffer t=new StringBuffer();
        int nl=0;
        for(int i=0;i<s.length();i++){
            char c=s.charAt(i);
            if(c=='\r'&&i+1<s.length()&&s.charAt(i+1)=='\n')continue;
            if(c=='\r')c='\n';
            if(c=='\n'){if(++nl<=2)t.append(c);}
            else{nl=0;t.append(c=='\t'?' ':c);}
        }
        return t.toString().trim();
    }
    static void append(Book b,int rec,String name,String text,boolean note){
        Vector v=new Vector();
        int i=0;while(i<text.length()){
            int end=Math.min(text.length(),i+1150);
            if(end<text.length()){
                int p=text.lastIndexOf('\n',end-1);
                if(p<i+420)p=text.lastIndexOf('.',end-1);
                if(p<i+500)p=text.lastIndexOf(' ',end-1);
                if(p>i+380)end=p+1;
                if(text.charAt(end-1)>=0xd800&&text.charAt(end-1)<=0xdbff)end--;
            }
            String part=text.substring(i,end).trim();i=end;
            if(part.length()>0)v.addElement(part);
        }
        int d=b.docs.length,n=b.n,m=n+v.size();
        String[] docs=new String[d+1],src=new String[d+1],title=new String[m],body=new String[m];
        int[] first=new int[d+2],parent=new int[m],ids=new int[d+1];
        boolean[] saved=new boolean[m];
        System.arraycopy(b.docs,0,docs,0,d);System.arraycopy(b.source,0,src,0,d);
        System.arraycopy(b.first,0,first,0,d+1);System.arraycopy(b.ids,0,ids,0,d);
        System.arraycopy(b.title,0,title,0,n);System.arraycopy(b.body,0,body,0,n);
        System.arraycopy(b.parent,0,parent,0,n);System.arraycopy(b.marked,0,saved,0,n);
        docs[d]=name;ids[d]=rec;
        src[d]=note?"Nota personale salvata in BLACKOUT.":ReaderUI.cat("Testo locale · ",name);
        first[d+1]=m;
        for(int k=n;k<m;k++){
            String s=(String)v.elementAt(k-n);body[k]=s;parent[k]=d;
            int x=s.indexOf('\n');
            String heading=(x>0&&x<72)?s.substring(0,x):ReaderUI.cat("Parte ",ReaderUI.frac(k-n+1,m-n));
            title[k]=note?"Nota personale":heading;
        }
        b.docs=docs;b.source=src;b.ids=ids;b.first=first;b.parent=parent;b.title=title;
        b.body=body;b.marked=saved;b.n=m;b.pick=new int[m];b.target=new int[m];
    }
    static void load(Book b){
        RecordStore s=null;RecordEnumeration records=null;
        try{
            s=RecordStore.openRecordStore(STORE,false);records=s.enumerateRecords(null,null,false);
            int[] ids=new int[records.numRecords()];int j=0;
            while(records.hasNextElement()){
                int x=records.nextRecordId(),a=j++;
                while(a>0&&ids[a-1]>x){ids[a]=ids[a-1];a--;}ids[a]=x;
            }
            for(int i=0;i<j;i++){
                byte[] raw=s.getRecord(ids[i]);b.used+=raw.length;
                int p=1;while(p<raw.length&&raw[p]!=10)p++;
                if(p>=raw.length-1)continue;
                append(b,ids[i],new String(raw,1,p-1,"UTF-8"),new String(raw,p+1,raw.length-p-1,"UTF-8"),raw[0]==1);
            }
        }catch(RecordStoreNotFoundException e){}catch(Exception e){b.storageError=true;}
        finally{if(records!=null)records.destroy();try{if(s!=null)s.closeRecordStore();}catch(Exception e){}}
    }
    static void add(Book b,String name,String text,boolean note)throws Exception{
        name=name.replace('\n',' ').replace('\r',' ').trim();text=clean(text);
        if(name.length()==0||text.length()==0)throw new IOException("Il testo è vuoto.");
        if(name.length()>90)name=name.substring(0,90);
        byte[] raw=new StringBuffer().append(note?(char)1:(char)2).append(name).append('\n').append(text).toString().getBytes("UTF-8");
        if(raw.length+b.used>CAP||b.docs.length>=100||b.n>=1000)throw new IOException("Archivio pieno. Rimuovi prima una copia locale.");
        RecordStore s=RecordStore.openRecordStore(STORE,true);
        int rec;
        try{rec=s.addRecord(raw,0,raw.length);}finally{s.closeRecordStore();}
        append(b,rec,name,text,note);b.used+=raw.length;
    }
    static void drop(Book b,int doc)throws Exception{
        int rec=b.ids[doc];if(rec==0)return;
        RecordStore s=RecordStore.openRecordStore(STORE,false);
        try{s.deleteRecord(rec);}finally{s.closeRecordStore();}
    }
}
