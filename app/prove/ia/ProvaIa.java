import java.io.*;import java.util.*;import java.util.regex.*;
/** Prove dell'AI su PC. Si lanciano con tools/prove-ia.sh. */
public final class ProvaIa {
    static List<String[]> leggi(String f,String sep)throws Exception{List<String[]> r=new ArrayList<>();for(String l:java.nio.file.Files.readAllLines(new File(f).toPath()))if(!l.startsWith("#")&&l.contains(sep)){String[] a=l.split(Pattern.quote(sep),2);r.add(a);}return r;}
    static String corto(String s){s=s.replace('\n',' ');return s.length()>170?s.substring(0,170)+"...":s;}
    public static void main(String[] a)throws Exception{
        String dir=a[0],cosa=a[1];if(a.length>2&&!a[2].equals("-"))Ia.cartella="file://"+a[2]+"/";boolean v=a.length>3;String due=cosa.equals("manuali2")||cosa.equals("wiki2")?"2":"";if(due.length()>0)cosa=cosa.substring(0,cosa.length()-1);Ia ia=new Ia();
        if(cosa.equals("manuali")){
            int n=0,ok=0,tre=0,tace=0;long t=System.nanoTime();
            for(String[] r:leggi(dir+"/prova"+due+".txt",": "))for(String q:r[1].split("\\|")){
                q=q.trim();if(q.isEmpty())continue;n++;Risposta x=ia.chiedi(q,null,null);if(r[0].equals(x.scheda)){ok++;continue;}
                if(x.scheda==null)tace++;if(v)System.out.println("  "+r[0]+" <- "+(x.scheda==null?"(tace) "+Arrays.toString(x.seguiti):x.scheda+" "+x.titolo)+" | "+q);
            }
            System.out.printf("manuali: %d su %d giuste (%.0f%%), %d senza risposta, %d sbagliate, %d ms l'una%n",ok,n,100.*ok/n,tace,n-ok-tace,(System.nanoTime()-t)/1000000/n);
        }else if((cosa.startsWith("emergenze-")||cosa.equals("prova-respiro")||cosa.equals("prova-buio")||cosa.startsWith("soli-nuove"))){
            // giusta: apre la scheda; proposta: dice di non essere sicura e la giusta e' fra le schede proposte; sbagliata: ne mostra un'altra senza dubbi, o i dubbi non aiutano
            int n=0,ok=0,pro=0,vuoto=0,no=0;long t=System.nanoTime();ia.prepara();Manuali man=new Manuali();
            for(String[] r:leggi(dir+"/"+cosa+".txt",": "))for(String q:r[1].split("\\|")){
                String[] z=q.trim().split("/");q=z[0];z[0]=r[0];n++;Risposta x=ia.chiedi(q,null,null);boolean g=false,p=false;for(String b:z){if(b.equals(x.scheda))g=true;if(x.seguiti!=null)for(String y:x.seguiti)if(y.equals(man.scheda(b).titolo))p=true;}
                boolean dubbio=x.scheda==null||x.testo.startsWith("Non sono sicuro")||x.testo.startsWith("Non ho una risposta");
                String e;if(g){ok++;if(v&&a.length>4)System.out.println("     "+q+" -> "+x.titolo+": "+man.scheda(x.scheda).nomi[x.sezione]);if(!dubbio)continue;e="giusta con dubbio";}else if(dubbio&&p){pro++;e="proposta";}else if(dubbio){vuoto++;e="DUBBIO INUTILE";}else{no++;e="SBAGLIATA"+(p?" (pulsante)":"");}
                if(v)System.out.println("  "+e+": "+r[0]+" <- "+x.scheda+" "+x.titolo+" "+Arrays.toString(x.seguiti)+" | "+q);
            }
            System.out.printf("%s: %d domande, %d giuste, %d proposte fra due o tre, %d dubbi senza la scheda giusta, %d sbagliate con sicurezza, %d ms l'una%n",cosa,n,ok,pro,vuoto,no,(System.nanoTime()-t)/1000000/n);
        }else if(cosa.equals("zucchero")){
            int n=0,ok=0;for(String[] r:leggi(dir+"/prova-zucchero.txt"," ## - ## ")){Risposta x=ia.chiedi(r[1],null,null);n++;if("diabete".equals(x.scheda)&&x.sezione==Integer.parseInt(r[0]))ok++;else System.out.println("  NO "+r[0]+" <- "+x.scheda+"/"+x.sezione+" | "+r[1]);}
            System.out.println("insulina e glicemia: "+ok+" su "+n);
        }else if(cosa.equals("soli")){
            Manuali man=new Manuali();int n=0,ok=0;for(String[] r:leggi(dir+"/prova-soli.txt"," ## ")){
                String[] z=r[1].split(" ## ");Risposta p=z[0].equals("-")?null:ia.chiedi(z[0],null,null),x=ia.chiedi(z[1],p,null);Scheda c=man.scheda(x.scheda);boolean g=c!=null&&(c.id.equals("senza-soccorsi")||c.nomi[x.sezione].startsWith("Senza medico")||x.testo.indexOf("SENZA MEDICO")>0||c.id.equals("ferita-infetta"));
                n++;if(r[0].equals("no")?!g:g&&r[0].equals(x.scheda))ok++;else System.out.println("  NO "+r[0]+" <- "+x.scheda+"/"+x.sezione+" "+x.titolo+" | "+r[1]);}
            System.out.println("senza soccorsi: "+ok+" su "+n);
        }else if(cosa.equals("scorte")){
            // domande sulle proprie cose, e poi le emergenze con una pagina di diario che ripete la domanda parola per parola
            List<String> cose=new ArrayList<>(Arrays.asList("Acqua\nScorta: restano 11 litri, con 4 al giorno bastano 2 giorni.","Insulina\nScorta: restano 5 dosi, con 2 al giorno bastano 2 giorni, scadenza 30/01/2027.","Tonno in scatola\nScorta: restano 12 scatole, scadenza passata il 01/12/2026.","Pasta\nScorta: restano 3,5 kg, con 0,5 al giorno bastano 7 giorni, scadenza 31/03/2028.","Tachipirina\nScorta: restano 16 compresse.","Pile stilo\nScorta: restano 8 pile.","Le chiavi di casa sono nel cassetto della cucina","Oggi pioggia\nOggi pioggia forte, siamo rimasti dentro. Papà ha riparato la porta del garage."));
            int n=0,ok=0;String[] fissi=cose.toArray(new String[0]);for(String[] r:leggi(dir+"/prova-scorte.txt"," ## ")){String[] z=r[1].split(" ## ");Risposta p=z[0].equals("-")?null:ia.chiedi(z[0],null,fissi),x=ia.chiedi(z[1],p,fissi);n++;boolean sua=x.fonte!=null&&x.fonte.startsWith("le tue ");
                if(r[0].equals("no")?!sua:sua&&x.testo.startsWith(r[0])||x.testo.indexOf("NELLE TUE NOTE\n"+r[0])>0)ok++;else System.out.println("  NO "+r[0]+" <- "+x.scheda+" "+x.fonte+" "+corto(x.testo)+" | "+r[1]);}
            System.out.println("scorte e note: "+ok+" su "+n);n=0;int male=0,diverse=0;
            for(String f:new String[]{"emergenze-a","emergenze-b","emergenze-c","prova-respiro","prova-buio","soli-nuove","soli-nuove2","soli-nuove3"})for(String[] r:leggi(dir+"/"+f+".txt",": "))for(String q:r[1].split("\\|")){q=q.trim().split("/")[0];cose.set(7,"Diario\n"+q);n++;Risposta x=ia.chiedi(q,null,cose.toArray(new String[0])),y=ia.chiedi(q,null,null);
                if(x.fonte!=null&&x.fonte.startsWith("le tue ")){male++;System.out.println("  NOTA AL POSTO DELLA SCHEDA: "+q+" <- "+x.fonte);}else if(!x.testo.startsWith(y.testo))diverse++;}
            System.out.println("emergenze coperte da una nota: "+male+" su "+n+", risposte cambiate "+diverse);
        }else if(cosa.equals("sezioni")){
            int n=0,ok=0,pro=0,altra=0;Manuali man=new Manuali();for(String[] r:leggi(dir+"/prova-sezioni.txt",": ")){String[] k=r[0].split("/");Scheda c=man.scheda(k[0]);int z=Integer.parseInt(k[1]);
                for(String q:r[1].split("\\|")){Risposta x=ia.chiedi(q,null,null);n++;if(k[0].equals(x.scheda)&&x.testo.contains(c.testi[z])){ok++;continue;}boolean p=x.scheda==null&&x.seguiti!=null&&Arrays.asList(x.seguiti).contains(c.titolo);if(p)pro++;else if(k[0].equals(x.scheda))altra++;
                    System.out.println("  "+(p?"proposta ":"NO ")+r[0]+" "+c.nomi[z]+" <- "+(x.scheda==null?Arrays.toString(x.seguiti):x.scheda+"/"+x.sezione+" "+(man.scheda(x.scheda)!=null?man.scheda(x.scheda).nomi[x.sezione]:x.titolo))+" | "+q);}}
            System.out.println("sezioni: "+ok+" su "+n+" giuste, "+pro+" schede proposte, "+altra+" scheda giusta ma sezione diversa, "+(n-ok-pro-altra)+" altra scheda");
        }else if(cosa.equals("nomina")){
            int n=0;for(String f:new java.io.File(dir).list())if(f.startsWith("prova")||f.startsWith("emergenze")||f.startsWith("soli")||f.startsWith("domande"))for(String l:java.nio.file.Files.readAllLines(new java.io.File(dir,f).toPath()))if(!l.startsWith("#"))for(String q:l.replaceAll("^[^:]*: |^.* ## ","").split("\\|")){if(q.trim().isEmpty())continue;Risposta x=ia.chiedi(q.split("/")[0],null,null);if(x.scheda!=null&&x.scheda.startsWith("wiki:"))x.testo=x.testo.substring(x.testo.length()/2);if((x.testo+Arrays.toString(x.seguiti)).matches("(?s).*\\b112\\b.*")){n++;if(v)System.out.println("  "+x.scheda+"/"+x.sezione+" | "+q);}}
            System.out.println("risposte che nominano il 112: "+n);
        }else if(cosa.startsWith("voti-")){
            ia.prepara();for(String[] r:leggi(dir+"/"+cosa.substring(5)+".txt",": "))for(String q:r[1].split("\\|")){
                String[] z=q.trim().split("/");q=z[0];z[0]=r[0].split("/")[0];Ia.Dom d=ia.new Dom(q,ia.pacco());float[] m=ia.manuali(d,null,null);int s=0,b=-1,n=ia.indice.quante();for(int i=0;i<n;i++)if(m[i]>m[s])s=i;for(int i=0;i<n;i++)if(ia.indice.di[i]!=ia.indice.di[s]&&(b<0||m[i]>m[b]))b=i;
                System.out.printf("%s\t%.2f\t%.2f\t%s\t%s\t%s%n",Arrays.asList(z).contains(ia.indice.scheda[ia.indice.di[s]])?"ok":"NO",m[s],m[s]-m[b],ia.indice.scheda[ia.indice.di[s]],ia.indice.scheda[ia.indice.di[b]],q);}
        }else if(cosa.equals("wiki")){
            int[] n=new int[2],ok=new int[2];int k=0;long t=System.nanoTime();
            for(String[] r:leggi(dir+"/prova-wiki"+due+".txt"," ## ")){
                Risposta x=ia.chiedi(r[1],null,null);boolean s=Pattern.compile(r[0],Pattern.CASE_INSENSITIVE).matcher(x.testo+" "+x.titolo).find()&&x.scheda!=null;n[k&1]++;if(s)ok[k&1]++;
                if(v&&!s&&(k&1)==0||a.length>4)System.out.println((s?"  ok ":"  NO ")+r[1]+" -> ["+x.scheda+" "+x.titolo+"] "+corto(x.testo));if(v&&!s&&(k&1)==0){float[] w=new float[4];Risposta e=ia.enciclopedia(r[1],ia.new Dom(r[1],ia.pacco()),-1,w);System.out.println("       wiki "+Arrays.toString(w)+" "+(e==null?"-":e.scheda+" "+e.titolo+" "+corto(e.testo)));}k++;
            }
            System.out.printf("enciclopedia: %d su %d mentre si regola, %d su %d mai guardate, %d ms l'una, %d file aperti l'una%n",ok[0],n[0],ok[1],n[1],(System.nanoTime()-t)/1000000/(n[0]+n[1]),javax.microedition.io.Connector.aperti/(n[0]+n[1]));
        }else if(cosa.equals("numeri")){
            for(int g=0;g<2;g++){int k=0;for(String[] r:leggi(dir+(g==0?"/prova.txt":"/prova-wiki.txt"),g==0?": ":" ## "))for(String q:g==0?r[1].split("\\|"):new String[]{r[1]}){
                if(q.trim().isEmpty()||g==1&&(k++&1)==1)continue;ia.prepara();Ia.Dom d=ia.new Dom(q,ia.pacco());float[] m=ia.manuali(d,null,null),c=ia.indice.senso(d.senso);int s=0,b=0,n=ia.indice.quante();for(int i=0;i<n;i++){if(m[i]>m[s])s=i;if(c[i]>c[b])b=i;}
                float[] w=new float[4];Risposta e=ia.enciclopedia(q,d,-1,w);boolean ok=g==0?ia.indice.scheda[ia.indice.di[s]].equals(r[0]):e!=null&&Pattern.compile(r[0],Pattern.CASE_INSENSITIVE).matcher(e.testo+e.titolo).find();
                System.out.printf("%s\t%d\t%.2f\t%.2f\t%.2f\t%.2f\t%.2f\t%.0f\t%.2f\t%s%n",g==0?"M":"W",ok?1:0,m[s],c[b],c[c.length-1],w[0],w[1],w[2],w[3],q);}}
        }else if(cosa.equals("chiedi")){
            Risposta p=null;BufferedReader b=new BufferedReader(new InputStreamReader(System.in,"UTF-8"));String l;String[] note={"Le chiavi di casa sono nel cassetto della cucina","Targa auto AB123CD"};
            while((l=b.readLine())!=null){if(l.isEmpty()){p=null;continue;}p=ia.chiedi(l,p,note);System.out.println("> "+l+"\n   ["+p.scheda+"/"+p.sezione+" "+p.titolo+" | "+p.fonte+"] "+(v?p.testo:corto(p.testo))+"\n   "+Arrays.toString(p.seguiti));}
        }else if(cosa.equals("cerca"))for(Risposta r:ia.cerca(a[3]))System.out.println(r.scheda+" "+r.titolo+" | "+corto(r.testo));
    }
}
