import java.util.*;
/** Prove su PC: conti, conversioni, Sole, Luna, distanze. Si lanciano con tools/prove.sh. */
public final class Prove {
    static int male,fatte;
    static void uguale(String d,String atteso){String r;try{r=Calc.prova(d);}catch(Throwable e){r=e.toString();}fatte++;if(atteso==null?r!=null:!atteso.equals(r)){male++;System.out.println("NO  "+d+"  atteso "+atteso+"  avuto "+r);}}
    static void conto(String e,double v){double r=Calc.conto(e);fatte++;if(!(Math.abs(r-v)<=1e-9*Math.max(1,Math.abs(v)))){male++;System.out.println("NO  "+e+" = "+r+" atteso "+v);}}
    static void vicino(String n,double r,double v,double tol){fatte++;if(!(Math.abs(r-v)<=tol)){male++;System.out.println("NO  "+n+" "+r+" atteso "+v);}}
    static long t(int a,int m,int g,int h,int min){java.util.Calendar c=java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));c.clear();c.set(a,m-1,g,h,min);return c.getTime().getTime();}
    /** L'elenco alfabetico: pagine in ordine, nessuna voce persa, ricerca per inizio del titolo. */
    static void titoli(){
        try{
            int n=0;String prima="";boolean ordine=true;for(int k=0;k<Titoli.quanti();k++){java.util.Vector v=Titoli.leggi(k,1<<24);n+=v.size();for(int i=0;i<v.size();i++){String c=Titoli.chiave((String)((Object[])v.elementAt(i))[0]);if(c.compareTo(prima)<0)ordine=false;prima=c;}}
            vicino("voci in elenco",n,79988,0);vicino("ordine",ordine?1:0,1,0);
            java.util.Vector v=Titoli.prefisso("penicil",1<<24,12);fatte++;boolean c=false;for(int i=0;i<v.size();i++)c|=((Object[])v.elementAt(i))[0].equals("Penicillina");if(!c){male++;System.out.println("NO prefisso");}
            vicino("solo telefono",Titoli.prefisso("a",12000,5).size(),0,0);v=Titoli.prefisso("roma",12000,12);vicino("dodici",v.size(),12,0);fatte++;for(int i=0;i<v.size();i++)if(((Integer)((Object[])v.elementAt(i))[1]).intValue()>=12000){male++;System.out.println("NO voce della microSD");break;}
            java.util.Vector m=Titoli.leggi(Titoli.lettera(13),1<<24);fatte++;if(!Titoli.chiave((String)((Object[])m.elementAt(0))[0]).startsWith("m")){male++;System.out.println("NO lettera M");}
        }catch(Exception e){male++;fatte++;System.out.println("NO titoli "+e);}
    }
    public static void main(String[] x)throws Exception{
        java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("Europe/Rome"));
        uguale("quanto fa 2 più 3 più 4?","2 + 3 + 4 = 9");uguale("2 più 3 per 4","2 + 3 × 4 = 14");uguale("Il 15% di 80","15% × 80 = 12");uguale("il 15 per cento di 80","15% × 80 = 12");
        uguale("1.000 km in m","1.000 km = 1.000.000 m");uguale("1,5 km in metri","1,5 km = 1.500 m");uguale("10 miglia in km","10 miglia = 16,09344 km");uguale("quanti metri sono 3 km","3 km = 3.000 m");uguale("quante once sono 100 g?","100 g = 3,527396195 once");
        uguale("100 gradi fahrenheit in celsius","100 °F = 37,77777778 °C");uguale("-10 c in f","-10 °C = 14 °F");uguale("radice quadrata di 16","√ 16 = 4");uguale("7 diviso 0","Non si può dividere per zero.");uguale("100-20-30","100-20-30 = 50");uguale("2 alla 10","2 ^ 10 = 1.024");
        uguale("come curo una ferita",null);uguale("22/12/2026",null);uguale("la guerra del 1915-1918",null);uguale("112",null);uguale("cosa fare in 3 giorni a casa",null);uguale("quante calorie servono in 1 giorno",null);uguale("5 kg in metri",null);uguale("12 volt in 2 batterie",null);
        conto("200+10%",220);conto("200-10%",180);conto("50%*10",5);conto("10%+1",1.1);conto("2^3^2",512);conto("-2^2",-4);conto("(1+2)*3",9);conto("2(3+4)",14);conto("√9+1",4);conto("sen(30)",.5);conto("1.000+1",1001);conto("1.5+1",2.5);conto("0.125*8",1);conto("1.234.567,5",1234567.5);conto("9^0,5",3);conto("log(1000)",3);conto("100-20-30",50);
        double la=41.8955,lo=12.4823;long[] g=Cielo.giorno(t(2026,12,22,10,0),la,lo,-.833);
        vicino("alba Roma 22/12",(g[0]-t(2026,12,22,6,34))/60000.,0,3);vicino("tramonto Roma 22/12",(g[2]-t(2026,12,22,15,42))/60000.,0,3);
        vicino("luna piena",(Cielo.prossima(t(2026,12,22,10,0),180)-t(2026,12,24,1,28))/3600000.,0,2);vicino("luna nuova",(Cielo.prossima(t(2026,12,22,10,0),0)-t(2027,1,7,20,24))/3600000.,0,2);
        double[] d=Cielo.dove(g[1],la,lo);vicino("sole a mezzogiorno verso sud",d[1],180,.5);vicino("altezza a mezzogiorno",d[0],90-la-23.43,.2);
        vicino("Roma Milano",Mate.distanza(la,lo,45.4642,9.19),477000,3000);vicino("rotta est",Mate.rotta(0,0,0,1),90,.001);vicino("rotta ovest",Mate.rotta(0,1,0,0),270,.001);
        for(double v=35;v<48;v+=1.7)vicino("Mercatore",Mate.lat(Mate.my(v)),v,1e-6);vicino("Mercatore lon",Mate.lon(Mate.mx(12.4823)),12.4823,1e-6);
        String s="à «prova» € … è";fatte++;if(!Disco.testo(Disco.utf8(s)).equals(s)){male++;System.out.println("NO utf8");}
        fatte++;if(!Disco.testo(new byte[]{'c','i','t','t',(byte)0xE0}).equals("città")){male++;System.out.println("NO latin1");}
        long o=t(2026,12,22,10,0);Voce k=new Voce(Voce.SCORTA);k.data=o;Scorta w=new Scorta();w.q=12;w.c=2.5;w.un="litri";w.scade=20261225;k.sotto=w.scrivi();w=Scorta.da(k);
        vicino("resta",w.resta(k,o+2*Scorta.G),7,1e-9);vicino("resta mai sotto zero",w.resta(k,o+9*Scorta.G),0,0);vicino("orologio indietro",w.resta(k,o-5*Scorta.G),12,0);vicino("giorni",w.giorni(k,o),4,0);vicino("urgenza",w.urgenza(k,o),3,0);
        vicino("scade oggi",Scorta.allaScadenza(20261222,o),0,0);vicino("scaduta ieri",Scorta.allaScadenza(20261221,t(2026,12,22,22,59)),-1,0);vicino("ora legale",Scorta.allaScadenza(20270401,t(2027,3,20,23,30)),11,0);vicino("anno",Scorta.allaScadenza(20271222,o),365,0);
        vicino("data",Scorta.data("12032027"),20270312,0);vicino("mese",Scorta.data("022028"),20280229,0);vicino("31 aprile",Scorta.data("31042027"),0,0);vicino("29 febbraio 2027",Scorta.data("29022027"),0,0);vicino("corta",Scorta.data("1203"),0,0);
        fatte++;if(!Scorta.num(2.50).equals("2,5")||!Scorta.num(10).equals("10")||!Scorta.num(120).equals("120")||!Scorta.num(0).equals("0")){male++;System.out.println("NO numeri");}
        vicino("batteria",Batteria.stima(80,60,7200000),6,0);vicino("batteria presto",Batteria.stima(80,78,7200000),-1,0);
        fatte++;int[] mi=Foto.miniatura(new byte[]{(byte)0xFF,(byte)0xD8,(byte)0xFF,(byte)0xE1,0,(byte)0xFF,(byte)0xD8,(byte)0xFF,1,(byte)0xFF,(byte)0xD9,0,0});if(mi==null||mi[0]!=5||mi[1]!=6){male++;System.out.println("NO miniatura");}
        Viaggio vi=new Viaggio();vi.avvia();long h=o;vi.passo(45,9,5,1,h);for(int i=1;i<=100;i++)vi.passo(45+i*.0001,9,5,1.5f,h+i*8000);vicino("viaggio dritto",vi.metri,1112,15);vicino("massima",vi.max,1.5,1e-6);
        double pri=vi.metri;for(int i=0;i<200;i++)vi.passo(45.01+(i%2)*.00003,9,10,0,h+900000+i*1000);vicino("da fermi non cresce",vi.metri,pri,1);vi.passo(46,9,5,1,h+1200000);vicino("salto impossibile",vi.metri,pri,1);vi.ferma();vi.passo(46.1,9,5,1,h+2200000);vicino("fermo",vi.metri,pri,1);
        Gps.sessagesimali=true;fatte++;String gg=Gps.gradi(37.29295,"N","S")+Gps.gradi(-13.99999999,"E","O");Gps.sessagesimali=false;if(!gg.equals("37°17'34,6\" N14°00'00,0\" O")){male++;System.out.println("NO gradi "+gg);}
        fatte++;if(!(Morse.di('s')+Morse.di('o')+Morse.di('q')+Morse.di('7')+Morse.di('!')).equals("...-----.---...")){male++;System.out.println("NO morse");}
        Antenna an=new Antenna();String ri="NF1;7;1;0;12,40,180,30;5,-1,-1,0;30,70,10,41;7   \n";fatte++;if(!an.leggi(ri,1000)||an.viva(1000)||an.visti.size()!=3||((int[])an.visti.elementAt(0))[0]!=30||an.stato!=1){male++;System.out.println("NO antenna");}
        fatte++;an.leggi(ri,2000);boolean ferma=!an.viva(2000);an.leggi("NF1;8;2;4;8",3000);if(!ferma||!an.viva(3000)||an.viva(12000)||an.usati!=4||an.visti.size()!=0){male++;System.out.println("NO antenna viva");}
        fatte++;if(an.leggi("NF1;9;1;0;12,40,18",1)||an.leggi("",1)||an.leggi("NF1;9;1;0;12,4;9",1)||an.stato!=2){male++;System.out.println("NO antenna a meta'");}
        titoli();tre();
        ProveCrea.tutte();System.out.println(fatte-male+" su "+fatte);System.exit(male>0?1:0);
    }
    static void vero(String n,boolean b){fatte++;if(!b){male++;System.out.println("NO "+n);}}
    static void scorta(Vector v,String t,double q,double c,String un){Voce k=new Voce(Voce.SCORTA);k.titolo=t;k.data=0;Scorta w=new Scorta();w.q=q;w.c=c;w.un=un;k.sotto=w.scrivi();v.addElement(k);}
    /** Le parti nuove della 3.0. */
    static void tre()throws Exception{
        vero("ore scritte",Sveglie.minuti("0730")==450&&Sveglie.minuti("730")==450&&Sveglie.minuti("7")==420&&Sveglie.minuti("2359")==1439&&Sveglie.minuti("2400")<0&&Sveglie.minuti("0760")<0&&Sveglie.minuti("")<0&&Sveglie.minuti("12345")<0);
        TimeZone z=TimeZone.getDefault();TimeZone.setDefault(TimeZone.getTimeZone("Europe/Rome"));
        vicino("sveglia oggi",Sveglie.alle(450,t(2026,12,24,5,0))-t(2026,12,24,6,30),0,0);vicino("sveglia domani",Sveglie.alle(450,t(2026,12,24,6,30))-t(2026,12,25,6,30),0,0);
        vicino("sveglia col cambio d'ora",Sveglie.alle(450,t(2027,3,27,12,0))-t(2027,3,28,5,30),0,0);vicino("ogni giorno col cambio d'ora",Sveglie.dopo(t(2027,3,27,6,30),1440,t(2027,3,27,6,30))-t(2027,3,28,5,30),0,0);vicino("mezzanotte col cambio d'ora",Sveglie.alle(0,t(2027,10,31,10,0))-t(2027,10,31,23,0),0,0);TimeZone.setDefault(z);
        vicino("ripetuta saltando le perse",Sveglie.dopo(1000,30,1000+100*60000L),1000+120*60000L,0);
        Vector v=new Vector();vicino("acqua ignota",Piano.acqua(v,0),-1,0);scorta(v,"Acqua in bottiglia",12,0,"litri");scorta(v,"Acqua nelle taniche",20,0,"litri");scorta(v,"Riso",5,0,"kg");vicino("acqua",Piano.acqua(v,0),32,1e-9);
        vero("durata",Piano.durata(0).equals("finita")&&Piano.durata(.5).equals("meno di un giorno")&&Piano.durata(3).startsWith("3"));
        Percorso[] g=Percorso.tutti();vero("guide",g.length==9);for(int i=0;i<g.length;i++)vero("guida "+g[i].id,g[i].passi.length>1&&Percorso.da(g[i].id)==g[i]&&g[i].titolo.length()>0);
        RadioNativa r=new RadioNativa(null);
        vero("radio riga",r.leggi("NFR1;100;1;1;6;0;94100000;40;87500000;108000000;1;  Noi;100      ")&&r.stato==1&&r.fatto==6&&r.frequenza==94100000&&r.forza==40&&r.nome.equals("Noi")&&r.minima()==875000&&r.massima()==1080000);
        vero("radio a meta'",!r.leggi("NFR1;101;1;1;7;0;94100000;40;87500000;108000000;1;Noi;100")&&!r.leggi("")&&!r.leggi("NFR1;101;1;1;7")&&r.fatto==6);
        vero("radio senza auricolari",r.leggi("NFR1;5;-12056;1;0;0;0;-1;0;0;0;;5")&&r.stato==-12056&&r.nome.length()==0);vero("radio comando",RadioNativa.riga(12,1,87500000).equals("12;1;87500000;12;"));
    }
}
