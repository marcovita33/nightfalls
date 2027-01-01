package javax.microedition.rms;
import java.io.*;
import java.util.*;
import javax.microedition.sistema.*;
import org.teavm.interop.Address;
/** I dati salvati stanno in /memoria/nome.nfr. Ogni modifica scrive un file nuovo e poi lo scambia: se manca la corrente resta quello di prima. */
public class RecordStore {
    private static final Hashtable aperti=new Hashtable();private static final int SEGNO=0x4E465231;
    private final String nome;private final Vector id=new Vector(),dati=new Vector();private int prossimo=1;
    private RecordStore(String n){nome=n;}
    public static synchronized RecordStore openRecordStore(String n,boolean crea)throws RecordStoreException{
        RecordStore s=(RecordStore)aperti.get(n);if(s!=null)return s;s=new RecordStore(n);boolean c=s.leggi("/memoria/"+n+".nfr");if(!c&&!crea)throw new RecordStoreNotFoundException(n);aperti.put(n,s);return s;
    }
    private boolean leggi(String f)throws RecordStoreException{
        if(Nativo.misura(Address.ofData(Nativo.z(f)))<0)return false;
        try{DataInputStream d=new DataInputStream(new Flusso(f));try{
            if(d.readInt()!=SEGNO)throw new IOException("formato");prossimo=d.readInt();int n=d.readInt();
            while(n-->0){Integer k=new Integer(d.readInt());byte[] b=new byte[d.readInt()];d.readFully(b);id.addElement(k);dati.addElement(b);}
        }finally{d.close();}return true;}catch(IOException e){throw new RecordStoreException("archivio illeggibile: "+f);}
    }
    private void scrivi()throws RecordStoreException{
        ByteArrayOutputStream o=new ByteArrayOutputStream();DataOutputStream d=new DataOutputStream(o);
        try{d.writeInt(SEGNO);d.writeInt(prossimo);d.writeInt(id.size());for(int i=0;i<id.size();i++){byte[] b=(byte[])dati.elementAt(i);d.writeInt(((Integer)id.elementAt(i)).intValue());d.writeInt(b.length);d.write(b);}}catch(IOException e){throw new RecordStoreException();}
        byte[] b=o.toByteArray(),t=Nativo.z("/memoria/"+nome+".nuovo"),v=Nativo.z("/memoria/"+nome+".nfr");int f=Nativo.apri(Address.ofData(t),1),p=0;if(f<0)throw new RecordStoreException("non posso scrivere");
        while(p<b.length){int k=Nativo.scrivi(f,Address.ofData(b).add(p),b.length-p);if(k<=0)break;p+=k;}
        Nativo.chiudi(f);if(p<b.length){Nativo.elimina(Address.ofData(t));throw new RecordStoreFullException();}
        if(Nativo.rinomina(Address.ofData(t),Address.ofData(v))<0)throw new RecordStoreException("non posso scrivere");
    }
    private int posto(int k)throws InvalidRecordIDException{int i=id.indexOf(new Integer(k));if(i<0)throw new InvalidRecordIDException();return i;}
    private static byte[] taglia(byte[] b,int o,int n){byte[] r=new byte[n];System.arraycopy(b,o,r,0,n);return r;}
    public synchronized int addRecord(byte[] b,int o,int n)throws RecordStoreException{
        int k=prossimo++;id.addElement(new Integer(k));dati.addElement(taglia(b,o,n));
        try{scrivi();}catch(RecordStoreException e){prossimo--;id.removeElementAt(id.size()-1);dati.removeElementAt(dati.size()-1);throw e;}return k;
    }
    public synchronized void setRecord(int k,byte[] b,int o,int n)throws RecordStoreException{int i=posto(k);Object v=dati.elementAt(i);dati.setElementAt(taglia(b,o,n),i);try{scrivi();}catch(RecordStoreException e){dati.setElementAt(v,i);throw e;}}
    public synchronized void deleteRecord(int k)throws RecordStoreException{int i=posto(k);Object v=dati.elementAt(i),x=id.elementAt(i);dati.removeElementAt(i);id.removeElementAt(i);try{scrivi();}catch(RecordStoreException e){dati.insertElementAt(v,i);id.insertElementAt(x,i);throw e;}}
    public synchronized byte[] getRecord(int k)throws RecordStoreException{byte[] b=(byte[])dati.elementAt(posto(k));return taglia(b,0,b.length);}
    public synchronized int getNumRecords(){return id.size();}
    public void closeRecordStore()throws RecordStoreException{}
    public synchronized RecordEnumeration enumerateRecords(RecordFilter f,RecordComparator c,boolean segui){
        final Vector v=new Vector();for(int i=0;i<id.size();i++)v.addElement(id.elementAt(i));
        return new RecordEnumeration(){int i;public boolean hasNextElement(){return i<v.size();}public int nextRecordId()throws InvalidRecordIDException{if(i>=v.size())throw new InvalidRecordIDException();return ((Integer)v.elementAt(i++)).intValue();}
            public byte[] nextRecord()throws RecordStoreException{return getRecord(nextRecordId());}public int numRecords(){return v.size();}public void destroy(){}};
    }
}
