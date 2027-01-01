import java.io.*;
import java.util.*;

final class Categoria{String id,titolo;int icona;Scheda[] schede;}
final class Scheda{Categoria di;String id,titolo,parole,fonte,avviso;String[] nomi,testi,figure;}
/** I manuali, preparati da tools/jar/manuali.py in un solo file. */
final class Manuali {
    Categoria[] categorie;private final Hashtable per=new Hashtable();
    Manuali()throws IOException{
        DataInputStream d=new DataInputStream(getClass().getResourceAsStream("/manuali.dat"));
        try{
            categorie=new Categoria[d.readUnsignedByte()];
            for(int i=0;i<categorie.length;i++){
                Categoria c=categorie[i]=new Categoria();c.id=d.readUTF();c.titolo=d.readUTF();c.icona=I.da(d.readUTF());c.schede=new Scheda[d.readUnsignedShort()];
                for(int j=0;j<c.schede.length;j++){
                    Scheda s=c.schede[j]=new Scheda();s.di=c;s.id=d.readUTF();s.titolo=d.readUTF();s.parole=d.readUTF();s.fonte=d.readUTF();s.avviso=d.readUTF();
                    int n=d.readUnsignedByte();s.nomi=new String[n];s.testi=new String[n];s.figure=new String[n];for(int k=0;k<n;k++){s.nomi[k]=d.readUTF();s.testi[k]=d.readUTF();s.figure[k]=d.readUTF();}per.put(s.id,s);
                }
            }
        }finally{d.close();}
    }
    /** Un disegno di /fig, o null se manca. */
    static javax.microedition.lcdui.Image figura(String s){try{return s.length()==0?null:javax.microedition.lcdui.Image.createImage(T.u("/fig/",s,".png"));}catch(Throwable e){return null;}}
    Scheda scheda(String id){return id==null?null:(Scheda)per.get(id);}
}
