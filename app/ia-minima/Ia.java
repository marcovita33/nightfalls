import java.util.*;
/** Ricerca per parole nei manuali. Serve a provare l'app quando manca ia/src. */
final class Ia {
    static String cartella;static Manuali manuali;volatile boolean stop;volatile String parziale="";private Manuali m;
    private Vector trova(String q)throws java.io.IOException{
        if(m==null)m=manuali!=null?manuali:new Manuali();String[] p=T.dividi(T.piega(q).replace('?',' '),' ');Vector r=new Vector();
        for(int i=0;i<m.categorie.length;i++)for(int j=0;j<m.categorie[i].schede.length;j++){
            Scheda s=m.categorie[i].schede[j];String t=T.piega(T.u(s.titolo," ",s.parole));int base=0;for(int k=0;k<p.length;k++)if(p[k].length()>2&&t.indexOf(p[k].length()>5?p[k].substring(0,p[k].length()-1):p[k])>=0)base+=4;
            int mig=-1,dove=0;for(int z=0;z<s.nomi.length;z++){String x=T.piega(T.u(s.nomi[z]," ",s.testi[z]));int n=0;for(int k=0;k<p.length;k++)if(p[k].length()>3&&x.indexOf(p[k])>=0)n++;if(n>mig){mig=n;dove=z;}}
            if(base+mig>2){Risposta a=new Risposta();a.titolo=s.titolo;a.testo=s.testi[dove];a.fonte=s.fonte;a.scheda=s.id;a.sezione=dove;r.addElement(new Object[]{new Integer(base+mig),a});}
        }
        T.ordina(r,new Confronto(){public boolean prima(Object a,Object b){return ((Integer)((Object[])a)[0]).intValue()>((Integer)((Object[])b)[0]).intValue();}});return r;
    }
    Risposta chiedi(String d,Risposta prima,String[] note)throws java.io.IOException{
        Vector v=trova(d);if(v.size()>0){Risposta r=(Risposta)((Object[])v.elementAt(0))[1];r.domanda=d;return r;}
        Risposta r=new Risposta();r.testo="Non ho trovato una risposta. Prova con altre parole.";return r;
    }
    Risposta[] cerca(String t)throws java.io.IOException{Vector v=trova(t);Risposta[] r=new Risposta[Math.min(20,v.size())];for(int i=0;i<r.length;i++)r[i]=(Risposta)((Object[])v.elementAt(i))[1];return r;}
    Risposta apri(String id){return null;}
}
