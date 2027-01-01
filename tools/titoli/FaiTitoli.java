import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Prepara l'elenco alfabetico dell'enciclopedia e gli argomenti. Uso: tools/titoli/fai.sh CARTELLA_NIGHTFALLS */
public class FaiTitoli {
    static final int PAGINA=200;
    static IaCodice codice(Ia ia)throws Exception{java.lang.reflect.Field f=Ia.class.getDeclaredField("codice");f.setAccessible(true);return (IaCodice)f.get(ia);}
    public static void main(String[] a)throws Exception{
        Ia ia=new Ia();ia.prepara();IaCodice k=codice(ia);IaPacco g=new IaPacco("file://"+a[0]+"/ia/"),p=new IaPacco(null);
        String[] t=new String[g.voci];for(int i=0;i<t.length;i++)t[i]=g.voce(i,k).titolo;
        // L'app sceglie le voci del telefono guardando solo il numero: i due pacchi devono cominciare uguali.
        for(int i=0;i<p.voci;i++)if(!p.voce(i,k).titolo.equals(t[i]))throw new Exception("numerazione diversa alla voce "+i+": "+p.voce(i,k).titolo+" / "+t[i]);
        if(p.voci!=12000)throw new Exception("le voci nel telefono sono "+p.voci+": aggiornare Wikipedia.scheda e Sfogliate");
        final String[] c=new String[t.length];Integer[] o=new Integer[t.length];for(int i=0;i<t.length;i++){c[i]=Titoli.chiave(t[i]);o[i]=i;}
        Arrays.sort(o,new Comparator<Integer>(){public int compare(Integer x,Integer y){int d=c[x].compareTo(c[y]);return d!=0?d:x-y;}});
        List<List<Integer>> b=new ArrayList<>();int[] lettere=new int[27];Arrays.fill(lettere,-1);int prima=-1;
        for(int x:o){int l=c[x].isEmpty()||c[x].charAt(0)<'a'?0:c[x].charAt(0)-'a'+1;if(l!=prima||b.get(b.size()-1).size()==PAGINA){b.add(new ArrayList<>());if(l!=prima)lettere[l]=b.size()-1;prima=l;}b.get(b.size()-1).add(x);}
        for(int i=26;i>=0;i--)if(lettere[i]<0)lettere[i]=i==26?b.size()-1:lettere[i+1];
        File[] v=new File(a[1]).listFiles();for(File f:v)if(f.getName().matches("titoli\\d*|argomenti"))f.delete();
        try(DataOutputStream d=new DataOutputStream(new FileOutputStream(a[1]+"/titoli"))){d.writeShort(b.size());for(int l:lettere)d.writeShort(l);for(List<Integer> q:b)d.writeUTF(c[q.get(0)]);}
        for(int i=0;i<b.size();i++)try(DataOutputStream d=new DataOutputStream(new FileOutputStream(a[1]+"/titoli"+i))){d.writeShort(b.get(i).size());for(int x:b.get(i)){d.writeByte(x>>16);d.writeShort(x);d.writeUTF(t[x]);}}
        // argomenti.txt: «Tema: titolo, nome comune=titolo». Un titolo che non c'e' si segnala e si salta.
        Map<String,Integer> per=new HashMap<>();for(int i=t.length-1;i>=0;i--)per.put(c[i],i);
        ByteArrayOutputStream m=new ByteArrayOutputStream();DataOutputStream d=new DataOutputStream(m);int n=0;
        for(String r:Files.readAllLines(Paths.get(a[2]))){if(r.trim().isEmpty())continue;String[] s=r.split(": ",2);Map<Integer,String> q=new LinkedHashMap<>();for(String x:s[1].split(", ")){int j=x.indexOf('=');Integer y=per.get(Titoli.chiave(x.substring(j+1)));if(y==null)System.out.println("manca "+s[0]+": "+x);else if(!q.containsKey(y))q.put(y,j<0?t[y]:x.substring(0,j));}
            n++;d.writeUTF(s[0]);d.writeByte(q.size());for(Map.Entry<Integer,String> y:q.entrySet()){d.writeInt(y.getKey());d.writeUTF(y.getValue());}System.out.println(s[0]+" "+q.size()+", nel telefono "+q.keySet().stream().filter(y->y<12000).count());}
        try(OutputStream f=new FileOutputStream(a[1]+"/argomenti")){f.write(n);m.writeTo(f);}
        System.out.println(t.length+" titoli in "+b.size()+" pagine");
    }
}
