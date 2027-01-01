import java.util.*;
import java.io.*;
import java.util.zip.*;
/** Prove di «Crea app»: gestionali, motore dei giochi, livelli che si possono finire, JAR fatto dal telefono. */
final class ProveCrea {
    static void s(String n,Object r,Object v){Prove.fatte++;if(!String.valueOf(r).equals(String.valueOf(v))){Prove.male++;System.out.println("NO  "+n+"  atteso "+v+"  avuto "+r);}}
    static String[] v(String... a){return a;}
    static App giro(App a){return (App)App.tutte(a.scrivi(true)).elementAt(0);}
    static void raccolta(){
        Raccolta a=Raccolta.parole("Voglio un gestionale per i clienti con telefono, debito e pagato");
        s("nome",a.nome,"Clienti");s("campi",a.campi.size(),4);s("primo campo aggiunto",a.campo(0).nome,"Nome");s("telefono",a.campo(1).tipo,Campo.TESTO);s("debito",a.campo(2).tipo+a.campo(2).extra,"1€");s("pagato",a.campo(3).tipo,Campo.SINO);
        a=Raccolta.parole("Vendite: articolo, quantità, prezzo, totale, stato (nuovo/usato), data");s("conto",a.campo(3).extra,"#1|*|#2|€");s("scelta",a.campo(4).extra,"Nuovo|Usato");s("data",a.campo(5).tipo,Campo.DATA);
        a.righe.addElement(v("Pane","3","1.5","","Nuovo","20261224"));a.righe.addElement(v("Olio\tbuono \\n\nriga","2","10","","Usato","20261130"));a.righe.addElement(v("Àncora","","7","","",""));
        s("totale",a.mostra(a.riga(0),3),"4,50 €");s("totale 2",a.mostra(a.riga(1),3),"20 €");s("prodotto senza quantita'",a.mostra(a.riga(2),3),"");s("data mostrata",a.mostra(a.riga(0),5),"24/12/2026");
        Raccolta b=(Raccolta)giro(a);s("andata e ritorno",b.scrivi(true),a.scrivi(true));s("caratteri speciali",b.riga(1)[0],"Olio\tbuono \\n\nriga");s("senza dati",((Raccolta)App.tutte(a.scrivi(false)).elementAt(0)).righe.size(),0);
        a.ordine=0;Vector o=a.scegli("",-1,"");s("ordine",((String[])o.elementAt(0))[0],"Àncora");a.ordine=7;o=a.scegli("",-1,"");s("ordine per totale",((String[])o.elementAt(0))[1]+((String[])o.elementAt(2))[0],"2Àncora");
        s("cerca senza accenti",a.scegli("ancora",-1,"").size(),1);s("cerca due parole",a.scegli("pane nuovo",-1,"").size(),1);s("filtro",a.scegli("",4,"Usato").size(),1);
        double[] t=a.somma(a.righe,3);s("somma",t[0]+" "+t[1]+" "+t[2]+" "+t[3],"2.0 24.5 4.5 20.0");s("mesi",((Object[])a.gruppi(a.righe,5).elementAt(0))[0],"dicembre 2026");
        s("in uso",a.usato(1),"Totale");s("libero",a.usato(4),null);a.sali(2);s("spostato",a.campo(1).nome+a.campo(3).extra+a.riga(0)[1],"Prezzo#2|*|#1|€1.5");s("conto dopo lo spostamento",a.mostra(a.riga(0),3),"4,50 €");s("ordine segue",a.ordine,7);
        a.togli(4);s("tolto",a.campi.size()+a.riga(0)[4],"520261224");a.aggiungi(new Campo(Campo.SINO,"Ok",""));s("aggiunto",a.riga(0).length,6);
        a.cambia(1,Campo.TESTO,"");s("numero in testo",a.riga(0)[1],"1,5 €".substring(0,1)+",50 €");
        a=new Raccolta();a.nome="x";a.campi.addElement(new Campo(Campo.TESTO,"A",""));a.campi.addElement(new Campo(Campo.TESTO,"B",""));a.righe.addElement(v("q","1.250,5"));a.cambia(1,Campo.NUMERO,"");s("testo in numero",a.mostra(a.riga(0),1),"1.250,5");
        s("euro",Raccolta.mostra(1234.5,"€")+Raccolta.mostra(-.004,"€")+Raccolta.mostra(2.675,"€"),"1.234,50 €0 €2,68 €");s("conto con +",Raccolta.valore("12+5"),17.0);s("negativo",Raccolta.valore("-3,5"),-3.5);
        b=new Raccolta();b.nome="x";b.campi.addElement(new Campo(Campo.NUMERO,"B","kg"));b.campi.addElement(new Campo(Campo.TESTO,"C",""));b.eredita(a);s("eredita",b.campi.size()+b.riga(0)[2]+b.mostra(b.riga(0),0),"3q1.250,5 kg");
        s("csv",a.csv(),"\uFEFF\"A\";\"B\"\r\n\"q\";1250,5\r\n");
        // Un conto che usa se stesso non deve bloccare il telefono.
        a.campi.addElement(new Campo(Campo.CONTO,"G","#2|+|1|"));a.righe.setElementAt(v("q","1",""),0);a.mostra(a.riga(0),2);s("giro chiuso",1,1);
        s("rovinato",App.tutte("NIGHTFALLS-APP\t1\tgestionale\nnome\tX\ncampo\t0\tA\t\nvoce\tuno").size(),0);s("altro testo",App.tutte("ciao\n\n").size(),0);s("file",App.file("Caffè & tè, 2"),"Caffe-te-2");
        a=new Raccolta();a.nome="g";a.fine();for(int i=0;i<3000;i++)a.righe.addElement(v("voce "+(i*7919%3000)));a.ordine=0;long q=System.currentTimeMillis();s("tremila voci",((String[])a.scegli("",-1,"").elementAt(2999))[0],"voce 999");
    }
    static Gioco modello(String n){Vector l=Modelli.tutti();for(int i=0;i<l.size();i++){String[] m=(String[])l.elementAt(i);if(m[1].equals(n))return (Gioco)App.tutte(m[5]).elementAt(0);}return null;}
    static Gioco piccolo(boolean lato,int scopo,String[] cose,String... righe){
        Gioco g=new Gioco();g.nome="p";g.lato=lato;g.scopo=scopo;Vector pr=Modelli.pronti();Cosa e=new Cosa();e.nome="Eroe";g.cose.addElement(e);for(String c:cose)for(int i=0;i<pr.size();i++)if(((Cosa)pr.elementAt(i)).nome.equals(c))g.cose.addElement(pr.elementAt(i));
        String[] a=new String[15];a[0]="livello";a[1]="10";a[2]="12";for(int i=0;i<12;i++)a[i+3]=i>=12-righe.length?righe[i-12+righe.length]:"..........";g.leggi(a);g.fine();return g;
    }
    static void vai(Mondo w,int dir,int passi){for(int i=0;i<passi&&w.stato==Mondo.GIOCA;i++)w.passo(dir,false);}
    static final int S=Mondo.SX,D=Mondo.DX,U=Mondo.SU,G=Mondo.GIU;
    static void motore(){
        Mondo w=new Mondo(piccolo(false,Gioco.TUTTO,v("Muro","Moneta","Chiave","Porta","Cassa"),"B.........","ACBEC.....","B.D......."),0,1);
        // Eroe, muro, moneta, chiave, porta, cassa: A,B,C,D,E,F
        vai(w,D,9);s("prende",w.punti+" "+w.manca+" "+w.ex,"1 2 36");vai(w,D,9);s("muro",w.ex,36);
        w=new Mondo(piccolo(false,Gioco.TUTTO,v("Muro","Moneta","Chiave","Porta","Cassa"),"AEC.D....."),0,1);vai(w,D,20);s("porta chiusa",w.stato+w.messaggio+w.ex,"4Ti serve: Chiave0");
        w=new Mondo(piccolo(false,Gioco.TUTTO,v("Muro","Moneta","Chiave","Porta","Cassa"),"ADEC......"),0,1);vai(w,D,60);s("porta aperta e vinto",w.stato,Mondo.VINTO);
        w=new Mondo(piccolo(false,Gioco.TUTTO,v("Cassa","Muro","Moneta"),"AB.BC....D"),0,1);vai(w,D,60);s("spinge finche' puo'",w.ex/36+" "+w.x[0]/36+" "+w.x[1]/36,"1 2 3");
        // di lato: Eroe, terreno, moneta, mostro, spine, molla, pedana
        String[] c=v("Terreno","Moneta","Mostro","Spine","Molla","Pedana","Uscita");
        w=new Mondo(piccolo(true,Gioco.ESCI,c,"A.........","..........","BBBBBBBBBB"),0,1);vai(w,0,40);s("cade e si ferma",w.ey+" "+w.aterra,"360 true");int y=w.ey;w.passo(U,false);int min=y;for(int i=0;i<40;i++){w.passo(0,false);min=Math.min(min,w.ey);}s("salta due caselle, non tre",(y-min)/36,2);s("torna giu'",w.ey,360);
        w=new Mondo(piccolo(true,Gioco.ESCI,c,"A..D......","BBBBBBBBBB"),0,1);int vite=w.vite;for(int i=0;i<200&&w.vite==vite&&w.nemici>0;i++)w.passo(D,false);s("mostro addosso",w.vite,vite-1);s("torna all'inizio",w.ex,0);
        w=new Mondo(piccolo(true,Gioco.ESCI,c,"A.........","..........","..........","D.........","BBBBBBBBBB"),0,1);w.dx[0]=1;for(int i=0;i<300&&w.nemici>0&&w.stato==0;i++){w.x[0]=w.tx[0]=0;w.passo(0,false);}s("schiacciato dall'alto",w.nemici+" "+w.punti,"0 3");
        w=new Mondo(piccolo(true,Gioco.ESCI,c,"A.........","BB......BB"),0,1);for(int i=0;i<300&&w.stato==0;i++)w.passo(D,false);s("nel vuoto fino a perdere",w.stato+" "+w.vite,Mondo.PERSO+" 0");
        w=new Mondo(piccolo(true,Gioco.ESCI,c,".A........","BG......BB"),0,1);int max=0;for(int i=0;i<400&&w.stato==0;i++){w.passo(0,false);max=Math.max(max,w.ex);}s("la pedana lo porta",max/36>=6&&w.vite==3,true);
        w=new Mondo(piccolo(true,Gioco.ESCI,c,"A..H......","BBBBBBBBBB"),0,1);vai(w,D,60);s("bandiera",w.stato,Mondo.VINTO);
        Gioco g=piccolo(false,Gioco.COLPISCI,v("Mostro"),"A...B.....");g.spara=1;w=new Mondo(g,0,1);w.gx=1;for(int i=0;i<200&&w.stato==0;i++)w.passo(0,true);s("spara",w.stato,Mondo.VINTO);
        g=piccolo(false,Gioco.RESISTI,v("Mostro"),"A.........");g.quanti=2;w=new Mondo(g,0,1);vai(w,0,59);s("resiste",w.stato,0);vai(w,0,1);s("ha resistito",w.stato,Mondo.VINTO);
        g=piccolo(false,Gioco.TUTTO,v("Moneta"),"A........B");g.tempo=1;g.vite=1;w=new Mondo(g,0,1);vai(w,0,40);s("tempo scaduto",w.stato,Mondo.PERSO);
        s("senza eroe",piccolo(false,0,v("Moneta"),"B").manca(0).startsWith("Metti l'eroe"),true);g=piccolo(false,0,v("Moneta","Muro"),"ACB");g.togli(1);s("togli oggetto",g.livello(0).m[110]+" "+g.livello(0).m[111]+" "+g.livello(0).m[112],"1 2 0");
        Livello l=new Livello();l.m[110]=1;l.misura(20,24);s("allarga",l.dove(1),23*20);l.misura(10,12);s("stringe",l.dove(1),110);
    }
    /** Il motore non deve mai rompersi o incastrare l'eroe nei muri, qualsiasi cosa si tocchi. */
    static void caso(){
        Random r=new Random(5);Vector l=Modelli.tutti();int rotti=0;for(int i=0;i<l.size();i++){String[] m=(String[])l.elementAt(i);if(!m[0].equals("gioco"))continue;for(int z=0;z<20;z++){Gioco g=(Gioco)App.tutte(m[5]).elementAt(0);for(int k=0;z>9&&k<g.livelli.size();k++){byte[] b=g.livello(k).m;for(int j=0;j<b.length;j++)if(b[j]!=1&&r.nextInt(4)==0)b[j]=(byte)(r.nextInt(g.cose.size())==0?0:2+r.nextInt(g.cose.size()-1));}
            if(z>14)for(int j=1;j<g.cose.size();j++){Cosa c=g.cosa(j);c.muove=r.nextInt(6);c.blocca=r.nextInt(3);c.tocco=r.nextInt(7);c.colpibile=r.nextBoolean();}g.lato=z%2==0?g.lato:!g.lato;g.spara=r.nextInt(3);g.vite=9;
            Mondo w=new Mondo(g,0,z);int dir=0;try{for(int t=0;t<3000;t++){if(r.nextInt(12)==0)dir=new int[]{0,S,D,U,G,S|U,D|U}[r.nextInt(7)];w.passo(dir,r.nextInt(5)==0);w.continua();if(w.stato==Mondo.LIVELLO)w.apri(w.liv+1);if(w.stato!=0)break;
                int cx=(w.ex+18)/36,cy=(w.ey+18)/36;if(w.ex<-7||w.ex>w.w*36-29||cx>=0&&cy>=0&&cx<w.w&&cy<w.h&&w.ey>=0&&w.m[cy*w.w+cx]>0&&g.cosa(w.m[cy*w.w+cx]-1).blocca!=0)throw new RuntimeException("dentro un muro "+cx+","+cy);
                for(int j=0;j<w.n;j++)if(w.vivo[j]&&g.cosa(w.k[j]).muove!=Cosa.CADE&&(w.x[j]<0||w.y[j]<0||w.x[j]>=w.w*36||w.y[j]>=w.h*36))throw new RuntimeException("oggetto fuori");}}
            catch(RuntimeException e){rotti++;if(rotti<4){System.out.println(m[1]+" "+z+" "+e);if(e.getMessage()==null||e.getMessage().indexOf("entro")<0)e.printStackTrace(System.out);}}}}
        s("partite a caso senza guasti",rotti,0);
    }
    /** Casse: ricerca completa di tutte le mosse. */
    static int casse(Livello l,Gioco g){
        ArrayDeque<String> q=new ArrayDeque<String>();HashMap<String,Integer> f=new HashMap<String,Integer>();StringBuffer b=new StringBuffer();for(byte k:l.m)b.append((char)k);String t=b.toString().replace((char)4,(char)0);q.add(t);f.put(t,0);int[] d={1,-1,l.w,-l.w};
        while(!q.isEmpty()){String s=q.poll();boolean ok=true;for(int i=0;i<l.m.length;i++)if(l.m[i]==4&&s.charAt(i)!=3)ok=false;if(ok)return f.get(s);int e=s.indexOf(1);for(int x:d){char c=s.charAt(e+x);char[] n=s.toCharArray();if(c==2)continue;if(c==3){if(s.charAt(e+2*x)!=0)continue;n[e+2*x]=3;}n[e]=0;n[e+x]=1;String z=new String(n);if(!f.containsKey(z)){f.put(z,f.get(s)+1);q.add(z);}}if(f.size()>3000000)return -2;}
        return -1;
    }
    /** Dall'alto: tutto quello che serve si raggiunge, porte e chiavi comprese? */
    static String raggiunge(Gioco g,int n){
        Livello l=g.livello(n);boolean[] v=new boolean[l.m.length];int[] k=new int[g.cose.size()];boolean[] preso=new boolean[l.m.length];boolean altro=true;
        while(altro){altro=false;Arrays.fill(v,false);ArrayDeque<Integer> q=new ArrayDeque<Integer>();int e=l.dove(1);q.add(e);v[e]=true;
            while(!q.isEmpty()){int i=q.poll();int c=l.m[i]-1;if(c>0&&g.cosa(c).tocco==Cosa.PRENDI&&!preso[i]){preso[i]=true;k[c]++;altro=true;}int x=i%l.w,y=i/l.w;int[][] d={{1,0},{-1,0},{0,1},{0,-1}};for(int[] z:d){int a=x+z[0],b=y+z[1];if(a<0||b<0||a>=l.w||b>=l.h)continue;int j=b*l.w+a;if(v[j])continue;int m=l.m[j]-1;if(m>0){Cosa o=g.cosa(m);if(o.blocca==Cosa.PORTA&&!preso[j]){int s=g.indice(o.serve);if(k[s]==0)continue;k[s]--;preso[j]=true;altro=true;}else if(o.blocca==Cosa.MURO){if(o.tocco==Cosa.USCITA)v[j]=true;continue;}}v[j]=true;q.add(j);}}}
        for(int i=0;i<l.m.length;i++){int c=l.m[i]-1;if(c>0&&(g.cosa(c).tocco==Cosa.PRENDI&&!preso[i]||g.cosa(c).tocco==Cosa.USCITA&&!v[i]))return g.cosa(c).nome+" in "+i%l.w+","+i/l.w;}return null;
    }
    /** Di lato: prova a caso guidata verso destra, ripartendo ogni volta dal punto migliore (il mondo e' ripetibile dallo stesso seme). */
    static int corri(Gioco g,int n){
        Random r=new Random(3);ArrayList<int[]> meglio=new ArrayList<int[]>();int max=0;int[] mosse={D,D|U,D|U,D|U,0,S,U};
        for(int giro=0;giro<30000;giro++){int taglia=meglio.size()==0?0:Math.max(0,meglio.size()-r.nextInt(14));ArrayList<int[]> p=new ArrayList<int[]>(meglio.subList(0,taglia));Mondo w=new Mondo(g,n,9);for(int[] m:p)for(int i=0;i<m[1];i++)w.passo(m[0],false);
            int arrivo=w.ex;while(p.size()<taglia+16&&w.stato==0){int[] m={mosse[r.nextInt(mosse.length)],2+r.nextInt(22)};p.add(m);int vite=w.vite;for(int i=0;i<m[1]&&w.stato==0;i++)w.passo(m[0],false);if(w.vite<g.vite)break;if(w.stato==Mondo.LIVELLO||w.stato==Mondo.VINTO){int t=0;for(int[] a:p)t+=a[1];return t;}if(w.aterra&&w.ex>max){max=w.ex;meglio=new ArrayList<int[]>(p);}}
        }
        System.out.println("fermo alla colonna "+max/36);return -1;
    }
    static void livelli(){
        Vector l=Modelli.tutti();s("modelli",l.size(),17);for(int i=0;i<l.size();i++){String[] m=(String[])l.elementAt(i);App a=(App)App.tutte(m[5]).elementAt(0);s("modello "+m[1],giro(a).scrivi(true),a.scrivi(true));}
        Gioco g=modello("Casse");for(int i=0;i<g.livelli.size();i++){int k=casse(g.livello(i),g);s("casse "+(i+1)+" risolvibile",k>0,true);System.out.println("Casse, livello "+(i+1)+": "+k+" mosse");}
        for(String n:v("Labirinto","Avventura")){g=modello(n);for(int i=0;i<g.livelli.size();i++){s(n+" "+(i+1),raggiunge(g,i),null);s(n+" pronto",g.manca(i),null);}}
        g=modello("Salta e corri");for(int i=0;i<g.livelli.size();i++){int k=corri(g,i);s("piattaforme "+(i+1)+" si finisce",k>0,true);System.out.println("Salta e corri, livello "+(i+1)+": finito in "+k/30+" s");}
        g=modello("Pioggia di mele");s("mele",g.manca(0),null);int vinte=0;for(int z=0;z<20;z++){Mondo w=new Mondo(g,0,z);for(int t=0;t<30*300&&w.stato==0;t++){int b=-1,d=0;double m=1e9;for(int j=0;j<w.n;j++){if(w.ritardo[j]>0)continue;boolean male=g.cosa(w.k[j]).tocco==Cosa.MALE;int dx=w.x[j]-w.ex;if(male&&Math.abs(dx)<44&&w.y[j]>w.ey-150){d=dx>0?S:D;if(w.ex<30)d=D;if(w.ex>w.w*36-60)d=S;m=-1;}else if(!male&&w.y[j]>0&&m>0){double k=Math.abs(dx)-w.y[j]*.6;if(k<m){m=k;d=Math.abs(dx)<6?0:dx>0?D:S;}}}w.passo(d,false);}if(w.stato==Mondo.VINTO)vinte++;}
        s("mele, si vince",vinte>5,true);System.out.println("Pioggia di mele: un giocatore semplice vince "+vinte+" volte su 20");
        g=modello("Invasori");vinte=0;for(int z=0;z<20;z++){Mondo w=new Mondo(g,0,z);Random r=new Random(z);int d=D;for(int t=0;t<30*240&&w.stato<Mondo.PERSO;t++){if(w.stato==Mondo.LIVELLO)w.apri(w.liv+1);if(w.ex<=36)d=D;if(w.ex>=w.w*36-72)d=S;if(r.nextInt(40)==0)d=S+D-d;w.passo(d,false);}if(w.stato==Mondo.VINTO)vinte++;}
        Mondo q=new Mondo(modello("Labirinto"),0,1);q.punti=7;q.apri(1);q.punti=30;q.vite=9;q.rifai();s("rifai, punti",q.punti,7);s("rifai, vite",q.vite,3);s("rifai, livello",q.liv,1);q.vite=2;q.rifai();s("rifai, vite perse",q.vite,2);
        s("invasori, si vince",vinte>5,true);System.out.println("Invasori: un giocatore a caso vince "+vinte+" volte su 20");
    }
    static void jar()throws Exception{
        Raccolta a=Raccolta.parole("Caffè, tè: nome, prezzo");a.nome="Il caffè più buono, àèìòù 123";a.righe.addElement(v("Moka","2.5"));a.dis=((String[])Modelli.figure().elementAt(0))[1];
        ByteArrayOutputStream o=new ByteArrayOutputStream();Fabbrica.scrivi(o,ProveCrea.class.getResourceAsStream("/mini.dat"),a.nome,"1.0.7",a.dis,Disco.utf8(a.scrivi(true)));File f=new File("build/prove/fatta.jar");FileOutputStream w=new FileOutputStream(f);w.write(o.toByteArray());w.close();
        java.util.jar.JarFile j=new java.util.jar.JarFile(f,true);java.util.jar.Attributes m=j.getManifest().getMainAttributes();s("nome nel manifesto",m.getValue("MIDlet-Name"),"Il caffè più buono  àèìòù 123");s("versione",m.getValue("MIDlet-Version"),"1.0.7");s("midlet",m.getValue("MIDlet-1"),"Il caffè più buono  àèìòù 123,/icona.png,MiaApp");
        for(String r:new String(j.getInputStream(j.getEntry("META-INF/MANIFEST.MF")).readAllBytes(),"UTF-8").split("\r\n"))if(r.getBytes("UTF-8").length>72)s("riga lunga",r,"");
        int n=0;for(Enumeration<java.util.jar.JarEntry> e=j.entries();e.hasMoreElements();){java.util.jar.JarEntry x=e.nextElement();InputStream i=j.getInputStream(x);CRC32 c=new CRC32();byte[] b=i.readAllBytes();c.update(b);if(c.getValue()!=x.getCrc()||b.length!=x.getSize())s("crc "+x.getName(),0,1);n++;}s("file nel JAR",n,102);
        s("contenuto",new String(j.getInputStream(j.getEntry("app.txt")).readAllBytes(),"UTF-8"),a.scrivi(true));java.awt.image.BufferedImage p=javax.imageio.ImageIO.read(j.getInputStream(j.getEntry("icona.png")));s("icona",p.getWidth()+" "+Integer.toHexString(p.getRGB(20,2))+" "+(p.getRGB(0,0)>>>24),"48 ff8b5a2b 0");
    }
    static void tutte()throws Exception{raccolta();motore();livelli();caso();jar();}
}
