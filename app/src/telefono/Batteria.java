/** Carica della batteria, se il telefono la dice, e quanto dura al ritmo attuale. */
final class Batteria {
    private static long da,visto;private static int prima=-1,ora=-1;
    static int livello(){try{String s=System.getProperty("com.nokia.mid.batterylevel");if(s==null)return -1;int n=0,k=0;for(int i=0;i<s.length();i++){char c=s.charAt(i);if(c<'0'||c>'9')break;n=n*10+c-'0';k++;}return k==0||n>100?-1:n;}catch(Throwable e){return -1;}}
    static void controlla(){
        long t=System.currentTimeMillis();if(t-visto<30000&&t>=visto)return;boolean salto=t<visto||visto>0&&t-visto>600000;visto=t;int n=livello();
        if(n<0){ora=-1;return;}
        // Si riparte se la carica sale, se l'orologio salta o alla prima tacca, che puo' essere gia' mezza consumata.
        if(prima<0||n>ora||salto||n<ora&&prima==ora&&!certa){certa=prima>=0&&n<ora&&!salto;prima=n;da=t;}
        ora=n;
    }
    private static boolean certa;
    static int adesso(){if(ora<0&&visto==0)controlla();return ora;}
    /** Ore rimaste, oppure -1 se non ci sono ancora abbastanza dati. */
    static int ore(){return stima(prima,ora,System.currentTimeMillis()-da);}
    static int stima(int prima,int ora,long ms){if(prima<0||prima-ora<5||ms<600000)return -1;return (int)((double)ora/(prima-ora)*ms/3600000+.5);}
}
