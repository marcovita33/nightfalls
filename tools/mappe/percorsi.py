"""Rete delle strade percorribili a piedi, per «Portami lì».  Uso: percorsi.py cartella-dati cartella-uscita [x_y ...]
Legge le parti preparate da «crea.py ... dividi». Un file NFM1 (vedi crea.py) per ogni riquadro z8: P_x_y.nfm, livello 3, 64x64 tessere z14.
Tessera: quanti tratti (varint); per ogni tratto: tipo u8 (17-27, come in crea.py), punti (varint), poi dx dy in varint zigzag.
Il primo punto di un tratto parte dall'ultimo del tratto prima. Un'unità è 1/4096 di tessera, circa 0,4 m.
Due tratti sono collegati se un loro estremo ha le stesse coordinate. Sul bordo i tratti sono tagliati: 4096 di qua è 0 di là."""
import sys,os,math,time,glob,pickle,numpy as np,shapely
from multiprocessing import Pool
sys.argv+=['','']
import crea
from crea import vi,zz,scrivi
N=1<<14;U=4096;TOL=8.0
def tagli(a,b):
    'Punti in cui il passo da a a b attraversa i bordi delle tessere.'
    t=[]
    for j in(0,1):
        p,q=a[j],b[j]
        if p==q:continue
        l,h=(p,q) if p<q else (q,p)
        for e in range(math.floor(l)+1,math.ceil(h)):t.append(((e-p)/(q-p),j,e))
    t.sort();o=[]
    for s,j,e in t:
        c=[a[0]+(b[0]-a[0])*s,a[1]+(b[1]-a[1])*s];c[j]=float(e);o.append(tuple(c))
    return o
def snellisci(p):
    'Douglas-Peucker su punti interi.'
    n=len(p)
    if n<3:return p
    tieni=[False]*n;tieni[0]=tieni[-1]=True;st=[(0,n-1)]
    while st:
        a,b=st.pop()
        if b-a<2:continue
        ax,ay=p[a];dx,dy=p[b][0]-ax,p[b][1]-ay;l=dx*dx+dy*dy;m=-1;k=0
        for i in range(a+1,b):
            x,y=p[i][0]-ax,p[i][1]-ay
            if l:
                s=max(0,min(1,(x*dx+y*dy)/l));x-=s*dx;y-=s*dy
            d=x*x+y*y
            if d>m:m=d;k=i
        if m>TOL*TOL:tieni[k]=True;st+=[(a,k),(k,b)]
    return [q for q,t in zip(p,tieni) if t]
def lungo(p):return sum(math.hypot(a[0]-b[0],a[1]-b[1]) for a,b in zip(p,p[1:]))
def bordo(p):return p[0] in(0,U) or p[1] in(0,U)
def tessera(L):
    'L: tratti (tipo, punti interi). Unisce i tratti in fila, toglie le isole minuscole e codifica.'
    gia=set();V=[]
    for k,p in L:
        q=[p[0]]
        for x in p[1:]:
            if x!=q[-1]:q.append(x)
        if len(q)<2:continue
        f=(k,tuple(q));r=(k,tuple(q[::-1]))
        if f in gia or r in gia:continue
        gia.add(f);V.append([k,q])
    nodo={}
    for i,(k,p) in enumerate(V):nodo.setdefault(p[0],[]).append(i);nodo.setdefault(p[-1],[]).append(i)
    for n,l in nodo.items():
        if len(l)!=2 or l[0]==l[1] or bordo(n):continue
        a,b=V[l[0]],V[l[1]]
        if a[0]!=b[0] or a[1] is None or b[1] is None:continue
        p,q=a[1],b[1]
        if p[0]==n:p=p[::-1]
        if q[-1]==n:q=q[::-1]
        if p[0]==q[-1]:continue # un anello resta in due pezzi
        i,j=l;a[1]=p+q[1:];b[1]=None;f=nodo[q[-1]];f[f.index(j)]=i
    V=[v for v in V if v[1]];capo={}
    def r(x):
        while capo.setdefault(x,x)!=x:capo[x]=capo[capo[x]];x=capo[x]
        return x
    for k,p in V:capo[r(p[0])]=r(p[-1])
    tot={};fuori=set()
    for k,p in V:
        c=r(p[0]);tot[c]=tot.get(c,0)+lungo(p)
        if bordo(p[0]) or bordo(p[-1]):fuori.add(c)
    V=[(k,snellisci(p)) for k,p in V if r(p[0]) in fuori or tot[r(p[0])]>1100]
    if not V:return b'',0
    V.sort(key=lambda v:(v[1][0][1]//512,v[1][0][0]));o=[vi(len(V))];x=y=0
    for k,p in V:
        o+=[bytes([k]),vi(len(p))]
        for a,b in p:o+=[zz(a-x),zz(b-y)];x,y=a,b
    return b''.join(o),len(V)
def strade(x,y):
    'Solo le strade, un file alla volta: una parte intera può occupare molti GB.'
    G,K=[],[]
    for f in sorted(glob.glob(f'{crea.D}/parti/{x}_{y}_*seg*.pkl')):
        a,b,_=pickle.load(open(f,'rb'));m=(b>=17)&(b<=27);G.append(shapely.from_wkb(np.asarray(a)[m]));K.append(b[m]);del a,b,_
    return (np.concatenate(G),np.concatenate(K)) if G else (np.array([]),np.array([]))
def riquadro(a):
    X,Y=a;g,k=strade(X,Y)
    if not len(g):return a,0,0
    g,ix=shapely.get_parts(g,return_index=True);k=k[ix].astype(np.uint8);c=shapely.get_coordinates(g);n=shapely.get_num_coordinates(g);b=shapely.bounds(g)*N;del g
    f=np.cumsum(n);s=f-n;q=np.rint(c*2.0**36).astype(np.uint64);h=q[:,0]*np.uint64(0x9E3779B97F4A7C15)+q[:,1]*np.uint64(0xC2B2AE3D27D4EB4F);del q
    _,inv,cnt=np.unique(h,return_inverse=True,return_counts=True);nodo=cnt[inv]>1;del h,_,inv,cnt
    c*=N;tot=nt=0
    # Un quarto alla volta, per non tenere in memoria tutti i punti come numeri di Python.
    for u in(0,1):
        for v in(0,1):
            x0,y0=X*128+u*64,Y*128+v*64;celle={}
            def chiudi(t,tipo,pz):
                if len(pz)<2:return
                x,y=t[0]-x0,t[1]-y0
                if 0<=x<64 and 0<=y<64:celle.setdefault((x,y),[]).append((tipo,[(round((a-t[0])*U),round((b-t[1])*U)) for a,b in pz]))
            for i in np.nonzero((b[:,0]<x0+64)&(b[:,2]>=x0)&(b[:,1]<y0+64)&(b[:,3]>=y0))[0]:
                z=int(k[i]);P=c[s[i]:f[i]];T=np.floor(P).astype(int).tolist();P=P.tolist();D=nodo[s[i]:f[i]].tolist();q=P[0];t=T[0];pz=[q]
                for j in range(1,len(P)):
                    p=P[j];w=T[j]
                    if w!=t:
                        L=tagli(q,p)
                        for m,e in enumerate(L):
                            pz.append(e);chiudi(t,z,pz);pz=[e];r=L[m+1] if m+1<len(L) else p;t=[math.floor((e[0]+r[0])/2),math.floor((e[1]+r[1])/2)]
                        t=w
                    pz.append(p);q=p
                    if D[j] and j<len(P)-1:chiudi(t,z,pz);pz=[p]
                chiudi(t,z,pz)
            t=[]
            for y in range(64):
                for x in range(64):d,e=tessera(celle.pop((x,y),[]));t.append(d);nt+=e
            tot+=scrivi(f'P_{X*2+u}_{Y*2+v}.nfm',3,x0,y0,64,64,t)
    return a,tot,nt
if __name__=='__main__':
    crea.D,crea.OUT=sys.argv[1:3];os.makedirs(crea.OUT,exist_ok=True);t=time.time();S=0
    Q=[tuple(map(int,a.split('_'))) for a in sys.argv[3:] if a] or [(x,y) for x in range(66,71) for y in range(44,51)]
    with Pool(3,maxtasksperchild=1) as p:
        for a,b,e in p.imap_unordered(riquadro,Q,chunksize=1):S+=b;print(a,b,e,'totale',S,round(time.time()-t),'s',flush=True)
