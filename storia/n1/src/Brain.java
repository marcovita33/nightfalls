import java.io.*;
final class Reply {
    String title,body,source;
    int doc=-1,at;boolean generated;String archive,meter;
    Reply(String t,String s,String from){title=t;body=s;source=from;}
}
final class Brain {
    Book b;int[] lookup;String size="",caps="";
    Brain(Book book){
        b=book;
        try{
            DataInputStream in=data("stats");
            try{size=b.field(in);caps=b.field(in);}finally{in.close();}
        }catch(Exception e){}
    }
    DataInputStream data(String file)throws IOException{
        InputStream s=getClass().getResourceAsStream(ReaderUI.cat("/",file));
        if(s==null)throw new IOException();
        return new DataInputStream(s);
    }
    static int hash(String key){
        int code=0;
        for(int i=0;i<key.length();i++)code=(31*code+key.charAt(i))&0x7fffffff;
        return (code*0x45d9f3b) & 0x7fffffff;
    }
    void fill()throws IOException{
        DataInputStream d=data("lookup");
        try{
            int n=d.readInt();int[] a=new int[n];
            byte[] buf=new byte[4096];int i=0;
            while(i<n){
                int to=Math.min(n-i,buf.length/4)*4;d.readFully(buf,0,to);
                for(int j=0;j<to;j+=4)a[i++]=(buf[j]<<24)|((buf[j+1]&255)<<16)|((buf[j+2]&255)<<8)|(buf[j+3]&255);
            }
            lookup=a;
        }finally{d.close();}
    }
    Reply fetch(String key)throws IOException{
        if(key.length()<2)return null;
        if(lookup==null)fill();
        int h=hash(key),l=0,r=lookup.length;
        while(l<r){int m=(l+r)/2;if(lookup[m]<h)l=m+1;else r=m;}
        if(l>=lookup.length||lookup[l]!=h)return null;
        DataInputStream in=data(ReaderUI.cat("d",Integer.toString(h>>>24)));
        try{
            int n=in.readUnsignedShort();
            for(int i=0;i<n;i++){
                int code=in.readInt(),len=in.readUnsignedShort();
                if(code>h)return null;
                if(code==h){
                    String k=b.field(in),t=b.field(in),s=b.field(in),src=b.field(in);
                    if(k.equals(key))return new Reply(t,s,src);
                }else{while(len>0){int x=in.skipBytes(len);if(x<=0){in.readByte();x=1;}len-=x;}}
            }
        }finally{in.close();}
        return null;
    }
    static boolean has(String q,String padded){return q.indexOf(padded)>=0;}
    static String join(String[] v,int pos,int len){
        StringBuffer s=new StringBuffer();
        for(int i=pos;i<pos+len;i++){if(s.length()>0)s.append(' ');s.append(v[i]);}
        return s.toString();
    }
    Reply dictionary(String[] tokens,String prefix,boolean exact)throws IOException{
        int n=tokens.length;
        for(int width=Math.min(n,9);width>0;width--){
            if(exact&&width!=n)continue;
            for(int start=n-width;start>=0;start--){
                String key=join(tokens,start,width);
                if(width==1 && prefix.length()==0 && (key.length()<2||Rank.STOP.indexOf(ReaderUI.cat(ReaderUI.cat(" ",key)," "))>=0))continue;
                Reply a=fetch(ReaderUI.cat(prefix,key));
                if(a!=null)return a;
            }
        }
        return null;
    }
    static boolean intro(String s){
        return " chi cos cosa e era un uno una le il la lo gli i l dei sono della dell di del da mi sapresti puoi dirmi dire dimmi parlami spiega spiegami definisci conosci significato significa che sai cosa qual sulla per favore definizione cosé ".indexOf(ReaderUI.cat(ReaderUI.cat(" ",s)," "))>=0;
    }
    Reply readDocs(String query,boolean ownOnly){
        String[] q=Rank.terms(query);
        if(q.length==0)return null;
        boolean qty=query.indexOf("quant")>=0;
        int score=-9999999;
        Reply best=null;
        String oldDoc="";
        for(int i=b.n-1;i>=0;i--){
            int d=b.parent[i];boolean own=b.ids[d]!=0;
            if(ownOnly&&!own)continue;
            if(i==b.n-1||b.parent[i+1]!=d)oldDoc=Rank.blob(b.docs[d]);
            String title=Rank.blob(b.title[i]);String body=b.body[i];
            int x=0;
            while(x<body.length()){
                int z=body.indexOf('\n',x);if(z<0)z=body.length();
                if(z-x>490){
                    int y=body.lastIndexOf('.',x+480);if(y<x+180)y=body.lastIndexOf(' ',x+480);
                    z=y>x+145?y+1:x+480;
                }
                if(z>x){
                    String p=body.substring(x,z),blob=Rank.blob(p);
                    int[] f=Rank.features(q,oldDoc,title,blob,own,qty);
                    int sc=Rank.weighted(f); if(qty&&f[7]==0)sc-=2200; if(!own&&d==5)sc-=1150; if(!own&&d==4)sc-=600;
                    if(f[3]>=50&&(f[0]>0||f[2]==100||f[1]==100)&&sc>score&&sc>=-85){
                        score=sc;
                        best=new Reply(b.docs[d],p,ReaderUI.cat(own?"Testo personale · ":"Dai testi · ",b.title[i]));
                        best.doc=i;best.at=x;
                    }
                }
                x=z;
                while(x<body.length()&&body.charAt(x)=='\n')x++;
            }
        }
        return best;
    }
    Reply info(){
        return new Reply("BLACKOUT","Scrivi una domanda o un calcolo. Cerco un passaggio nei testi, consulto le schede locali o calcolo il risultato.\n\nProva con\nQuanti satelliti servono per il GPS?\nChi era Einstein?\nCapitale del Giappone\n12 km in metri\nIl 15% di 240\n\nCon «dove sono?» chiedi al telefono una posizione. Seleziona il solo GPS integrato in Symbian per una prova offline. «Salva qui bici» memorizza il punto. «Distanza da bici» calcola la distanza in linea d’aria.\n\nDal menu puoi importare testi o creare note. Scrivi «ricorda che …» per salvare un dato.\n\nVoci Wikidata: ".concat(size).concat(". Capitali e sedi: ").concat(caps).concat(". Elementi: 118.\n\nLe schede e i risultati possono contenere errori. Nessun accesso a Internet. Chiedi trova estratti. Genera usa il piccolo modello N1 e produce testi che possono contenere errori. Vedi Menu > Stato di N1."),"Guida offline");
    }
    Reply answer(String raw)throws IOException{
        String[] words=Book.tokens(raw);
        String q=join(words,0,words.length);
        if(q.length()==0||q.equals("aiuto")||q.equals("ciao")||q.equals("chi sei")||q.startsWith("cosa sai fare"))return info();
        if(q.startsWith("nei testi ")||q.startsWith("nei documenti ")){
            Reply doc=readDocs(q.substring(q.startsWith("nei testi ")?10:14),false);return doc==null?notFound():doc;
        }
        if(q.equals("che ore sono")||q.equals("che ora e")||q.equals("che giorno e")||q.equals("che giorno e oggi")||q.equals("data di oggi")){
            java.util.Calendar c=java.util.Calendar.getInstance();
            int m=c.get(java.util.Calendar.MINUTE);
            String stamp=new StringBuffer().append(c.get(java.util.Calendar.DAY_OF_MONTH)).append('/').append(c.get(java.util.Calendar.MONTH)+1)
                .append('/').append(c.get(java.util.Calendar.YEAR)).append("   ").append(c.get(java.util.Calendar.HOUR_OF_DAY)).append(':').append(m<10?"0":"").append(m).toString();
            return new Reply("Data e ora",stamp,"Orologio del Nokia");
        }
        String calc=new Calc().answer(raw);
        if(calc!=null)return new Reply("Calcolo",calc,"Calcolatore locale");
        if(q.length()>230)return notFound();
        String p=ReaderUI.cat(ReaderUI.cat(" ",q)," ");
        if(has(p," mio ")||has(p," mia ")||has(p," miei ")||has(p," mie ")||has(p," ho ")||has(p," ricordi ")){
            Reply mine=readDocs(q,true);
            if(mine!=null)return mine;
            if(q.startsWith("dove ho ")||has(p," mia ")||has(p," mio ")||has(p," miei ")||has(p," mie "))return notFound();
        }
        boolean capital=has(p," capitale ")||has(p," capitali ");
        boolean chem=has(p," elemento ")||has(p," chimico ")||has(p," atomico ")||has(p," elettroni ")||has(p," protoni ")||has(p," simbolo ");
        if(capital||chem){
            Reply r=dictionary(words,capital?"capitale ":"elemento ",false);
            if(r!=null)return r;
        }
        int j=0;
        while(j<words.length-1&&intro(words[j]))j++;
        String key=join(words,j,words.length-j);
        if(j>0||words.length<=4){
            Reply a=fetch(q);if(a==null && j>0)a=fetch(key);
            if(a!=null)return a;
        }
        if(key.equals("satelliti")||key.equals("satellite")){
            return new Reply("Satelliti","Un satellite è un corpo in orbita attorno a un altro corpo. La Luna è un satellite naturale della Terra. Quelli del GPS sono satelliti artificiali che trasmettono dati di posizione e tempo.","Terra e spazio · GPS.gov e NASA");
        }
        Reply candidate=readDocs(q,false);
        if(candidate!=null)return candidate;
        if(j>0||words.length>1){
            Reply r=dictionary(words,"",false);
            if(r!=null){
                r.body=ReaderUI.cat("Ho trovato una voce collegata alla domanda.\n\n",r.body);
                return r;
            }
        }
        return notFound();
    }
    Reply notFound(){return new Reply("Nessuna risposta","Nell’archivio non trovo un passaggio abbastanza vicino alla domanda. Prova con un termine diverso oppure aggiungi un testo dal menu.","Ricerca locale");}
}
