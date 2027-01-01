import javax.microedition.lcdui.Canvas;
import javax.microedition.media.*;
import javax.microedition.media.control.VideoControl;

/** Separata, come LuciNokia: se il telefono non offre il video a Java, solo questa classe non si carica. */
public final class Fotocamera implements Camera {
    private Player p;private VideoControl v;
    public void apri(Canvas c,int x,int y,int w,int h)throws Exception{
        // Il nome della fotocamera cambia da un modello all'altro: si provano tutti.
        String[] n={"capture://video","capture://image","capture://devcam0"};Exception guasto=null;
        for(int i=0;i<n.length;i++){
            try{
                p=Manager.createPlayer(n[i]);p.realize();v=(VideoControl)p.getControl("VideoControl");if(v==null)throw new MediaException("manca l'anteprima");
                v.initDisplayMode(VideoControl.USE_DIRECT_VIDEO,c);
                int a=v.getSourceWidth(),b=v.getSourceHeight();if(a<=0||b<=0){a=4;b=3;}int q=w,r=w*b/a;if(r>h){r=h;q=h*a/b;}
                try{v.setDisplayLocation(x+(w-q)/2,y+(h-r)/2);v.setDisplaySize(q,r);}catch(MediaException e){}
                v.setVisible(true);p.start();return;
            }catch(SecurityException e){chiudi();throw e;}catch(Exception e){guasto=e;chiudi();}
        }
        throw guasto;
    }
    public byte[] scatta()throws Exception{
        String[] n={"encoding=jpeg&width=1280&height=960","encoding=jpeg&width=640&height=480","encoding=jpeg",null};Exception guasto=null;
        for(int i=0;i<n.length;i++){
            try{byte[] b=v.getSnapshot(n[i]);if(b!=null&&b.length>0)return b;}catch(SecurityException e){throw e;}catch(Exception e){guasto=e;}catch(OutOfMemoryError e){guasto=new MediaException("memoria insufficiente");}
        }
        throw guasto==null?new MediaException("foto vuota"):guasto;
    }
    public void chiudi(){
        try{if(v!=null)v.setVisible(false);}catch(Exception e){}v=null;
        try{if(p!=null)p.close();}catch(Exception e){}p=null;
    }
}
