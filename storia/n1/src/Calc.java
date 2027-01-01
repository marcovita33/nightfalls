final class Calc {
    String t;int k;
    static String fmt(double x){
        if(Double.isNaN(x)||Double.isInfinite(x))throw new ArithmeticException();
        if(x==0)return "0";
        if(Math.abs(x)<1000000000.0&&Math.abs(x)>1e-8){
            double v=x*100000000.0;
            x=((long)(v+(v>=0?0.5:-0.5)))/100000000.0;
        }
        if(Math.abs(x)<9.0e15&&x==(long)x)return Long.toString((long)x);
        String str=Double.toString(x);
        return str.replace('.',',');
    }
    boolean accept(char c){if(k<t.length()&&t.charAt(k)==c){k++;return true;}return false;}
    double expr(){
        double x=term();
        for(;;){if(accept('+'))x+=term();else if(accept('-'))x-=term();else return x;}
    }
    double term(){
        double x=factor();for(;;){if(accept('*'))x*=factor();
            else if(accept('/')){double v=factor();if(v==0)throw new ArithmeticException();x/=v;}
            else return x;}
    }
    double factor(){
        if(accept('-'))return -factor();
        if(accept('+'))return factor();
        double v;
        if(accept('(')){v=expr();if(!accept(')'))throw new IllegalArgumentException();}
        else if(t.startsWith("sqrt",k)){k+=4;v=Math.sqrt(factor());}
        else if(t.startsWith("pi",k)){k+=2;v=Math.PI;}
        else{
            int p=k;
            while(k<t.length()&&("0123456789.".indexOf(t.charAt(k))>=0))k++;
            if(k==p)throw new IllegalArgumentException();
            v=Double.parseDouble(t.substring(p,k));
        }
        if(accept('%'))v/=100;
        if(accept('^')){
            double d=factor();int n=(int)d;
            if(d!=n||n>40||n< -40)throw new IllegalArgumentException();
            double a=1;for(int z=0;z<Math.abs(n);z++)a*=v;
            v=n<0?1/a:a;
        }
        return v;
    }
    static String[] units={"mm millimetri millimetro","cm centimetri centimetro","m metri metro","km chilometri chilometro","mi miglia miglio","ft piedi piede","inches pollici pollice","yd iarde iarda","nmi",
      "mg milligrammo milligrammi","g gr grammi grammo","kg chili chilo chilogrammi chilogrammo","lb libbre libbra","t tonnellate tonnellata",
      "s sec secondi secondo","min minuti minuto","h ore ora","d giorni giorno","settimane settimana",
      "ml millilitri millilitro","cl centilitri centilitro","l litri litro","m3",
      "b byte bytes","kb kilobyte","mb megabyte","gb gigabyte","tb terabyte","kib","mib","gib",
      "c celsius centigradi","f fahrenheit","k kelvin","km/h kmh","m/s","mph"};
    static int[] cat={0,0,0,0,0,0,0,0,0,1,1,1,1,1,2,2,2,2,2,3,3,3,3,4,4,4,4,4,4,4,4,5,5,5,6,6,6};
    static double[] ratio={.001,.01,1,1000,1609.344,.3048,.0254,.9144,1852,.001,1,1000,453.59237,1e6,1,60,3600,86400,604800,.001,.01,1,1000,1,1000,1e6,1e9,1e12,1024,1048576,1073741824,1,1,1,1,3.6,1.609344};
    static int unit(String s){
        String x=ReaderUI.cat(ReaderUI.cat(" ",s)," ");
        for(int i=0;i<units.length;i++)if(ReaderUI.cat(ReaderUI.cat(" ",units[i])," ").indexOf(x)>=0)return i;
        return -1;
    }
    static String swap(String s,String a,String b){
        int i=s.indexOf(a);if(i<0)return s;
        return new StringBuffer().append(s.substring(0,i)).append(b).append(s.substring(i+a.length())).toString();
    }
    String answer(String raw){
        String s=raw.trim().toLowerCase().replace(',','.').replace('×','*').replace('÷','/').replace('?',' ').replace('°',' ').trim();
        String[] prefix={"quanto fa ","quanto vale ","calcola ","converti ","quanto e ","quanto è ","quanto sono ","il ","quanti ","quante "};
        for(int j=0;j<prefix.length;j++)if(s.startsWith(prefix[j]))s=s.substring(prefix[j].length()).trim();
        s=swap(s,"radice quadrata di ","sqrt ");s=swap(s,"radice di ","sqrt ");
        s=swap(s," per cento di ","%*");s=swap(s," per ","*");s=swap(s," diviso ","/");s=swap(s," meno ","-");s=swap(s," più ","+");
        s=swap(s," piu ","+");s=swap(s,"% di ","%*");s=swap(s,"% del ","%*");s=swap(s," alla ","^");
        int a=-1,b=-1;String value=null,source=null,dest=null;
        StringBuffer tmp=new StringBuffer();
        for(int i=0;i<=s.length();i++){
            char c=i<s.length()?s.charAt(i):' ';
            if(c!=' '){tmp.append(c);continue;}
            if(tmp.length()==0)continue;
            String z=tmp.toString();tmp.setLength(0);
            if(unit(z)!=-1){if(a==-1){a=unit(z);source=z;}else{b=unit(z);dest=z;}}
            else if(!z.equals("in")&&!z.equals("sono")&&!z.equals("a")&&!z.equals("gradi")&&!z.equals("=")){
                if(value!=null){value="";break;}value=z;
            }
        }
        if(a>=0&&b>=0&&value!=null&&value.length()>0&&cat[a]==cat[b]){
            if(s.startsWith(source)){int v=a;a=b;b=v;String c=source;source=dest;dest=c;}
            try{
                double x=Double.parseDouble(value),y=x*ratio[a]/ratio[b];
                if(cat[a]==5){
                    double c=a==32?(x-32)/1.8:(a==33?x-273.15:x);
                    y=b==32?c*1.8+32:(b==33?c+273.15:c);
                }
                return new StringBuffer().append(fmt(x)).append(' ').append(source).append(" = ").append(fmt(y)).append(' ').append(dest).toString();
            }catch(Exception e){return null;}
        }
        if(s.length()>90||s.length()==0)return null;
        tmp.setLength(0);
        for(int i=0;i<s.length();i++){
            char c=s.charAt(i);if(c==' '||c=='=')continue;if(c=='x'||c=='X')c='*';
            if("0123456789.-+*/^()%sqrtpi".indexOf(c)<0)return null;
            tmp.append(c);
        }
        t=tmp.toString();k=0;
        if(t.length()==0)return null;
        boolean calc=false;
        for(int i=0;i<t.length();i++)if("+-*/^%(".indexOf(t.charAt(i))>=0||t.startsWith("sqrt"))calc=true;
        if(!calc&&!t.equals("pi"))return null;
        try{
            double x=expr();if(k!=t.length())return null;
            return new StringBuffer().append(t).append(" = ").append(fmt(x)).toString();
        }catch(ArithmeticException e){return "Operazione non definita o fuori intervallo.";}
        catch(Exception e){return null;}
    }
}
