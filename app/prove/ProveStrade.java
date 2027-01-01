import java.io.*;
import java.util.*;

/** Percorsi sulle strade vere.  Uso: ProveStrade cartella-percorsi [uscita.tsv]: confronta la ricerca veloce con quella esatta. */
public class ProveStrade {
    static class File1 implements Tessere{
        final String c;final HashMap<String,Archivio> a=new HashMap<String,Archivio>();int lette;long byte_;File1(String s){c=s;}
        public byte[] tessera(int x,int y)throws IOException{
            String n="P_"+(x>>6)+"_"+(y>>6);Archivio r=a.get(n);
            if(r==null&&!a.containsKey(n)){java.io.File f=new java.io.File(c+"/"+n+".nfm");if(f.exists()){byte[] b=new byte[(int)f.length()];DataInputStream d=new DataInputStream(new FileInputStream(f));d.readFully(b);d.close();r=new Archivio(b);}a.put(n,r);}
            byte[] b=r==null?null:r.tessera(x,y);if(b!=null){lette++;byte_+=b.length;}return b;
        }
    }
    static final double[][] P={{41.9028,12.4964,41.8902,12.4922},{41.9009,12.4833,41.9022,12.4539},{45.4642,9.19,45.4847,9.2044},{45.4375,12.3358,45.4341,12.3388},{44.4056,8.9463,44.4113,8.9327},{40.8518,14.2681,40.8375,14.2488},{38.1157,13.3615,38.1405,13.3553},{46.4102,11.844,46.4837,11.8152},{43.7696,11.2558,43.7629,11.2650},{41.9028,12.4964,41.7,12.69},{37.5079,15.083,37.4667,15.0664},{45.0703,7.6869,45.0811,7.7673},{42.3498,13.3995,42.4419,13.5592},{39.2238,9.1217,39.2454,9.1090}};
    public static void main(String[] v)throws Exception{
        File1 f=new File1(v[0]);PrintWriter o=v.length>1?new PrintWriter(v[1]):null;int male=0;Random r=new Random(7);ArrayList<double[]> q=new ArrayList<double[]>(Arrays.asList(P));
        for(int i=0;i<40;i++){double[] c=P[i%P.length];double la=c[0]+(r.nextDouble()-.5)*.06,lo=c[1]+(r.nextDouble()-.5)*.08;q.add(new double[]{la,lo,la+(r.nextDouble()-.5)*.08,lo+(r.nextDouble()-.5)*.1});}
        double peggio=1;long tv=0;int trovati=0;
        for(double[] p:q){
            int a=Mate.mx(p[1]),b=Mate.my(p[0]),c=Mate.mx(p[3]),d=Mate.my(p[2]);f.lette=0;f.byte_=0;Rete u=new Rete(f);long t=System.nanoTime();String e=u.trova(a,b,c,d,115);t=System.nanoTime()-t;tv+=t;int l=f.lette;long by=f.byte_;
            Rete w=new Rete(f);String g=w.trova(a,b,c,d,100);if((e==null)!=(g==null)){male++;System.out.println("DIVERSI "+e+" / "+g);continue;}
            String riga=String.format(Locale.US,"%.4f %.4f %.4f %.4f",p[0],p[1],p[2],p[3]);if(e!=null){System.out.println(riga+"  "+e);continue;}trovati++;
            Tragitto x=new Tragitto(u),y=new Tragitto(w);double dritto=Mate.distanza(p[0],p[1],p[2],p[3]);
            // Continuita': nessun salto fra due punti consecutivi piu' lungo di un segmento ragionevole, salvo i due capi.
            double salto=0;for(int i=2;i<u.px.length-1;i++)salto=Math.max(salto,Mate.distanza(Mate.lat(u.py[i-1]),Mate.lon(u.px[i-1]),Mate.lat(u.py[i]),Mate.lon(u.px[i])));
            double k=x.totale()/y.totale();peggio=Math.max(peggio,k);if(x.totale()<dritto*.999||x.svolte.size()<1){male++;System.out.println("IMPOSSIBILE");}
            if(o!=null)o.printf(Locale.US,"%d %d %d %d %.1f%n",a,b,c,d,y.totale());
            System.out.println(riga+String.format(Locale.US,"  dritto %5.0f  veloce %6.0f  esatto %6.0f  incroci %6d/%6d nodi %6d tessere %3d %4d KB %3d ms svolte %d salto %.0f",dritto,x.totale(),y.totale(),u.visti,w.visti,u.nodi,l,by/1024,t/1000000,x.svolte.size(),salto));
        }
        if(o!=null)o.close();System.out.println(trovati+" su "+q.size()+" trovati, peggior rapporto "+peggio+", male "+male+", ms medi "+tv/1000000/q.size());System.exit(male>0?1:0);
    }
}
