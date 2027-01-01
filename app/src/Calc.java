/** Conti e conversioni, scritti con i simboli o a parole. */
final class Calc {
    private String s;private int p;private boolean male;
    static double conto(String e){Calc c=new Calc();c.s=e;double v=c.somma();c.spazi();return c.male||c.p<c.s.length()?Double.NaN:v;}
    private void spazi(){while(p<s.length()&&s.charAt(p)==' ')p++;}
    private boolean c(char x){spazi();if(p<s.length()&&s.charAt(p)==x){p++;return true;}return false;}
    private double somma(){
        double a=prodotto();
        while(!male){
            boolean piu=c('+'),meno=!piu&&c('-');if(!piu&&!meno)break;
            double b=prodotto();if(percento){b=a*b;percento=false;}a=piu?a+b:a-b;
        }
        percento=false;return a;
    }
    private boolean percento;
    private double prodotto(){
        percento=false;double a=segno();
        while(!male){
            if(c('*')||c('×')){percento=false;double b=segno();a*=b;percento=false;}else if(c('/')||c('÷')||c(':')){percento=false;double b=segno();a/=b;percento=false;}
            else if(c('%')){a/=100;percento=true;}else{spazi();if(p<s.length()&&(s.charAt(p)=='('||Character.isLowerCase(s.charAt(p))||s.charAt(p)=='√')){percento=false;a*=segno();}else break;}
        }
        return a;
    }
    private double segno(){if(c('-'))return -segno();if(c('+'))return segno();double a=atomo();if(c('^')){double b=segno();a=potenza(a,b);}else if(c('²'))a*=a;else if(c('³'))a=a*a*a;return a;}
    static double potenza(double a,double b){
        if(b==(int)b&&Math.abs(b)<=1000){double r=1,q=a;int n=(int)Math.abs(b);while(n>0){if((n&1)==1)r*=q;q*=q;n>>=1;}return b<0?1/r:r;}
        return a<0?Double.NaN:a==0?0:Mate.exp(b*Mate.log(a));
    }
    private double atomo(){
        spazi();if(p>=s.length()){male=true;return 0;}
        if(c('(')){double v=somma();c(')');return v;}
        if(c('√'))return Math.sqrt(segno());
        int a=p;while(p<s.length()&&"0123456789.,".indexOf(s.charAt(p))>=0)p++;
        if(p>a){double v=numero(s.substring(a,p));if(v!=v)male=true;return v;}
        while(p<s.length()&&s.charAt(p)>='a'&&s.charAt(p)<='z')p++;
        String f=s.substring(a,p);if(f.equals("pi"))return Math.PI;if(f.equals("e"))return Math.E;
        if(f.length()==0){male=true;return 0;}double v=segno();
        if(f.equals("sqrt")||f.equals("radice"))return Math.sqrt(v);if(f.equals("sin")||f.equals("sen"))return pulito(Math.sin(Math.toRadians(v)));if(f.equals("cos"))return pulito(Math.cos(Math.toRadians(v)));
        if(f.equals("tan"))return Math.abs(v%180)==90?Double.NaN:Math.tan(Math.toRadians(v));if(f.equals("ln"))return Mate.log(v);if(f.equals("log"))return Mate.log(v)/2.302585092994046;
        male=true;return 0;
    }
    private static double pulito(double v){return Math.abs(v)<1e-15?0:v;}
    /** All'italiana: 1.000 = mille, 1.000,5 e 1,5. Il punto vale come virgola solo se non puo' dividere le migliaia. */
    static double numero(String x){
        int v=x.indexOf(','),d=x.indexOf('.');
        if(v>=0){if(x.indexOf(',',v+1)>=0)return Double.NaN;if(d>v)return Double.NaN;x=T.u(senza(x.substring(0,v)),".",x.substring(v+1));}
        else if(d>=0){boolean m=d>0&&d<=3&&x.charAt(0)!='0';for(int i=d;m&&i<x.length();i+=4)m=x.charAt(i)=='.'&&i+4<=x.length()&&x.substring(i+1,i+4).indexOf('.')<0;m=m&&(x.length()-d)%4==0;if(m)x=senza(x);}
        try{return Double.parseDouble(x);}catch(NumberFormatException e){return Double.NaN;}
    }
    private static String senza(String x){StringBuffer b=new StringBuffer();for(int i=0;i<x.length();i++)if(x.charAt(i)!='.')b.append(x.charAt(i));return b.toString();}
    /** Numero leggibile: punti fra le migliaia, virgola, al massimo dieci cifre che contano. */
    static String mostra(double v){
        if(v!=v||Double.isInfinite(v))return "impossibile";if(v==0)return "0";double a=Math.abs(v);
        if(a>=1e12||a<1e-6){int k=0;while(a>=10){a/=10;k++;}while(a<1){a*=10;k--;}return T.u(v<0?"-":"",togli(T.dec(a,6)),"×10^",T.n(k));}
        int cif=9;double q=a;while(q>=10&&cif>0){q/=10;cif--;}String s=togli(T.dec(a,cif));int c=s.indexOf(',');String i=c<0?s:s.substring(0,c),f=c<0?"":s.substring(c);
        StringBuffer b=new StringBuffer();for(int k=0;k<i.length();k++){if(k>0&&(i.length()-k)%3==0)b.append('.');b.append(i.charAt(k));}
        return T.u(v<0?"-":"",b.toString(),f);
    }
    private static String togli(String s){if(s.indexOf(',')<0)return s;int n=s.length();while(s.charAt(n-1)=='0')n--;if(s.charAt(n-1)==',')n--;return s.substring(0,n);}
    // ---- conversioni: nome mostrato, valore nell'unita' base, altri nomi
    static final String[] TIPI={"Lunghezza","Peso","Volume","Temperatura","Velocità","Superficie","Tempo","Dati","Energia","Pressione"};
    static final String[][][] UN={
        {{"mm",".001","millimetri millimetro"},{"cm",".01","centimetri centimetro"},{"m","1","metri metro mt"},{"km","1000","chilometri chilometro"},{"pollici",".0254","pollice inch in"},{"piedi",".3048","piede ft"},{"iarde",".9144","iarda yd"},{"miglia","1609.344","miglio mi"},{"miglia nautiche","1852","nm nmi"}},
        {{"mg",".000001","milligrammi milligrammo"},{"g",".001","grammi grammo gr"},{"hg",".1","etti etto"},{"kg","1","chili chilo chilogrammi chilogrammo"},{"q","100","quintali quintale"},{"t","1000","tonnellate tonnellata"},{"once",".028349523125","oncia oz"},{"libbre",".45359237","libbra lb lbs"}},
        {{"ml",".001","millilitri millilitro cc"},{"cl",".01","centilitri centilitro"},{"l","1","litri litro lt"},{"m³","1000","mc metricubi m3"},{"galloni US","3.785411784","galloni gallone gal"},{"cucchiai",".015","cucchiaio"},{"cucchiaini",".005","cucchiaino"},{"tazze",".25","tazza cup"}},
        {{"°C","0","c celsius gradi"},{"°F","1","f fahrenheit"},{"K","2","kelvin"}},
        {{"km/h","1","kmh chilometriorari"},{"m/s","3.6","ms metrialsecondo"},{"mph","1.609344","miglia/h"},{"nodi","1.852","nodo kn"}},
        {{"cm²",".0001","cm2 cmq"},{"m²","1","m2 mq metriquadri metriquadrati"},{"ettari","10000","ettaro ha"},{"km²","1000000","km2 kmq"},{"acri","4046.8564224","acro"}},
        {{"secondi","1","secondo s sec"},{"minuti","60","minuto min"},{"ore","3600","ora h"},{"giorni","86400","giorno gg"},{"settimane","604800","settimana"},{"anni","31557600","anno"}},
        {{"bit",".125","bits"},{"byte","1","b"},{"KB","1000","kilobyte"},{"MB","1000000","megabyte mega"},{"GB","1000000000","gigabyte giga"},{"TB","1000000000000","terabyte"},{"KiB","1024","kib"},{"MiB","1048576","mib"},{"GiB","1073741824","gib"}},
        {{"J","1","joule"},{"kJ","1000","kilojoule"},{"cal","4.184","calorie caloria"},{"kcal","4184","kilocalorie chilocalorie"},{"Wh","3600","wattora"},{"kWh","3600000","kilowattora chilowattora"}},
        {{"bar","1",""},{"Pa",".00001","pascal"},{"hPa",".001","millibar mbar"},{"atm","1.01325","atmosfere atmosfera"},{"psi",".0689475729",""}}};
    static double converti(int t,int a,int b,double v){
        if(t==3){double c=a==0?v:a==1?(v-32)/1.8:v-273.15;return b==0?c:b==1?c*1.8+32:c+273.15;}
        return v*Double.parseDouble(UN[t][a][1])/Double.parseDouble(UN[t][b][1]);
    }
    private static int[] unita(String s){
        s=s.trim();if(s.length()==0)return null;StringBuffer q=new StringBuffer();for(int i=0;i<s.length();i++)if(s.charAt(i)!=' ')q.append(s.charAt(i));String n=q.toString();
        if(n.startsWith("gradi")&&n.length()>5)n=n.substring(5);
        for(int t=0;t<UN.length;t++)for(int i=0;i<UN[t].length;i++){
            String k=T.piega(UN[t][i][0]);if(k.equals(s)||k.equals(n))return new int[]{t,i};
            String[] a=T.dividi(UN[t][i][2],' ');for(int j=0;j<a.length;j++)if(a[j].length()>0&&a[j].equals(n))return new int[]{t,i};
        }
        return null;
    }
    private static final String[] VIA={"quanto fanno","quanto fa","quanto e","quanti sono","quante sono","calcola","converti","quanto vale","risultato di","quanto corrisponde","quanto pesa","a quanto equivale","quanti","quante","quanto"};
    private static final String[][] PAROLE={{" piu "," + "},{" meno "," - "},{" per "," * "},{" moltiplicato * "," * "},{" x "," * "},{" diviso * "," / "},{" diviso "," / "},{" fratto "," / "},{" elevato alla "," ^ "},{" elevato a "," ^ "},{" alla "," ^ "},{" al quadrato "," ^ 2 "},{" al cubo "," ^ 3 "},{" percento","%"},{" per cento","%"},{" radice quadrata di "," sqrt "},{" radice di "," sqrt "},{"radice quadrata","sqrt"},{" % di "," % * "},{" pi greco "," pi "},{" aperta parentesi "," ( "},{" chiusa parentesi "," ) "}};
    private static String cambia(String s,String a,String b){int i;while((i=s.indexOf(a))>=0)s=T.u(s.substring(0,i),b,s.substring(i+a.length()));return s;}
    /** Risposta a una domanda scritta a parole, o null se non e' un conto. */
    static String prova(String d){
        StringBuffer q=new StringBuffer(T.piega(d));for(int i=0;i<q.length();i++)if(d.charAt(i)=='-')q.setCharAt(i,'-');String s=q.toString().trim();while(s.length()>0&&"?=!.".indexOf(s.charAt(s.length()-1))>=0)s=s.substring(0,s.length()-1).trim();
        for(int i=0;i<VIA.length;i++)if(s.startsWith(T.u(VIA[i]," "))){s=s.substring(VIA[i].length()).trim();i=-1;}
        if(s.startsWith("il ")||s.startsWith("la "))s=s.substring(3);
        boolean num=false;for(int i=0;i<s.length();i++)if(s.charAt(i)>='0'&&s.charAt(i)<='9')num=true;if(!num)return null;
        String c=conversione(s);if(c!=null)return c;
        s=T.u(" ",s," ");s=cambia(s," per cento","%");for(int i=0;i<PAROLE.length;i++)s=cambia(s,PAROLE[i][0],PAROLE[i][1]);
        s=cambia(s,"%  di ","% * ");s=cambia(s,"% di ","% * ");s=s.trim();
        boolean op=false;for(int i=1;i<s.length();i++)if("+*/^%×÷(-".indexOf(s.charAt(i))>=0)op=true;if(s.startsWith("sqrt")||s.startsWith("sin")||s.startsWith("cos")||s.startsWith("tan")||s.startsWith("log")||s.startsWith("ln")||s.startsWith("√"))op=true;
        if(!op||data(s))return null;double v=conto(s);return Double.isInfinite(v)||v!=v&&s.endsWith("/ 0")?"Non si può dividere per zero.":v!=v&&!s.startsWith("sqrt")?null:T.u(bello(s)," = ",mostra(v));
    }
    /** 22/12/2026 o 2020-2021 non sono conti. */
    private static boolean data(String s){int n=0;for(int i=0;i<s.length();i++){char k=s.charAt(i);if(k=='/')n++;else if(k<'0'||k>'9')return false;}return n==2;}
    private static String bello(String s){s=cambia(s,"sqrt","√");return s.replace('*','×').replace('/','÷');}
    private static String conversione(String s){
        // «10 km in miglia», «miglia in 10 km», «10 km quante miglia sono»
        s=cambia(s," sono in "," in ");s=cambia(s," equivalgono a "," in ");s=cambia(s," a quanti "," in ");s=cambia(s," a quante "," in ");s=cambia(s," quanti "," in ");s=cambia(s," quante "," in ");if(s.endsWith(" sono"))s=s.substring(0,s.length()-5);
        int p=-1;String sep=" in ";p=s.indexOf(sep);if(p<0){sep=" a ";p=s.indexOf(sep);}if(p<0){sep=" sono ";p=s.indexOf(sep);}if(p<0)return null;
        String a=s.substring(0,p).trim(),b=s.substring(p+sep.length()).trim();boolean ca=ini(a),cb=ini(b);if(ca==cb)return null;if(cb){String t=a;a=b;b=t;}
        int i=0;if(a.charAt(0)=='-')i=1;while(i<a.length()&&"0123456789.,".indexOf(a.charAt(i))>=0)i++;
        double v=numero(a.substring(a.charAt(0)=='-'?1:0,i));if(a.charAt(0)=='-')v=-v;int[] x=unita(a.substring(i)),y=unita(b);
        if(x==null||y==null||x[0]!=y[0]||v!=v)return null;
        return T.u(T.u(mostra(v)," ",UN[x[0]][x[1]][0])," = ",T.u(mostra(converti(x[0],x[1],y[1],v))," ",UN[y[0]][y[1]][0]));
    }
    private static boolean ini(String s){return s.length()>0&&(s.charAt(0)>='0'&&s.charAt(0)<='9'||s.charAt(0)=='-'&&s.length()>1);}
}
