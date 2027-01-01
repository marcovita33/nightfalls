import java.util.*;

/** Il motore dei giochi, senza schermo: 30 passi al secondo, caselle di 36 punti. */
final class Mondo {
    static final int C=36,SX=1,DX=2,SU=4,GIU=8;
    static final int GIOCA=0,LIVELLO=1,PERSO=2,VINTO=3,PARLA=4;
    static final int PRESO=1,MALE=2,APERTO=3,COLPO=4,SPARO=5,SALTO=6,VITA=7,FATTO=8;
    private static final int LX=7,LW=22,LY=3,LH=33;
    final Gioco g;int liv,stato,vite,punti,presi,passi,manca,nemici,lampo,suono,w,h;String messaggio="";byte[] m;boolean uscita;
    // oggetti che si muovono
    int n;int[] x,y,tx,ty,k,dx,dy,ritardo;boolean[] vivo;
    // eroe
    int ex,ey,nx,ny,vy,px,py,gx=1,gy=0,inx,iny;boolean aterra;private int aria,sotto=-1,spinta,ricarica,resto;
    // colpi
    final int[] bx=new int[4],by=new int[4],bdx=new int[4],bdy=new int[4];final boolean[] bv=new boolean[4];
    final int[] chiavi;private final Random caso;private int contatto=-1,visto=-1;
    Mondo(Gioco a,int livello,long seme){g=a;caso=new Random(seme);chiavi=new int[a.cose.size()];vite=a.vite;apri(livello);}
    private Cosa cosa(int i){return g.cosa(i);}
    private int puntiPrima,vitePrima;
    /** Ricomincia il livello: punti e cuori presi in questo tentativo non restano. */
    void rifai(){punti=puntiPrima;vite=Math.min(vite,vitePrima);apri(liv);}
    void apri(int l){
        puntiPrima=punti;vitePrima=vite;liv=l;Livello q=g.livello(l);w=q.w;h=q.h;m=new byte[q.m.length];System.arraycopy(q.m,0,m,0,m.length);n=0;for(int i=0;i<m.length;i++)if(m[i]>1&&cosa(m[i]-1).mobile())n++;
        x=new int[n];y=new int[n];tx=new int[n];ty=new int[n];k=new int[n];dx=new int[n];dy=new int[n];ritardo=new int[n];vivo=new boolean[n];
        int j=0;manca=nemici=0;uscita=false;inx=0;iny=0;
        for(int i=0;i<m.length;i++){int v=m[i]-1;if(v<0)continue;int cx=i%w*C,cy=i/w*C;if(v==0){inx=cx;iny=cy;m[i]=0;continue;}
            Cosa c=cosa(v);if(c.tocco==Cosa.USCITA)uscita=true;if(c.muove!=Cosa.CADE){if(c.tocco==Cosa.PRENDI)manca++;if(c.colpibile)nemici++;}
            if(c.mobile()){m[i]=0;x[j]=tx[j]=cx;y[j]=ty[j]=cy;k[j]=v;dx[j]=c.muove==Cosa.LATI?1:0;dy[j]=c.muove==Cosa.SUGIU?1:0;vivo[j]=true;j++;}}
        for(int i=0;i<chiavi.length;i++)chiavi[i]=0;for(int i=0;i<bv.length;i++)bv[i]=false;passi=0;presi=0;stato=GIOCA;lampo=0;contatto=visto=-1;gx=1;gy=0;torna();
    }
    private void torna(){ex=nx=inx;ey=ny=iny;px=ex;py=ey;vy=0;resto=0;aterra=false;aria=0;sotto=-1;}
    int secondi(){return passi/30;}
    /** Secondi che restano, -1 se non c'e' un limite. */
    int restano(){return g.scopo==Gioco.RESISTI?Math.max(0,g.quanti-secondi()):g.tempo>0?Math.max(0,g.tempo-secondi()):-1;}
    // ---- caselle
    private boolean fermo(int cx,int cy){if(cx<0||cx>=w)return true;if(cy<0||cy>=h)return !g.lato;int v=m[cy*w+cx];return v>0&&cosa(v-1).blocca!=Cosa.LIBERO;}
    private int chi(int cx,int cy,int salvo){for(int i=0;i<n;i++)if(i!=salvo&&vivo[i]&&ritardo[i]==0&&cosa(k[i]).blocca!=Cosa.LIBERO&&(x[i]/C==cx&&y[i]/C==cy&&x[i]>=0&&y[i]>=0||tx[i]==cx*C&&ty[i]==cy*C))return i;return -1;}
    /** La casella e' libera per l'oggetto i? */
    private boolean libera(int cx,int cy,int i){
        if(cx<0||cy<0||cx>=w||cy>=h||fermo(cx,cy)||chi(cx,cy,i)>=0)return false;
        if(cosa(k[i]).blocca==Cosa.LIBERO)return true;return ex+LX+LW<=cx*C||ex+LX>=cx*C+C||ey+LY+LH<=cy*C||ey+LY>=cy*C+C;
    }
    // ---- un passo
    void passo(int dir,boolean fuoco){
        suono=0;if(stato!=GIOCA)return;passi++;if(lampo>0)lampo--;if(ricarica>0)ricarica--;
        for(int i=0;i<n;i++)if(vivo[i])muovi(i);
        px=ex;py=ey;if(g.lato)salta(dir);else cammina(dir);
        if(stato!=GIOCA)return;
        if((fuoco||g.spara==2)&&g.spara>0&&ricarica==0)spara();colpi();tocchi();if(stato!=GIOCA)return;
        if(g.scopo!=Gioco.RESISTI&&g.tempo>0&&passi>=g.tempo*30){passi=0;lampo=0;male();if(stato==GIOCA)parla("Tempo scaduto!");return;}
        if(!uscita&&g.scopo!=Gioco.ESCI&&fatto())fine();
    }
    boolean fatto(){int s=g.scopo;return s==Gioco.TUTTO?manca<=0:s==Gioco.COLPISCI?nemici<=0:s==Gioco.RESISTI?passi>=g.quanti*30:s==Gioco.CASSE?aPosto():s!=Gioco.PUNTI||presi>=g.quanti;}
    private boolean aPosto(){for(int i=0;i<m.length;i++)if(m[i]>0&&cosa(m[i]-1).tocco==Cosa.POSTO){boolean si=false;for(int j=0;j<n&&!si;j++)si=vivo[j]&&cosa(k[j]).blocca==Cosa.SPINGI&&x[j]==i%w*C&&y[j]==i/w*C;if(!si)return false;}return true;}
    private void fine(){suono=FATTO;stato=liv+1<g.livelli.size()?LIVELLO:VINTO;}
    private void parla(String s){messaggio=s;stato=PARLA;}
    void continua(){if(stato==PARLA)stato=GIOCA;}
    private void punti(int p){punti+=p;presi+=p;}
    // ---- oggetti
    private static final int[] PASSO={2,3,6};
    private void muovi(int i){
        Cosa c=cosa(k[i]);
        if(c.muove==Cosa.CADE){
            if(ritardo[i]>0){if(--ritardo[i]==0){int cx=0;for(int t=0;t<8;t++){cx=caso(w);if(!fermo(cx,0))break;}x[i]=tx[i]=cx*C;y[i]=ty[i]=-C;}return;}
            y[i]+=PASSO[c.veloce];ty[i]=y[i];int cy=(y[i]+C-1)/C;if(y[i]>0&&(cy>=h||fermo(x[i]/C,cy)))rinasce(i);return;
        }
        if(x[i]==tx[i]&&y[i]==ty[i]){
            int cx=x[i]/C,cy=y[i]/C;
            if(c.blocca==Cosa.SPINGI&&g.lato&&cy+1<h&&libera(cx,cy+1,i))ty[i]+=C;
            else if(c.muove!=Cosa.FERMO){
                if(c.muove==Cosa.LATI){if(!lato(i,cx,cy)){dx[i]=-dx[i];if(!lato(i,cx,cy))return;}tx[i]+=dx[i]*C;}
                else if(c.muove==Cosa.SUGIU){if(!libera(cx,cy+dy[i],i)){dy[i]=-dy[i];if(!libera(cx,cy+dy[i],i))return;}ty[i]+=dy[i]*C;}
                else if(c.muove==Cosa.CASO){if(dx[i]==0&&dy[i]==0||caso(4)==0||!libera(cx+dx[i],cy+dy[i],i)){int r=caso(4);dx[i]=r==0?1:r==1?-1:0;dy[i]=r==2?1:r==3?-1:0;}if(!libera(cx+dx[i],cy+dy[i],i))return;tx[i]+=dx[i]*C;ty[i]+=dy[i]*C;}
                else{int a=(ex+C/2)/C-cx,b=(ey+C/2)/C-cy;boolean o=Math.abs(a)>=Math.abs(b);if(!verso(i,cx,cy,a,b,o))verso(i,cx,cy,a,b,!o);}
            }
        }
        int v=c.muove==Cosa.FERMO?6:PASSO[c.veloce],ax=x[i],ay=y[i];x[i]=avanza(x[i],tx[i],v);y[i]=avanza(y[i],ty[i],v);
        if(g.lato&&sotto==i&&c.blocca!=Cosa.LIBERO){int a=x[i]-ax,b=y[i]-ay;if(a!=0&&!pieno(ex+a,ey,i))ex+=a;if(b!=0&&!pieno(ex,ey+b,i))ey+=b;}
    }
    private static int avanza(int a,int b,int v){return a<b?Math.min(b,a+v):Math.max(b,a-v);}
    /** Di lato i nemici non cadono dai bordi, se camminano su qualcosa. */
    private boolean lato(int i,int cx,int cy){if(!libera(cx+dx[i],cy,i))return false;return !g.lato||!regge(cx,cy+1)||regge(cx+dx[i],cy+1);}
    private boolean regge(int cx,int cy){return cy<h&&fermo(cx,cy);}
    private boolean verso(int i,int cx,int cy,int a,int b,boolean o){int p=o?a>0?1:a<0?-1:0:0,q=o?0:b>0?1:b<0?-1:0;if(p==0&&q==0||!libera(cx+p,cy+q,i))return false;tx[i]+=p*C;ty[i]+=q*C;if(p!=0)dx[i]=p;return true;}
    private void rinasce(int i){ritardo[i]=1+caso(45);x[i]=tx[i]=0;y[i]=ty[i]=-C*3;}
    private int caso(int q){return (caso.nextInt()&0x7FFFFFFF)%q;}
    // ---- eroe visto dall'alto: una casella alla volta
    private static final int[] EROE={3,4,6};
    private void cammina(int dir){
        if(ex==nx&&ey==ny){
            int a=(dir&SX)!=0?-1:(dir&DX)!=0?1:0,b=a!=0?0:(dir&SU)!=0?-1:(dir&GIU)!=0?1:0;if(a==0&&b==0){contatto=-1;return;}
            gx=a;gy=b;int cx=ex/C+a,cy=ey/C+b;if(!entra(cx,cy,a,b))return;nx=cx*C;ny=cy*C;
        }
        int v=EROE[cosa(0).veloce];ex=avanza(ex,nx,v);ey=avanza(ey,ny,v);
    }
    /** Prova a entrare in una casella: apre porte, spinge casse, tocca muri. */
    private boolean entra(int cx,int cy,int a,int b){
        if(cx<0||cy<0||cx>=w||cy>=h)return false;int i=cy*w+cx,v=m[i]-1;
        if(v>=0&&cosa(v).blocca!=Cosa.LIBERO){urta(v,i,-1);return m[i]==0;}
        int e=chi(cx,cy,-1);if(e<0)return true;
        if(cosa(k[e]).blocca==Cosa.SPINGI){if(x[e]==tx[e]&&y[e]==ty[e]&&x[e]==cx*C&&y[e]==cy*C&&libera(cx+a,cy+b,e)){tx[e]+=a*C;ty[e]+=b*C;suono=APERTO;urta(k[e],-1,e);return true;}}
        urta(k[e],-1,e);return !vivo[e];
    }
    /** L'eroe ha sbattuto contro qualcosa che blocca. Conta una volta finche' non si stacca. */
    private void urta(int v,int cella,int e){
        int id=e>=0?100000+e:cella;if(contatto==id)return;contatto=id;Cosa c=cosa(v);
        if(c.blocca==Cosa.PORTA){
            int s=g.indice(c.serve);if(s<0||chiavi[s]>0){if(s>=0)chiavi[s]--;suono=APERTO;punti(c.punti);if(e>=0)vivo[e]=false;else m[cella]=0;}else parla(c.dice.length()>0?c.dice:T.u("Ti serve: ",c.serve));return;
        }
        effetto(c,v,cella,e);
    }
    // ---- eroe visto di lato: gravita' e salti
    private static final int[] FORZA={148,194,232};
    private boolean pieno(int a,int b,int salvo){
        int x0=a+LX,x1=x0+LW-1,y0=b+LY,y1=y0+LH-1;if(x0<0||x1>=w*C)return true;
        for(int cy=y0<0?-1:y0/C;cy<=(y1<0?-1:y1/C);cy++)for(int cx=x0/C;cx<=x1/C;cx++)if(cy>=0&&cy<h&&fermo(cx,cy)){urto=cy*w+cx;urtoE=-1;return true;}
        for(int i=0;i<n;i++){if(i==salvo||!vivo[i]||ritardo[i]>0||cosa(k[i]).blocca==Cosa.LIBERO)continue;if(x1<x[i]||x0>=x[i]+C||y1<y[i]||y0>=y[i]+C)continue;
            // Se e' gia' dentro (una piattaforma lo ha raggiunto) lo si lascia uscire.
            if(ex+LX+LW-1>=x[i]&&ex+LX<x[i]+C&&ey+LY+LH-1>=y[i]&&ey+LY<y[i]+C)continue;urtoE=i;urto=-1;return true;}
        urto=urtoE=-1;return false;
    }
    private int urto=-1,urtoE=-1;
    private void sbatti(int a){
        if(urto>=0){int v=m[urto]-1;if(v>=0)urta(v,urto,-1);}
        else if(urtoE>=0){int e=urtoE;if(a!=0&&cosa(k[e]).blocca==Cosa.SPINGI&&aterra&&x[e]==tx[e]&&y[e]==ty[e]){if(++spinta>5&&libera(x[e]/C+a,y[e]/C,e)){tx[e]+=a*C;spinta=0;suono=APERTO;}}urta(k[e],-1,e);}
    }
    private void salta(int dir){
        int a=(dir&SX)!=0?-1:(dir&DX)!=0?1:0;if(aterra)aria=a;else if(a!=0)aria=a;else a=aria;if(a!=0){gx=a;gy=0;}
        boolean tocca=false;for(int i=EROE[cosa(0).veloce];i>0&&a!=0;i--){if(pieno(ex+a,ey,-1)){tocca=true;sbatti(a);break;}ex+=a;}if(stato!=GIOCA)return;
        if(!tocca)spinta=0;
        if((dir&SU)!=0&&aterra){vy=-FORZA[g.salto];aria=a;suono=SALTO;}
        vy=Math.min(224,vy+14);resto+=vy;int p=resto/16;resto-=p*16;aterra=false;sotto=-1;boolean giu=false;
        for(int s=p<0?-1:1;p!=0;p-=s){if(pieno(ex,ey+s,-1)){if(s>0){aterra=true;sotto=urtoE;giu=true;}int v=vy;vy=0;resto=0;if(v<0||urto>=0&&m[urto]>0&&cosa(m[urto]-1).tocco!=Cosa.NIENTE||urtoE>=0)sbatti(0);break;}ey+=s;}
        if(!giu&&vy>=0&&pieno(ex,ey+1,-1)){aterra=true;sotto=urtoE;}
        if(!tocca&&!giu&&contatto!=-1&&!vicino())contatto=-1;
        if(stato==GIOCA&&ey>h*C+C){lampo=0;male();}
    }
    private boolean vicino(){return pieno(ex+1,ey,-1)||pieno(ex-1,ey,-1)||pieno(ex,ey-1,-1);}
    // ---- effetti
    private void effetto(Cosa c,int v,int cella,int e){
        if(c.tocco==Cosa.PRENDI||c.tocco==Cosa.VITA){
            if(c.tocco==Cosa.VITA){vite=Math.min(99,vite+1);suono=VITA;}else{chiavi[v]++;suono=PRESO;if(c.muove!=Cosa.CADE)manca--;}punti(c.punti);
            if(c.colpibile&&c.muove!=Cosa.CADE)nemici--;if(e>=0){if(c.muove==Cosa.CADE)rinasce(e);else vivo[e]=false;}else m[cella]=0;
        }else if(c.tocco==Cosa.MALE){if(lampo>0)return;male();}
        else if(c.tocco==Cosa.USCITA){if(fatto()){punti(c.punti);fine();return;}parla(g.scopo==Gioco.TUTTO?T.u(manca==1?"Manca ancora ":"Mancano ancora ",T.n(manca),manca==1?" cosa da prendere.":" cose da prendere."):g.scopo==Gioco.COLPISCI?"Prima elimina tutti i nemici.":g.scopo==Gioco.PUNTI?T.u("Servono ",T.n(g.quanti)," punti."):"Non è ancora il momento.");return;}
        else if(c.tocco==Cosa.MOLLA&&g.lato){vy=-FORZA[g.salto]*3/2;aterra=false;suono=SALTO;}
        if(c.dice.length()>0&&stato==GIOCA)parla(c.dice);
    }
    private void male(){if(lampo>0)return;vite--;suono=MALE;lampo=45;if(vite<=0){vite=0;stato=PERSO;return;}torna();contatto=visto=-1;}
    /** Quello su cui l'eroe passa sopra. */
    private void tocchi(){
        int x0=ex+11,x1=ex+C-12,y0=ey+11,y1=ey+C-6;boolean ancora=false;
        for(int cy=y0<0?0:y0/C;cy<=y1/C&&cy<h&&y1>=0;cy++)for(int cx=x0/C;cx<=x1/C;cx++){if(cx<0||cx>=w)continue;int i=cy*w+cx,v=m[i]-1;if(v<0||cosa(v).blocca!=Cosa.LIBERO)continue;Cosa c=cosa(v);if(visto==i){ancora=true;if(c.tocco!=Cosa.MALE)continue;}else if(c.tocco!=Cosa.NIENTE&&c.tocco!=Cosa.POSTO||c.dice.length()>0){visto=i;ancora=true;}effetto(c,v,i,-1);if(stato!=GIOCA)return;if(lampo==45)return;}
        for(int i=0;i<n;i++){
            if(!vivo[i]||ritardo[i]>0)continue;Cosa c=cosa(k[i]);boolean duro=c.blocca!=Cosa.LIBERO;int b=duro?2:0;
            if(x1+b<x[i]+7-b||x0-b>x[i]+28+b||y1+b<y[i]+7-b||y0-b>y[i]+28+b)continue;
            if(!duro&&g.lato&&c.colpibile&&vy>0&&py+C<=y[i]+18){suono=COLPO;colpisci(i);vy=-FORZA[0];continue;}
            if(visto==100000+i){ancora=true;if(c.tocco!=Cosa.MALE)continue;}else if(c.tocco!=Cosa.NIENTE&&c.tocco!=Cosa.POSTO||c.dice.length()>0){visto=100000+i;ancora=true;}
            if(duro&&c.tocco!=Cosa.MALE)continue;effetto(c,k[i],-1,i);if(stato!=GIOCA||lampo==45)return;
        }
        if(!ancora)visto=-1;
    }
    private void colpisci(int i){Cosa c=cosa(k[i]);punti(c.punti);if(c.muove==Cosa.CADE)rinasce(i);else{vivo[i]=false;nemici--;if(c.tocco==Cosa.PRENDI)manca--;}}
    private void spara(){for(int i=0;i<bv.length;i++)if(!bv[i]){bv[i]=true;bx[i]=ex+C/2;by[i]=ey+C/2;boolean su=g.spara==2;bdx[i]=su?0:gx*12;bdy[i]=su?-12:gy*12;ricarica=g.spara==2?15:9;suono=SPARO;return;}}
    private void colpi(){
        for(int j=0;j<bv.length;j++){if(!bv[j])continue;bx[j]+=bdx[j];by[j]+=bdy[j];int cx=bx[j]/C,cy=by[j]/C;if(bx[j]<0||by[j]<0||cx>=w||cy>=h){bv[j]=false;continue;}
            int v=m[cy*w+cx]-1;if(v>=0){Cosa c=cosa(v);if(c.colpibile){m[cy*w+cx]=0;nemici--;if(c.tocco==Cosa.PRENDI)manca--;punti(c.punti);suono=COLPO;bv[j]=false;continue;}if(c.blocca!=Cosa.LIBERO){bv[j]=false;continue;}}
            for(int i=0;i<n;i++){if(!vivo[i]||ritardo[i]>0||bx[j]<x[i]||bx[j]>=x[i]+C||by[j]<y[i]||by[j]>=y[i]+C)continue;Cosa c=cosa(k[i]);if(c.colpibile){colpisci(i);suono=COLPO;bv[j]=false;break;}if(c.blocca!=Cosa.LIBERO){bv[j]=false;break;}}}
    }
}
