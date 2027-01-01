package javax.microedition.sistema;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.teavm.interop.Address;
/** Le stesse funzioni di sistema/nativo/nativo.c, scritte in Java per girare su un PC. */
public final class Nativo {
    /** Cartella di lavoro: dentro ci sono dati/, sd/ e memoria/. */
    public static File base;
    /** Un secondo di frasi NMEA, ripetuto. */
    public static byte[] nmea = {};
    public static volatile BufferedImage ultima;
    private static long gps;
    private static BufferedImage foto;
    private static final Map<Integer, RandomAccessFile> aperti = new HashMap<>();
    private static int prossimo = 3;

    public static int largo() { return 360; }
    public static int alto() { return 640; }
    public static void mostra(Address p, int w, int h) {
        BufferedImage i = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        i.setRGB(0, 0, w, h, (int[]) p.dati, 0, w);
        ultima = i;
    }
    public static int evento(Address tre) { return 0; }
    public static void registra(String s) { System.err.println(s); }

    private static File file(Address a) {
        byte[] b = (byte[]) a.dati; int n = 0; while (b[n] != 0) n++;
        return new File(base, new String(b, 0, n, StandardCharsets.UTF_8));
    }
    public static synchronized int apri(Address nome, int modo) {
        try {
            RandomAccessFile f = new RandomAccessFile(file(nome), modo == 0 ? "r" : "rw");
            if (modo == 1) f.setLength(0);
            if (modo == 3) f.seek(f.length());
            aperti.put(prossimo, f); return prossimo++;
        } catch (IOException e) { return -1; }
    }
    private static synchronized RandomAccessFile f(int n) { return aperti.get(n); }
    public static synchronized void chiudi(int n) { try { aperti.remove(n).close(); } catch (IOException e) { } }
    public static int leggi(int n, Address b, int k) { try { return Math.max(0, f(n).read((byte[]) b.dati, b.da, k)); } catch (IOException e) { return -1; } }
    public static int scrivi(int n, Address b, int k) { try { f(n).write((byte[]) b.dati, b.da, k); return k; } catch (IOException e) { return -1; } }
    public static void salta(int n, int k) { try { f(n).seek(f(n).getFilePointer() + k); } catch (IOException e) { } }
    public static int misura(Address n) { File f = file(n); return f.isFile() ? (int) f.length() : -1; }
    public static int cartella(Address n) { File f = file(n); return !f.exists() ? -1 : f.isDirectory() ? 1 : 0; }
    public static int crea(Address n) { return file(n).mkdir() ? 0 : -1; }
    public static int elimina(Address n) { return file(n).delete() ? 0 : -1; }
    public static int rinomina(Address a, Address b) {
        try { java.nio.file.Files.move(file(a).toPath(), file(b).toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING); return 0; } catch (IOException e) { return -1; }
    }
    public static int elenca(Address n, Address q, int max) {
        File[] v = file(n).listFiles(); if (v == null) return -1;
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        for (File x : v) { byte[] b = (x.getName() + (x.isDirectory() ? "/" : "")).getBytes(StandardCharsets.UTF_8); o.write(b, 0, b.length); o.write(0); }
        if (o.size() > max) return -2;
        System.arraycopy(o.toByteArray(), 0, (byte[]) q.dati, q.da, o.size()); return o.size();
    }
    public static synchronized int immagine(Address b, int n, Address m) {
        try { foto = javax.imageio.ImageIO.read(new ByteArrayInputStream((byte[]) b.dati, b.da, n)); } catch (IOException e) { foto = null; }
        if (foto == null) return 0;
        ((int[]) m.dati)[0] = foto.getWidth(); ((int[]) m.dati)[1] = foto.getHeight(); return 1;
    }
    public static synchronized void copia(Address p) { if (p != null) foto.getRGB(0, 0, foto.getWidth(), foto.getHeight(), (int[]) p.dati, 0, foto.getWidth()); }
    public static void nota(int nota, int ms) { }
    public static int gps(Address b, int n) {
        long s = System.currentTimeMillis() / 300; if (s == gps || nmea.length == 0) return 0; gps = s;
        // Cambia l'ora a ogni giro, altrimenti la lettura sembrerebbe sempre la stessa.
        byte[] r = epoca(s); int k = Math.min(n, r.length);
        System.arraycopy(r, 0, (byte[]) b.dati, b.da, k); return k;
    }
    private static byte[] epoca(long s) {
        String ora = String.format("%02d%02d%02d.00", s / 3600 % 24, s / 60 % 60, s % 60); StringBuilder o = new StringBuilder();
        for (String riga : new String(nmea, StandardCharsets.US_ASCII).split("\r\n")) {
            String f = riga.substring(1, riga.indexOf('*')).replace("000000.00", ora); int k = 0;
            for (char c : f.toCharArray()) k ^= c;
            o.append('$').append(f).append(String.format("*%02X\r\n", k));
        }
        return o.toString().getBytes(StandardCharsets.US_ASCII);
    }
    public static void luce(int cento) { }
    public static int batteria() { return 82; }
    public static void spegni(int riavvia) { }
    public static byte[] z(String s) { return (s + "\0").getBytes(StandardCharsets.UTF_8); }
}
