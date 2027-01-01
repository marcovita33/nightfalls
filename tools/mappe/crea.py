"""Crea le mappe per il Nokia dai file di scarica.py.  Uso: crea.py cartella-dati cartella-uscita dividi|livelli|dettaglio

Formato NFM1, numeri big endian:
  'NFM1', livello u8, x0 u16, y0 u16, colonne u16, righe u16, poi colonne*righe+1 posizioni u32, poi le tessere.
  Tessera: quanti nomi (varint), nomi (varint lunghezza + UTF-8), quanti elementi (varint), elementi.
  Elemento: tipo u8, nome (varint, 0 = nessuno), punti (varint), poi dx dy in varint zigzag.
  Il primo punto parte da 0,0. Una tessera misura 4096 unità. I poligoni con buchi sono anelli uniti da un ponte.
Livelli: 0 = tessere z7, 1 = z10, 2 = z13 (un file per ogni riquadro z7)."""
import sys,os,unicodedata,struct,math,time,glob,numpy as np,shapely,pyarrow.parquet as pq,pickle
from multiprocessing import Pool
D,OUT=(sys.argv+["",""])[1:3];Z=(7,10,13)
# tipi: 1-9 aree, 10-29 linee, 30+ punti. L'ordine nel file è l'ordine di disegno.
STR={'motorway':28,'trunk':27,'primary':26,'secondary':25,'tertiary':24,'unclassified':23,'residential':23,'living_street':23,'pedestrian':22,'service':21,'unknown':21,'track':20,'cycleway':19,'footway':18,'path':18,'steps':17,'bridleway':18,'standard_gauge':16,'narrow_gauge':16}
MINIMO={28:0,27:0,26:0,25:1,24:1}
ACQ_L={'river':12,'canal':11,'stream':10,'ditch':0,'drain':0}
def acq_area(s,c):return 1 if s=='ocean' or c=='ocean' else 4
VERDE={'forest','wood'};PARCO={'park','garden','grass','cemetery','recreation_ground'}
def merc(g):
    def f(a):
        y=np.radians(np.clip(a[:,1],-85,85));return np.column_stack([(a[:,0]+180)/360,(1-np.log(np.tan(y)+1/np.cos(y))/math.pi)/2])
    return shapely.transform(g,f)
def italia():
    p=D+'/italia.pkl'
    if os.path.exists(p):return pickle.load(open(p,'rb'))
    t=pq.read_table(D+'/it_area.pq',columns=['geometry','subtype','country'],filters=[('subtype','=','country'),('country','in',['IT','SM','VA'])])
    g=shapely.union_all([shapely.simplify(x,.003).buffer(.03) for x in shapely.from_wkb(t['geometry'].to_numpy())]);g=merc(np.array([shapely.simplify(g,.005)]))[0];pickle.dump(g,open(p,'wb'));return g
IT=None
def ini():
    global IT;IT=italia();shapely.prepare(IT)
def vi(n):
    b=bytearray()
    while n>127:b.append(n&127|128);n>>=7
    b.append(n);return bytes(b)
def zz(n):return vi(n*2 if n>=0 else -n*2-1)
# ---- 1. divide tutto per riquadro z7, con il tipo gia' deciso
def classe(f,r):
    n=os.path.basename(f);c=r['class'].to_pylist();s=r['subtype'].to_pylist() if 'subtype' in r.schema.names else [None]*len(c)
    if 'seg' in n:return [STR.get(x,0) if q!='water' else 0 for x,q in zip(c,s)]
    if 'water' in n:return [(-ACQ_L[x]) if x in ACQ_L else (0 if q=='physical' or x in('swimming_pool','wastewater','bay','cape','spring') else acq_area(q,x)) for x,q in zip(c,s)]
    if 'land' in n:return [2 if x in VERDE else 0 for x in c]
    return [3 if x in PARCO else (5 if x in('residential','industrial','commercial','retail') else 0) for x in c]
def dividi(a):
    f,i=a;r=pq.ParquetFile(f).read_row_group(i);k=np.array(classe(f,r));m=k!=0
    if not m.any():return 0
    g=shapely.from_wkb(r['geometry'].to_numpy()[m]);k=k[m];nm=[(x or {}).get('primary') or '' for x in r['names'].to_pylist()] if 'names' in r.schema.names else ['']*len(m)
    nm=np.array(nm,dtype=object)[m] if len(nm)==len(m) else np.array(['']*m.sum(),dtype=object)
    d=shapely.get_dimensions(g);q=np.where(k<0,(d==1),np.where(k<10,d==2,d==1));k=np.abs(k);g,k,nm=g[q],k[q],nm[q]
    if not len(g):return 0
    g=merc(g);b=shapely.bounds(g);n=2**7;x0,y0,x1,y1=[np.floor(b[:,j]*n).astype(int) for j in range(4)]
    out={}
    for j in range(len(g)):
        for x in range(x0[j],x1[j]+1):
            for y in range(y0[j],y1[j]+1):out.setdefault((x,y),[]).append(j)
    for (x,y),l in out.items():
        if not(65<=x<=71 and 43<=y<=50):continue
        pickle.dump((shapely.to_wkb(g[l]),k[l],nm[l]),open(f'{D}/parti/{x}_{y}_{os.path.basename(f)[:-3]}_{i}.pkl','wb'))
    return len(g)
def leggi(x,y):
    G,K,N=[],[],[]
    for f in glob.glob(f'{D}/parti/{x}_{y}_*.pkl'):
        a,b,c=pickle.load(open(f,'rb'));G.append(shapely.from_wkb(a));K.append(b);N.append(c)
    if not G:return None
    return np.concatenate(G),np.concatenate(K),np.concatenate(N)
# ---- 2. codifica
def pulito(s):
    'Il carattere del telefono ha solo le lettere fino a ÿ: le altre perdono il segno, gli altri alfabeti spariscono.'
    if all(ord(c)<256 or c in '’…€' for c in s):return s
    s=''.join(c if ord(c)<256 or c in '’…€' else ''.join(q for q in unicodedata.normalize('NFD',{'đ':'d','ł':'l','ı':'i','–':'-','“':'"','”':'"','‘':"'"}.get(c,c)) if ord(q)<256) for c in s);return ' '.join(s.split()).strip(' -/')
def anello(p):
    c=[np.array(p.exterior.coords)]
    for h in p.interiors:
        a=np.array(h.coords);c+=[a,c[0][:1]]
    return np.vstack(c) if len(c)>1 else c[0]
def codifica(g,k,n,liv,tx,ty,punti):
    """g in unita' di tessera, gia' tagliati."""
    U=4096;tol=(9,5,3)[liv];area=(6000,1500,500)[liv];nomi=[];ix={};el=[]
    def nome(s):
        s=pulito(s)
        if not s:return 0
        if s not in ix:nomi.append(s);ix[s]=len(nomi)
        return ix[s]
    gr={}
    for a,b,c in zip(g,k,n):gr.setdefault((int(b),c if b>=10 else ''),[]).append(a)
    for (b,c),l in sorted(gr.items()):
        if b<10:
            for a in l:
                a=shapely.simplify(a,tol)
                for p in shapely.get_parts(a):
                    if p.geom_type!='Polygon' or p.area<area:continue
                    if len(p.interiors):p=shapely.Polygon(p.exterior,[h for h in p.interiors if shapely.Polygon(h).area>area])
                    el.append((b,0,anello(p)[:-1]))
        else:
            m=shapely.line_merge(shapely.multilinestrings([q for a in l for q in shapely.get_parts(a) if q.geom_type=='LineString'])) if len(l)>1 else l[0]
            for q in shapely.get_parts(shapely.simplify(m,tol)):
                if q.geom_type=='LineString' and (q.length>(60,30,6)[liv]):el.append((b,nome(c),np.array(q.coords)))
    for b,c,x,y in punti:el.append((b,nome(c),np.array([[x,y]])))
    if not el:return b''
    o=[vi(len(nomi))]
    for s in nomi:
        e=s.encode()[:80].decode(errors='ignore').encode();o+=[vi(len(e)),e]
    corpo=[];q=0
    for b,c,a in el:
        a=np.rint(a).astype(int);a=np.clip(a,-64,U+64)
        if len(a)>1:
            t=np.ones(len(a),bool);t[1:]=(np.diff(a,axis=0)!=0).any(1);a=a[t]
        if (b<10 and len(a)<3) or (10<=b<30 and len(a)<2):continue
        d=np.diff(np.vstack([[[0,0]],a]),axis=0);corpo+=[bytes([b]),vi(c),vi(len(a))]+[zz(int(v)) for v in d.ravel()];q+=1
    return b''.join(o)+vi(q)+b''.join(corpo)
def tessere(dati,liv,X0,Y0,W,H,punti,filtro):
    n=2**Z[liv];g,k,nm=dati;m=np.array([MINIMO.get(int(q),2)<=liv if q>15 else (q!=10 and q!=11 and q!=3 and (q!=12 or liv>0) and (q not in(2,5) or liv>0)) for q in k]) if liv<2 else np.ones(len(k),bool)
    g,k,nm=g[m],k[m],nm[m];g=shapely.transform(g,lambda a:a*n)
    if liv<2:
        pol=k<10;ar=shapely.area(g);t=(~pol)|(ar>(1.5e-3,3e-4)[liv]);g,k,nm=g[t],k[t],nm[t]
        g=shapely.simplify(g,(.002,.001)[liv]);p=k<10;g[p]=shapely.make_valid(g[p])
    else:
        t=(k>=10)|(shapely.area(g)>4e-5);g,k,nm=g[t],k[t],nm[t];p=(k<10)&~shapely.is_valid(g);g[p]=shapely.make_valid(g[p])
    al=shapely.STRtree(g);out=[]
    for y in range(Y0,Y0+H):
        for x in range(X0,X0+W):
            if filtro and not shapely.intersects(IT,shapely.box(x/n,y/n,(x+1)/n,(y+1)/n)):out.append(b'');continue
            e=.012;i=al.query(shapely.box(x-e,y-e,x+1+e,y+1+e));i.sort();pt=punti.get((x,y),[])
            if not len(i) and not pt:out.append(b'');continue
            c=shapely.clip_by_rect(g[i],x-e,y-e,x+1+e,y+1+e);v=~shapely.is_empty(c)
            c=shapely.transform(c[v],lambda a:(a-[x,y])*4096);out.append(codifica(c,k[i][v],nm[i][v],liv,x,y,pt))
    return out
def scrivi(nome,liv,X0,Y0,W,H,t):
    if not any(t):return 0
    p=13+4*(W*H+1);o=[]
    for a in t:o.append(p);p+=len(a)
    o.append(p);open(f'{OUT}/{nome}','wb').write(b'NFM1'+struct.pack('>B4H',liv,X0,Y0,W,H)+struct.pack(f'>{len(o)}I',*o)+b''.join(t));return p
# ---- punti: localita' e servizi
def punti(liv):
    n=2**Z[liv];r={}
    for f in glob.glob(D+'/punti.pkl'):
        for b,c,x,y,pop in pickle.load(open(f,'rb')):
            if b==30 and pop<(100000,8000,0)[liv] or b!=30 and liv<(1 if b==36 else 2):continue
            t=(int(x*n),int(y*n));k=b
            if b==30:k=37 if pop>=300000 else 30 if pop>=100000 else 31 if pop>=10000 else 32 if pop>=1000 else 33
            r.setdefault(t,[]).append((k,c,(x*n-t[0])*4096,(y*n-t[1])*4096,-pop))
    return {k:[p[:4] for p in sorted(v,key=lambda q:(q[0]!=37,q[0],q[4]))][:250] for k,v in r.items()}
def basso(a):
    liv,x,y=a;d=leggi(x,y);s=2**(Z[liv]-7)
    if d is None:return (liv,x,y,[b'']*(s*s))
    return (liv,x,y,tessere(d,liv,x*s,y*s,s,s,punti(liv),False))
def alto(a):
    x,y=a;d=leggi(x,y)
    if d is None:return a,0
    return a,scrivi(f'2_{x}_{y}.nfm',2,x*64,y*64,64,64,tessere(d,2,x*64,y*64,64,64,punti(2),True))
if __name__=='__main__':
    os.makedirs(OUT,exist_ok=True);os.makedirs(D+'/parti',exist_ok=True);italia();t=time.time();R=[(x,y) for x in range(66,71) for y in range(44,51)]
    if sys.argv[3]=='dividi':
        L=[(f,i) for f in [D+f'/it_{q}.pq' for q in('seg','water','land','use','seg_l','water_l','land_l','use_l')] for i in range(pq.ParquetFile(f).num_row_groups)]
        with Pool(4,ini) as p:print(sum(p.imap_unordered(dividi,L)))
    elif sys.argv[3]=='livelli':
        with Pool(4,ini) as p:r=p.map(basso,[(l,x,y) for l in(0,1) for x,y in R],chunksize=1)
        for l in(0,1):
            s=2**(Z[l]-7);w,h=5*s,7*s;T=[b'']*(w*h)
            for q,x,y,a in r:
                if q==l:
                    for j,b in enumerate(a):T[((y-44)*s+j//s)*w+(x-66)*s+j%s]=b
            print(l,scrivi(f'{l}.nfm',l,66*s,44*s,w,h,T))
    else:
        Q=[tuple(map(int,a.split('_'))) for a in sys.argv[4:]] or R
        with Pool(4,ini) as p:
            for a,b in p.imap_unordered(alto,Q):print(a,b,round(time.time()-t),'s',flush=True)
    print(round(time.time()-t),'s')
