"""Posti utili per «Portami lì», un file NFM1 (vedi crea.py) per genere: V_<lettera>.nfm, livello 4, tessere z10.
Uso: utili.py cartella-dati cartella-uscita.  Servono punti.pkl, it_water.pq, it_negozi.pq, it_rifugi.pq (scarica.py) e italia.pkl.
Tessera: quanti (varint); per ogni posto: x e y a 20 bit dentro la tessera, in 5 byte, poi il nome come lo scrive Java (lunghezza u16, UTF-8)."""
import sys,re,pickle,struct,collections,math,numpy as np,shapely,pyarrow.parquet as pq
D,OUT=sys.argv[1:3];sys.argv+=['','']
import crea
from crea import vi,pulito,merc
crea.OUT=OUT;IT=pickle.load(open(D+'/italia.pkl','rb'));shapely.prepare(IT)
X0,Y0,W,H=528,352,48,56;P=collections.defaultdict(list)
def nome(x):return pulito(((x or {}).get('primary') or '').strip())[:48]
for k,n,x,y,_ in pickle.load(open(D+'/punti.pkl','rb')):
    if k in(34,35,36):P['WFH'[k-34]].append((x,y,pulito(n or '')[:48]))
def da(f,scelta,lettera,minimo=.6):
    t=pq.read_table(f'{D}/{f}.pq').to_pylist();t=[(r,lettera(r)) for r in t if scelta(r) and (r.get('confidence') is None or r['confidence']>=minimo)];t=[(r,l) for r,l in t if l]
    g=merc(shapely.centroid(shapely.from_wkb([r['geometry'] for r,_ in t])));ok=shapely.contains(IT,g);c=shapely.get_coordinates(g)
    for (r,l),d,(x,y) in zip(t,ok,c):
        if d:P[l].append((x,y,nome(r['names'])))
GEN={'grocery_store':'A','hardware_store':'T','building_supply_store':'T','veterinarian':'Z','animal_hospital':'Z','emergency_pet_hospital':'Z','mountain_hut':'R','campground':'C','fire_station':'V','police_station':'P','gas_station':'B'}
gen=lambda r:(r['taxonomy'] or {}).get('primary')
da('it_negozi',lambda r:True,lambda r:GEN.get(gen(r)))
CASE={'restaurant','lodge','hotel','cabin','lodging','mountain','italian_restaurant','bar','mountain_hut','hostel','hiking_trail','diner','inn','cottage','campground','austrian_restaurant',None,'bed_and_breakfast'}
da('it_rifugi',lambda r:gen(r) in CASE and re.match(r'(?i)(rifugio|bivacco|capanna|ricovero|schutzhaus|berghütte|biwak)\b|.*hütte$',(r['names'] or {}).get('primary') or ''),lambda r:'R',.4)
t=pq.read_table(D+'/it_water.pq',filters=[('class','=','spring')]).to_pylist()
g=merc(shapely.centroid(shapely.from_wkb([r['geometry'] for r in t])))
for r,q in zip(t,g):
    if shapely.contains(IT,q):P['S'].append((q.x,q.y,nome(r['names'])))
for k in sorted(P):
    cel=collections.defaultdict(list);gia=collections.defaultdict(list);n=0
    for x,y,s in sorted(P[k],key=lambda p:-len(p[2])):
        a,b=int(x*2**30),int(y*2**30);c=(a>>12,b>>12);d=2700 if s else 300 # doppioni: stesso nome entro circa 75 m, senza nome entro 8 m
        if any(abs(u-a)<d and abs(v-b)<d and (z==s or not s) for i in(-1,0,1) for j in(-1,0,1) for u,v,z in gia[c[0]+i,c[1]+j]):continue
        gia[c].append((a,b,s));cel[a>>20,b>>20].append((a&0xFFFFF,b&0xFFFFF,s));n+=1
    T=[]
    for y in range(H):
        for x in range(W):
            l=sorted(cel.pop((X0+x,Y0+y),[]));o=[vi(len(l))] if l else []
            for a,b,s in l:
                e=s.encode();o+=[(a<<20|b).to_bytes(5,'big'),struct.pack('>H',len(e)),e]
            T.append(b''.join(o))
    assert not cel,list(cel)[:3]
    print(k,n,'di',len(P[k]),crea.scrivi(f'V_{k}.nfm',4,X0,Y0,W,H,T),'byte, la piu\' piena',max(map(len,T)))
