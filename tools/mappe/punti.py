"""Localita' e servizi: scrive punti.pkl per crea.py e luoghi.dat per la ricerca.  Uso: punti.py cartella-dati cartella-uscita
luoghi.dat: 'NFL1', quanti u32, blocchi u16; per ogni blocco (64 luoghi) chiave UTF e posizione u32; poi i luoghi:
nome UTF, provincia UTF, x u32, y u32 (Mercatore, 2^30 = tutto il mondo), importanza u8."""
import re,sys,pickle,struct,math,unicodedata,numpy as np,shapely,pyarrow.parquet as pq
from crea import merc,italia
D,OUT=sys.argv[1:3];IT=italia();shapely.prepare(IT)
def carica(f):
    t=pq.read_table(f'{D}/{f}.pq');g=merc(shapely.centroid(shapely.from_wkb(t['geometry'].to_numpy())));n=[(x or {}).get('primary') or '' for x in t['names'].to_pylist()];return t,shapely.get_x(g),shapely.get_y(g),n
P=[]
def italiano(x):
    a=dict((x or {}).get('common') or []).get('it') or (x or {}).get('primary') or '';return a.split('/')[-1].strip() if '/' in a else a
def dentro(x,y):return shapely.contains_xy(IT,x,y)
t,x,y,n=carica('it_div');n=[italiano(q) for q in t['names'].to_pylist()];m=dentro(x,y);s=t['subtype'].to_pylist();c=t['class'].to_pylist();pop=t['population'].to_pylist();pa=t['country'].to_pylist()
STIMA={'megacity':500000,'city':60000,'town':10000,'village':1200,'hamlet':150};L=[]
for i in range(len(n)):
    if n[i] and any(q.isalpha() and ord(q)<592 for q in n[i]) and not re.search(r'^Roma [IVX]+$|Circoscrizione|Municip',n[i]) and s[i] in('locality','neighborhood','macrohood','microhood') and (m[i] or s[i]=='locality'):
        q=pop[i] or STIMA.get(c[i],80 if s[i]=='locality' else 60)
        P.append((30,n[i],x[i],y[i],q))
        if m[i] and pa[i] in('IT','SM','VA') and s[i]=='locality':L.append((n[i],x[i],y[i],q))
def vicini(l,d):
    'toglie i doppioni entro d'
    v=set();o=[]
    for p in l:
        k=(round(p[2]/d),round(p[3]/d))
        if k not in v:v.add(k);o.append(p)
    return o
t,x,y,n=carica('it_inf');m=dentro(x,y);c=t['class'].to_pylist();P+=vicini([(34,'',x[i],y[i],0) for i in range(len(n)) if m[i] and c[i]=='drinking_water'],1e-6)
t,x,y,n=carica('it_osp');m=dentro(x,y);P+=vicini([(36,n[i],x[i],y[i],0) for i in range(len(n)) if m[i]],2e-6)
t,x,y,n=carica('it_farm');m=dentro(x,y);q=t['confidence'].to_pylist();P+=vicini([(35,n[i][:40],x[i],y[i],0) for i in range(len(n)) if m[i] and q[i]>=.9],1e-6)
pickle.dump(P,open(D+'/punti.pkl','wb'))
from collections import Counter;print(Counter(p[0] for p in P))
t=pq.read_table(D+'/it_area.pq',filters=[('subtype','=','county'),('country','=','IT')]);A=merc(shapely.from_wkb(t['geometry'].to_numpy()));NA=[a['primary'] for a in t['names'].to_pylist()]
prov=['']*len(L)
for a,b in zip(*shapely.STRtree(A).query(shapely.points([p[1] for p in L],[p[2] for p in L]),predicate='intersects')):prov[a]=NA[b]
def piega(s):return ''.join(q for q in unicodedata.normalize('NFD',s.lower().replace('’',"'").replace("'",' ').replace('-',' ')) if unicodedata.category(q)!='Mn')
# I nomi doppi, come Bolzano - Bozen, si trovano da entrambe le parti.
R=sorted((piega(k),-q,a,p,x,y) for (a,x,y,q),p in zip(L,prov) for k in dict.fromkeys([a]+a.split(' - ')));seen=set();Q=[]
for r in R:
    k=(r[0],r[3],round(r[4]*2**13),round(r[5]*2**13))
    if k not in seen:seen.add(k);Q.append(r)
utf=lambda s:struct.pack('>H',len(s.encode()))+s.encode();corpo=b'';pos=[]
for i,r in enumerate(Q):
    if i%64==0:pos.append((r[0][:24],len(corpo)))
    corpo+=utf(r[2])+utf(r[3].replace('Provincia di ','').replace('Città metropolitana di ',''))+struct.pack('>IIB',int(r[4]*2**30),int(r[5]*2**30),min(255,int(math.log2(max(1,-r[1]))*10)))
ix=b''.join(utf(a) for a,_ in pos);t0=10+len(ix)+4*len(pos)
open(OUT+'/luoghi.dat','wb').write(b'NFL1'+struct.pack('>IH',len(Q),len(pos))+b''.join(utf(a)+struct.pack('>I',t0+b) for a,b in pos)+corpo);print(len(Q),'luoghi',t0+len(corpo));print(Q[::9000])
