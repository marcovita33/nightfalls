import javax.microedition.io.Connector;
import javax.wireless.messaging.*;

/** Separata, come LuciNokia: se manca l'interfaccia dei messaggi solo questa classe non si carica. */
public final class Sms implements Messaggi {
    public void manda(String numero,String testo)throws Exception{
        MessageConnection c=(MessageConnection)Connector.open(T.u("sms://",numero));
        try{TextMessage m=(TextMessage)c.newMessage(MessageConnection.TEXT_MESSAGE);m.setPayloadText(testo);c.send(m);}finally{c.close();}
    }
}
