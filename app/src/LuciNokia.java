/** Separata: se il telefono non ha l'interfaccia Nokia, solo questa classe non si carica. */
public final class LuciNokia implements Luci {
    public void accendi(boolean si){com.nokia.mid.ui.DeviceControl.setLights(0,si?100:0);}
}
