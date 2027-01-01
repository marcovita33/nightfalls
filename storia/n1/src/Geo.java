import javax.microedition.location.*;

/** One requested, cost-free position. Never starts a background tracker. */
final class Geo {
    volatile boolean cancelled;
    volatile LocationProvider active;
    void stop(){
        cancelled=true;LocationProvider lp=active;
        if(lp!=null)try{lp.reset();}catch(Exception e){}
    }
    static String metres(float x){
        if(Float.isNaN(x)||x<0)return "ignota";
        if(x>2000)return ReaderUI.cat(Calc.fmt(((long)(x/10+.5))/100.0)," km");
        return ReaderUI.cat(Integer.toString((int)(x+.5))," m");
    }
    Reply go(Book b,String text)throws Exception{
        String verb=text.toLowerCase();boolean save=verb.startsWith("salva qui ");
        boolean dist=verb.startsWith("distanza da ");
        String name=dist?text.substring(12).trim():(save?text.substring(10).trim():"");
        if(name.length()>55)return new Reply("Nome troppo lungo","Usa al massimo 55 caratteri per un luogo.","Posizione");
        int idx=-1;Coordinates there=null;String ac="";
        if(dist){
            for(int i=b.docs.length-1;i>=0;i--){
                if(b.ids[i]==0 || !b.docs[i].toLowerCase().equals(ReaderUI.cat("luogo · ",name.toLowerCase())))continue;
                int t=b.first[i];String s=b.body[t];if(!s.startsWith("Lat ")||s.indexOf("\nLon ")<0)continue;
                try{
                    int j=s.indexOf('\n'),k=s.indexOf('\n',j+1);
                    double a=Double.parseDouble(s.substring(4,j)),c=Double.parseDouble(s.substring(j+5,k));
                    there=new Coordinates(a,c,Float.NaN);ac=s.substring(k+1);idx=t;break;
                }catch(Exception e){}
            }
            if(idx<0)return new Reply("Luogo assente","Salva prima una posizione. Ad esempio puoi scrivere «salva qui bici».","Posizione");
        }
        Criteria cr=new Criteria();cr.setCostAllowed(false);cr.setHorizontalAccuracy(100);
        LocationProvider loc=LocationProvider.getInstance(cr);
        if(loc==null){cr.setHorizontalAccuracy(0);loc=LocationProvider.getInstance(cr);}
        if(loc==null)return new Reply("GPS non disponibile","Controlla i metodi di ricerca della posizione in Symbian e attiva il GPS integrato.","Posizione");
        active=loc;
        if(cancelled)return null;
        Location point;
        try{point=loc.getLocation(120);}finally{active=null;}
        if(cancelled)return null;
        if(point==null||!point.isValid()||point.getQualifiedCoordinates()==null||
              Math.abs(System.currentTimeMillis()-point.getTimestamp())>180000)
            return new Reply("Posizione assente","Nessuna lettura recente. Riprova all’aperto con il cielo libero.","Posizione");
        QualifiedCoordinates qc=point.getQualifiedCoordinates();
        String accuracy=ReaderUI.cat("Precisione stimata ",metres(qc.getHorizontalAccuracy()));
        String values=new StringBuffer().append("Lat ").append(qc.getLatitude()).append("\nLon ").append(qc.getLongitude()).append('\n').append(accuracy).toString();
        String warn=Float.isNaN(qc.getHorizontalAccuracy())||qc.getHorizontalAccuracy()>50?"\n\nPosizione approssimativa.":"";
        if(dist){
            String msg=new StringBuffer().append(metres(qc.distance(there))).append(" in linea d’aria.\n\nOra\n").append(accuracy)
              .append("\n\nPunto salvato\n").append(ac).append("\n\nÈ solo una stima.").toString();
            Reply r=new Reply(name,msg,"Distanza");r.doc=idx;return r;
        }
        if(save&&!cancelled)Personal.add(b,ReaderUI.cat("Luogo · ",name),values,true);
        Reply r=new Reply(save?name:"Dove sono",ReaderUI.cat(values,warn),save?"Luogo salvato":"Posizione del Nokia");
        if(save)r.doc=b.n-1;
        return r;
    }
}
