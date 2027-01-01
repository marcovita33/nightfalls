import java.io.*;
import java.util.*;
import javax.microedition.rms.*;

/** Note, luoghi, file, liste, scorte e pagine di diario salvati nel telefono. Il testo si legge solo quando serve. */
final class Voce {
    static final int NOTA=0,LUOGO=1,FILE=2,LISTA=3,SCORTA=4,DIARIO=5,APP=6;
    int id=-1,tipo,lungo;long data=System.currentTimeMillis();String titolo="",sotto="";double lat=Double.NaN,lon=Double.NaN;float prec=Float.NaN;
    Voce(int t){tipo=t;}
}
final class Memoria {
    private static final String NOME="nightfalls",OPZ="opzioni";
    final Vector voci=new Vector();int rotte;boolean errore;private final Hashtable opzioni=new Hashtable();
    Memoria(){carica();}
    private void carica(){
        RecordStore s=null;RecordEnumeration e=null;
        try{
            s=RecordStore.openRecordStore(NOME,true);e=s.enumerateRecords(null,null,false);
            while(e.hasNextElement()){
                // Una voce illeggibile non deve nascondere le altre.
                try{int id=e.nextRecordId();Voce v=testa(new DataInputStream(new ByteArrayInputStream(s.getRecord(id))));v.id=id;voci.addElement(v);}catch(IOException x){rotte++;}
            }
        }catch(RecordStoreException x){errore=true;}finally{if(e!=null)e.destroy();chiudi(s);}
        ordina();
        try{s=RecordStore.openRecordStore(OPZ,true);if(s.getNumRecords()>0){
            DataInputStream d=new DataInputStream(new ByteArrayInputStream(s.getRecord(1)));int n=d.readUnsignedShort();while(n-->0){String k=d.readUTF();opzioni.put(k,d.readUTF());}}
        }catch(Exception x){}finally{chiudi(s);}
    }
    private static void chiudi(RecordStore s){try{if(s!=null)s.closeRecordStore();}catch(RecordStoreException e){}}
    private static Voce testa(DataInputStream d)throws IOException{
        Voce v=new Voce(d.readUnsignedByte());v.data=d.readLong();v.lat=d.readDouble();v.lon=d.readDouble();v.prec=d.readFloat();v.titolo=d.readUTF();v.sotto=d.readUTF();v.lungo=d.readInt();return v;
    }
    private void ordina(){T.ordina(voci,new Confronto(){public boolean prima(Object a,Object b){return ((Voce)a).data>((Voce)b).data;}});}
    synchronized String testo(Voce v){
        RecordStore s=null;
        try{s=RecordStore.openRecordStore(NOME,true);byte[] b=s.getRecord(v.id);byte[] c=new byte[v.lungo];System.arraycopy(b,b.length-v.lungo,c,0,v.lungo);return Disco.testo(c);}
        catch(Exception e){return "Non riesco a leggere questa voce.";}finally{chiudi(s);}
    }
    /** null se e' andata bene, altrimenti cosa dire. */
    synchronized String salva(Voce v,String testo){
        RecordStore s=null;
        try{
            byte[] t=Disco.utf8(testo);v.lungo=t.length;
            String a=testo.replace('\n',' ').trim();if(v.tipo==Voce.NOTA)v.sotto=a.length()>60?a.substring(0,60):a;
            ByteArrayOutputStream o=new ByteArrayOutputStream(t.length+200);DataOutputStream d=new DataOutputStream(o);
            d.writeByte(v.tipo);d.writeLong(v.data);d.writeDouble(v.lat);d.writeDouble(v.lon);d.writeFloat(v.prec);d.writeUTF(v.titolo);d.writeUTF(v.sotto);d.writeInt(t.length);d.write(t);
            byte[] b=o.toByteArray();s=RecordStore.openRecordStore(NOME,true);
            if(v.id<0){v.id=s.addRecord(b,0,b.length);voci.insertElementAt(v,0);}else s.setRecord(v.id,b,0,b.length);
            ordina();return null;
        }catch(RecordStoreFullException e){return "Memoria del telefono piena: non ho salvato.";}
        catch(Exception e){return "Non sono riuscito a salvare.";}finally{chiudi(s);}
    }
    synchronized boolean elimina(Voce v){
        RecordStore s=null;try{s=RecordStore.openRecordStore(NOME,true);s.deleteRecord(v.id);voci.removeElement(v);return true;}catch(Exception e){return false;}finally{chiudi(s);}
    }
    Voce ultimoLuogo(){for(int i=0;i<voci.size();i++){Voce v=(Voce)voci.elementAt(i);if(v.tipo==Voce.LUOGO)return v;}return null;}
    /** Testi che l'AI puo' consultare: note, diario, luoghi e scorte. */
    String[] note(){
        Vector r=new Vector();for(int i=0;i<voci.size()&&r.size()<200;i++){Voce v=(Voce)voci.elementAt(i);
            if(v.tipo==Voce.NOTA||v.tipo==Voce.DIARIO)r.addElement(T.u(v.titolo,"\n",testo(v)));else if(v.tipo==Voce.LUOGO)r.addElement(T.u(v.titolo,"\n","Luogo salvato il ",T.quando(v.data)));else if(v.tipo==Voce.SCORTA)r.addElement(T.u(v.titolo,"\n",Scorta.testo(v)));}
        String[] s=new String[r.size()];r.copyInto(s);return s;
    }
    String leggi(String k){String s=(String)opzioni.get(k);return s==null?"":s;}
    synchronized void scrivi(String k,String v){
        if(v.equals(opzioni.get(k)))return;opzioni.put(k,v);RecordStore s=null;
        try{
            ByteArrayOutputStream o=new ByteArrayOutputStream();DataOutputStream d=new DataOutputStream(o);d.writeShort(opzioni.size());
            for(Enumeration e=opzioni.keys();e.hasMoreElements();){String x=(String)e.nextElement();d.writeUTF(x);d.writeUTF((String)opzioni.get(x));}
            byte[] b=o.toByteArray();s=RecordStore.openRecordStore(OPZ,true);if(s.getNumRecords()==0)s.addRecord(b,0,b.length);else s.setRecord(1,b,0,b.length);
        }catch(Exception e){}finally{chiudi(s);}
    }
    /** Tutti i dati in un solo blocco, da rileggere con riprendi. */
    synchronized byte[] copia()throws Exception{
        ByteArrayOutputStream o=new ByteArrayOutputStream();DataOutputStream d=new DataOutputStream(o);d.writeInt(0x4E464331);
        d.writeShort(opzioni.size());for(Enumeration e=opzioni.keys();e.hasMoreElements();){String x=(String)e.nextElement();d.writeUTF(x);d.writeUTF((String)opzioni.get(x));}
        RecordStore s=RecordStore.openRecordStore(NOME,true);try{d.writeInt(voci.size());for(int i=0;i<voci.size();i++){byte[] b=s.getRecord(((Voce)voci.elementAt(i)).id);d.writeInt(b.length);d.write(b);}}finally{chiudi(s);}
        return o.toByteArray();
    }
    /** Aggiunge le voci che qui mancano e le opzioni mai scritte; quello che c'e' non si tocca. */
    synchronized int riprendi(byte[] c)throws Exception{
        DataInputStream d=new DataInputStream(new ByteArrayInputStream(c));if(d.readInt()!=0x4E464331)throw new IOException("la copia non è di Nightfalls");
        int n=d.readUnsignedShort(),nuove=0;while(n-->0){String k=d.readUTF(),v=d.readUTF();if(leggi(k).length()==0&&v.length()>0)scrivi(k,v);}
        RecordStore s=RecordStore.openRecordStore(NOME,true);
        try{n=d.readInt();while(n-->0){
            byte[] b=new byte[d.readInt()];d.readFully(b);Voce v=testa(new DataInputStream(new ByteArrayInputStream(b)));boolean gia=false;
            for(int i=0;i<voci.size()&&!gia;i++){Voce x=(Voce)voci.elementAt(i);gia=x.tipo==v.tipo&&x.titolo.equals(v.titolo)&&(x.data==v.data||v.tipo==Voce.SCORTA||v.tipo==Voce.LISTA||v.tipo==Voce.APP);}
            if(!gia){v.id=s.addRecord(b,0,b.length);voci.addElement(v);nuove++;}
        }}finally{chiudi(s);ordina();}
        return nuove;
    }
    String esporta(){
        StringBuffer o=new StringBuffer("Nightfalls, dati salvati il ");o.append(T.data(System.currentTimeMillis(),false)).append("\r\n");
        for(int i=0;i<voci.size();i++){
            Voce v=(Voce)voci.elementAt(i);if(v.tipo==Voce.FILE||v.tipo==Voce.APP&&!v.sotto.equals("gestionale"))continue;o.append("\r\n## ").append(v.titolo).append("\r\n").append(T.quando(v.data)).append("\r\n");
            if(v.lat==v.lat)o.append(T.u(Gps.gradi(v.lat,"N","S"),", ",Gps.gradi(v.lon,"E","O"))).append("\r\n");
            if(v.tipo==Voce.DIARIO&&v.sotto.length()>0)o.append("Foto: ").append(v.sotto).append("\r\n");
            String t=v.tipo==Voce.SCORTA?Scorta.testo(v):testo(v);if(v.tipo==Voce.APP){Vector l=App.tutte(t);t=l.size()==0?"":((Raccolta)l.elementAt(0)).csv().substring(1);}if(t.length()>0)o.append(t).append("\r\n");
        }
        return o.toString();
    }
}
