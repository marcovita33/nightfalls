import java.io.*;
import java.util.*;
import javax.bluetooth.*;
import javax.microedition.io.Connector;
import javax.obex.*;

/** Separata, come LuciNokia. Manda un file a un dispositivo Bluetooth qualsiasi che accetti l'invio di oggetti (OPP). */
public final class Dente implements Invio,DiscoveryListener {
    private DiscoveryAgent a;private Vector v;private boolean fatto;private ServiceRecord trovato;private Runnable novita;
    public synchronized void cerca(Vector dove,Runnable r)throws Exception{
        v=dove;novita=r;fatto=false;a=LocalDevice.getLocalDevice().getDiscoveryAgent();if(!a.startInquiry(DiscoveryAgent.GIAC,this))throw new IOException("ricerca non partita");
        aspetta(30000);
        for(int i=0;i<v.size();i++){Object[] o=(Object[])v.elementAt(i);if(!(o[1] instanceof RemoteDevice))continue;try{String n=((RemoteDevice)o[1]).getFriendlyName(false);if(n!=null&&n.length()>0){o[0]=n;r.run();}}catch(IOException e){}}
    }
    private void aspetta(long ms)throws InterruptedException{long f=System.currentTimeMillis()+ms;while(!fatto){long t=f-System.currentTimeMillis();if(t<=0)break;wait(t);}}
    public void ferma(){try{if(a!=null)a.cancelInquiry(this);}catch(Throwable e){}}
    public void deviceDiscovered(RemoteDevice d,DeviceClass c){for(int i=0;i<v.size();i++)if(((Object[])v.elementAt(i))[1].equals(d))return;v.addElement(new Object[]{d.getBluetoothAddress(),d});novita.run();}
    public synchronized void inquiryCompleted(int c){fatto=true;notifyAll();}
    public synchronized void servicesDiscovered(int t,ServiceRecord[] r){if(r.length>0)trovato=r[0];}
    public synchronized void serviceSearchCompleted(int t,int c){fatto=true;notifyAll();}
    public synchronized void manda(Object chi,String nome,String tipo,byte[] b)throws Exception{
        fatto=false;trovato=null;a=LocalDevice.getLocalDevice().getDiscoveryAgent();a.searchServices(null,new UUID[]{new UUID(0x1105)},(RemoteDevice)chi,this);aspetta(25000);
        if(trovato==null)throw new IOException("quel dispositivo non accetta file");
        String url=trovato.getConnectionURL(ServiceRecord.NOAUTHENTICATE_NOENCRYPT,false);if(url==null)throw new IOException("collegamento rifiutato");
        ClientSession s=(ClientSession)Connector.open(url);
        try{
            if(s.connect(null).getResponseCode()!=ResponseCodes.OBEX_HTTP_OK)throw new IOException("collegamento rifiutato");
            HeaderSet h=s.createHeaderSet();h.setHeader(HeaderSet.NAME,nome);h.setHeader(HeaderSet.TYPE,tipo);h.setHeader(HeaderSet.LENGTH,new Long(b.length));
            Operation o=s.put(h);OutputStream w=o.openOutputStream();
            try{for(int i=0;i<b.length;i+=1024)w.write(b,i,Math.min(1024,b.length-i));}finally{w.close();}
            int k=o.getResponseCode();o.close();if(k!=ResponseCodes.OBEX_HTTP_OK)throw new IOException("dall'altra parte non è stato accettato");
            try{s.disconnect(null);}catch(IOException e){}
        }finally{s.close();}
    }
}
