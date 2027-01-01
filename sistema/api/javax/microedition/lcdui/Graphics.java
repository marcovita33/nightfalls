package javax.microedition.lcdui;
/** Disegno in memoria, un intero per punto. Solo quello che Nightfalls usa. */
public class Graphics {
    public static final int HCENTER=1,VCENTER=2,LEFT=4,RIGHT=8,TOP=16,BOTTOM=32,BASELINE=64,SOLID=0,DOTTED=1;
    /** Chi scrive i messaggi d'errore: qui non c'e' un carattere di sistema. */
    public interface Penna{void scrivi(Graphics g,String s,int x,int y);} public static Penna penna;
    private final int[] p;private final int W,H;private int cx,cy,cw,ch,tx,ty,col=0xff000000;private boolean punti;
    Graphics(Image i){p=i.p;W=i.w;H=i.h;daCapo();}
    void daCapo(){tx=ty=0;cx=cy=0;cw=W;ch=H;col=0xff000000;punti=false;}
    public void setColor(int c){col=c|0xff000000;} public void setColor(int r,int g,int b){col=0xff000000|r<<16|g<<8|b;} public int getColor(){return col&0xffffff;}
    public void setStrokeStyle(int s){punti=s==DOTTED;} public int getStrokeStyle(){return punti?DOTTED:SOLID;}
    public void translate(int x,int y){tx+=x;ty+=y;} public int getTranslateX(){return tx;} public int getTranslateY(){return ty;}
    public void setClip(int x,int y,int w,int h){x+=tx;y+=ty;int a=Math.max(0,x),b=Math.max(0,y);cw=Math.max(0,Math.min(W,x+w)-a);ch=Math.max(0,Math.min(H,y+h)-b);cx=a;cy=b;}
    public void clipRect(int x,int y,int w,int h){x+=tx;y+=ty;int a=Math.max(cx,x),b=Math.max(cy,y);cw=Math.max(0,Math.min(cx+cw,x+w)-a);ch=Math.max(0,Math.min(cy+ch,y+h)-b);cx=a;cy=b;}
    public int getClipX(){return cx-tx;} public int getClipY(){return cy-ty;} public int getClipWidth(){return cw;} public int getClipHeight(){return ch;}
    /** Tratto orizzontale gia' spostato, estremi compresi. */
    private void riga(int a,int b,int y){if(y<cy||y>=cy+ch)return;if(a<cx)a=cx;if(b>=cx+cw)b=cx+cw-1;final int c=col;final int[] q=p;for(int i=y*W+a,f=y*W+b;i<=f;i++)q[i]=c;}
    private void punto(int x,int y){if(x>=cx&&y>=cy&&x<cx+cw&&y<cy+ch)p[y*W+x]=col;}
    public void fillRect(int x,int y,int w,int h){if(w<=0||h<=0)return;x+=tx;y+=ty;int a=Math.max(y,cy),b=Math.min(y+h,cy+ch);for(;a<b;a++)riga(x,x+w-1,a);}
    public void drawRect(int x,int y,int w,int h){if(w<0||h<0)return;drawLine(x,y,x+w,y);drawLine(x,y+h,x+w,y+h);drawLine(x,y,x,y+h);drawLine(x+w,y,x+w,y+h);}
    public void drawLine(int x0,int y0,int x1,int y1){
        x0+=tx;x1+=tx;y0+=ty;y1+=ty;
        if(Math.max(x0,x1)<cx||Math.min(x0,x1)>=cx+cw||Math.max(y0,y1)<cy||Math.min(y0,y1)>=cy+ch)return;
        if(y0==y1&&!punti){riga(Math.min(x0,x1),Math.max(x0,x1),y0);return;}
        long dx=Math.abs((long)x1-x0),dy=Math.abs((long)y1-y0);int n=(int)Math.min(Integer.MAX_VALUE,Math.max(dx,dy));if(n==0){punto(x0,y0);return;}
        // Si percorre solo la parte che puo' cadere nel riquadro: sulla mappa le linee arrivano molto lontano.
        double sx=((double)x1-x0)/n,sy=((double)y1-y0)/n,a=0,b=n;
        if(sx!=0){double u=(cx-1-x0)/sx,v=(cx+cw-x0)/sx;a=Math.max(a,Math.min(u,v));b=Math.min(b,Math.max(u,v));}
        if(sy!=0){double u=(cy-1-y0)/sy,v=(cy+ch-y0)/sy;a=Math.max(a,Math.min(u,v));b=Math.min(b,Math.max(u,v));}
        if(a>b)return;int i=(int)a,f=(int)Math.min(n,Math.ceil(b));long fx=(long)((x0+.5+sx*i)*65536),fy=(long)((y0+.5+sy*i)*65536),px=Math.round(sx*65536),py=Math.round(sy*65536);
        for(;i<=f;i++){if(!punti||(i&7)<4)punto((int)(fx>>16),(int)(fy>>16));fx+=px;fy+=py;}
    }
    public void fillTriangle(int x0,int y0,int x1,int y1,int x2,int y2){
        int t;if(y0>y1){t=y0;y0=y1;y1=t;t=x0;x0=x1;x1=t;}if(y1>y2){t=y1;y1=y2;y2=t;t=x1;x1=x2;x2=t;}if(y0>y1){t=y0;y0=y1;y1=t;t=x0;x0=x1;x1=t;}
        x0+=tx;x1+=tx;x2+=tx;y0+=ty;y1+=ty;y2+=ty;
        if(y0==y2){riga(Math.min(x0,Math.min(x1,x2)),Math.max(x0,Math.max(x1,x2)),y0);return;}
        for(int y=Math.max(y0,cy),f=Math.min(y2,cy+ch-1);y<=f;y++){
            int a=x0+(int)((long)(x2-x0)*(y-y0)/(y2-y0)),b=y<y1||y1==y2?y1==y0?x1:x0+(int)((long)(x1-x0)*(y-y0)/(y1-y0)):x1+(int)((long)(x2-x1)*(y-y1)/(y2-y1));
            if(y==y1){riga(Math.min(a,x1),Math.max(a,x1),y);continue;}riga(Math.min(a,b),Math.max(a,b),y);
        }
    }
    private static boolean dentro(double dx,double dy,int da,int per){if(per>=360||per<=-360)return true;double g=Math.toDegrees(Math.atan2(-dy,dx))-da;if(per<0){g+=-per;per=-per;}g%=360;if(g<0)g+=360;return g<=per;}
    public void fillArc(int x,int y,int w,int h,int da,int per){
        if(w<=0||h<=0||per==0)return;x+=tx;y+=ty;double rx=w/2.0,ry=h/2.0;boolean tutto=per>=360||per<=-360;
        for(int j=Math.max(0,cy-y),f=Math.min(h,cy+ch-y);j<f;j++){
            double v=(j+.5-ry)/ry,l=rx*Math.sqrt(Math.max(0,1-v*v));int a=(int)Math.ceil(rx-l-.5),b=(int)Math.floor(rx+l-.5);
            if(tutto)riga(x+a,x+b,y+j);else for(int i=a;i<=b;i++)if(dentro((i+.5-rx)/rx,v,da,per))punto(x+i,y+j);
        }
    }
    public void drawArc(int x,int y,int w,int h,int da,int per){
        if(w<0||h<0||per==0)return;x+=tx;y+=ty;double rx=w/2.0,ry=h/2.0;int n=Math.max(8,(int)(Math.PI*2*Math.max(rx,ry)*Math.min(1,Math.abs(per)/360.0)*1.2));if(per>360)per=360;if(per<-360)per=-360;
        for(int i=0;i<=n;i++){double a=Math.toRadians(da+(double)per*i/n);punto((int)Math.floor(x+rx+Math.cos(a)*rx+.5),(int)Math.floor(y+ry-Math.sin(a)*ry+.5));}
    }
    public void drawImage(Image i,int x,int y,int a){drawRegion(i,0,0,i.w,i.h,0,x,y,a);}
    public void drawRegion(Image m,int sx,int sy,int w,int h,int giro,int x,int y,int a){
        if(sx<0||sy<0||sx+w>m.w||sy+h>m.h)throw new IllegalArgumentException();if(giro!=0)throw new IllegalArgumentException("giro");
        x+=tx;y+=ty;if((a&HCENTER)!=0)x-=w/2;else if((a&RIGHT)!=0)x-=w;if((a&VCENTER)!=0)y-=h/2;else if((a&BOTTOM)!=0)y-=h;
        if(x<cx){sx+=cx-x;w-=cx-x;x=cx;}if(y<cy){sy+=cy-y;h-=cy-y;y=cy;}w=Math.min(w,cx+cw-x);h=Math.min(h,cy+ch-y);if(w<=0)return;
        final int[] s=m.p,d=p;
        for(int j=0;j<h;j++){
            int q=(sy+j)*m.w+sx,r=(y+j)*W+x;if(m.alfa==0){System.arraycopy(s,q,d,r,w);continue;}
            for(int f=q+w;q<f;q++,r++){int c=s[q],t=c>>>24;if(t==255)d[r]=c;else if(t!=0){t+=t>>7;int o=d[r],k=256-t;d[r]=0xff000000|((c&0xff00ff)*t+(o&0xff00ff)*k>>>8)&0xff00ff|((c>>>8&0xff)*t+(o>>>8&0xff)*k)&0xff00;}}
        }
    }
    public void drawString(String s,int x,int y,int a){javax.microedition.sistema.Nativo.registra(s);if(penna!=null)penna.scrivi(this,s,x,y);}
}
