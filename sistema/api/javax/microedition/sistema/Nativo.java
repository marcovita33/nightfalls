package javax.microedition.sistema;
import org.teavm.interop.*;
import org.teavm.interop.c.Include;
/** Le funzioni di nativo/nativo.c. I puntatori valgono solo durante la chiamata. */
@Include(value="nativo.h",isSystem=false)
public final class Nativo {
    @Import(name="nf_largo") public static native int largo();
    @Import(name="nf_alto") public static native int alto();
    @Import(name="nf_mostra") public static native void mostra(Address pixel,int w,int h);
    @Import(name="nf_evento") public static native int evento(Address tre);
    @Import(name="nf_diario") public static native void diario(Address testo);
    @Import(name="nf_apri") public static native int apri(Address nome,int modo);
    @Import(name="nf_chiudi") public static native void chiudi(int f);
    @Import(name="nf_leggi") public static native int leggi(int f,Address b,int n);
    @Import(name="nf_scrivi") public static native int scrivi(int f,Address b,int n);
    @Import(name="nf_salta") public static native void salta(int f,int n);
    @Import(name="nf_misura") public static native int misura(Address nome);
    @Import(name="nf_cartella") public static native int cartella(Address nome);
    @Import(name="nf_crea") public static native int crea(Address nome);
    @Import(name="nf_elimina") public static native int elimina(Address nome);
    @Import(name="nf_rinomina") public static native int rinomina(Address da,Address a);
    @Import(name="nf_elenca") public static native int elenca(Address nome,Address b,int max);
    @Import(name="nf_immagine") public static native int immagine(Address b,int n,Address misure);
    @Import(name="nf_copia") public static native void copia(Address argb);
    @Import(name="nf_nota") public static native void nota(int nota,int ms);
    @Import(name="nf_gps") public static native int gps(Address b,int n);
    @Import(name="nf_luce") public static native void luce(int cento);
    @Import(name="nf_batteria") public static native int batteria();
    @Import(name="nf_spegni") public static native void spegni(int riavvia);
    public static byte[] z(String s){
        java.io.ByteArrayOutputStream o=new java.io.ByteArrayOutputStream(s.length()+8);
        for(int i=0;i<s.length();i++){int c=s.charAt(i);if(c<128)o.write(c);else if(c<2048){o.write(192|c>>6);o.write(128|c&63);}else{o.write(224|c>>12);o.write(128|c>>6&63);o.write(128|c&63);}}
        o.write(0);return o.toByteArray();
    }
    public static void registra(String s){diario(Address.ofData(z(s)));}
}
