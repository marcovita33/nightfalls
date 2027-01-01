import java.io.*;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import javax.microedition.lcdui.*;
import javax.microedition.sistema.Nativo;

/** Apre le schermate vere di Nightfalls su un PC e le salva in PNG. I dati personali mostrati sono inventati. */
public final class Schermate {
    static Ui u; static File uscita; static final Random caso = new Random(5230);

    interface Passo { void fai() throws Exception; }
    static void nelloSchermo(Passo p) throws Exception {
        final boolean[] fatto = {false}; final Exception[] e = {null};
        u.display.callSerially(() -> { try { p.fai(); } catch (Exception x) { e[0] = x; } synchronized (fatto) { fatto[0] = true; fatto.notify(); } });
        synchronized (fatto) { while (!fatto[0]) fatto.wait(); }
        if (e[0] != null) throw e[0];
    }
    static void foto(String nome, int ms) throws Exception {
        Thread.sleep(ms); nelloSchermo(() -> u.repaint()); Thread.sleep(150);
        ImageIO.write(Nativo.ultima, "png", new File(uscita, nome + ".png"));
    }
    static void vista(String nome, Vista v, int ms) throws Exception { nelloSchermo(() -> { u.inizio(); u.apri(v); }); foto(nome, ms); }
    static Voce luogo(String nome, double lat, double lon) {
        Voce v = new Voce(Voce.LUOGO); v.titolo = nome; v.lat = lat; v.lon = lon; v.prec = 8; u.mem.salva(v, ""); return v;
    }
    static App modello(String nome) {
        Vector<?> v = Modelli.tutti();
        for (Object o : v) if (((String[]) o)[1].equals(nome)) return Modelli.crea(u, (String[]) o);
        throw new IllegalArgumentException(nome);
    }

    public static void main(String[] a) throws Exception {
        Nativo.base = new File(a[0]); uscita = new File(a[1]); uscita.mkdirs();
        Nativo.nmea = Files.readAllBytes(Paths.get(a[2]));
        System.setProperty("fileconn.dir.memorycard", "file:///E:/"); System.setProperty("com.nokia.mid.batterylevel", "82"); System.setProperty("MIDlet-Version", "3.1.0");
        Nightfalls app = new Nightfalls(); app.startApp(); u = app.ui;
        if (u.guasto != null) throw new IllegalStateException(u.guasto);
        Thread schermo = new Thread(() -> { try { Display.gira(); } catch (InterruptedException e) { } }); schermo.setDaemon(true); schermo.start();
        Thread.sleep(800);
        Voce bici = luogo("Bici", 41.8931, 12.4886);
        nelloSchermo(() -> u.gps.serve()); Thread.sleep(2500);

        foto("inizio", 3500);
        vista("gps", new Satelliti(), 1500);
        vista("mappa", new Carta(null), 200); nelloSchermo(() -> u.mappa.vai(41.8902, 12.4922, 11)); foto("mappa", 4000);
        nelloSchermo(() -> u.mappa.vai(41.8902, 12.4922, 15)); foto("mappa-vicina", 4000);
        vista("ritorno", new Ritorno(bici), 800);
        vista("cammino", new Cammino(bici), 9000);
        vista("posti", new Posti('W'), 5000);
        vista("sos", new Sos(), 500);
        vista("guidami", new Guidami(), 500);
        vista("guida", new Guida("rcp#premi"), 700);
        vista("manuali", new Indice(), 500);
        for (Categoria c : u.man.categorie) for (Scheda s : c.schede) if (s.id.equals(a[3])) vista("scheda", new Lettura(s, 0), 500);
        vista("chiedi", new Chiedi("come rendo potabile l'acqua"), 9000);
        vista("chiedi-wiki", new Chiedi("chi ha inventato la radio"), 12000);
        vista("wikipedia", new Wikipedia(), 1500);
        vista("strumenti", new Strumenti(), 500);
        vista("crea", new NuovaApp(), 3800);
        vista("gioco", new Partita((Gioco) modello("Salta e corri"), 0), 900);
        vista("labirinto", new Partita((Gioco) modello("Labirinto"), 0), 700);
        vista("avventura", new Partita((Gioco) modello("Avventura"), 0), 700);
        vista("livello", new Disegno((Gioco) modello("Salta e corri"), 0), 700);
        System.exit(0);
    }
}
