"""Sceglie le parole che la rete conosce e i loro vettori di partenza (FastText). Uso: parole.py cartella-lavoro"""
import sys,os,pickle,gzip,collections,orjson,numpy as np
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from rete import norm,schede,domande
L=sys.argv[1]+'/';c=pickle.load(open(L+'conteggi.pkl','rb'));q=collections.Counter()
for f in('itwikiquote','itwikibooks','itwikivoyage'):
    for i,l in enumerate(gzip.open(f'{L}wiki/{f}-00000.gz','rb')):
        q.update(norm((orjson.loads(l).get('x') or '')[:6000]))
mie=collections.Counter()
for f in('domande','domande2','domande3','domande4','altro'):
    if os.path.exists(os.path.dirname(os.path.abspath(__file__))+f'/{f}.txt'):
        for _,x in domande(f):mie.update(norm(x))
for s in schede():mie.update(norm(' '.join([s['titolo']]+s['parole']+[a+' '+b for a,b in s['sezioni']])))
N=64000
p={w:c[w]+30*q[w]+(10**9 if w in mie else 0) for w in set(c)|set(mie) if (c[w]>=6 or w in mie) and len(w)<24 and (not w.isdigit() or len(w)<3 or c[w]>3000)}
voc=sorted(p,key=lambda w:-p[w])[:N];voc.sort(key=lambda w:-(c[w]+30*q[w]))
from gensim.models import FastText
m=FastText.load(L+'ft.model');E=np.stack([m.wv[w] for w in voc]);E-=E.mean(0);n=np.linalg.norm(E,axis=1,keepdims=True)
E=E/np.maximum(n,1e-6);fr=np.array([c[w]+30*q[w]+1 for w in voc],dtype=np.float64)
pickle.dump((voc,E.astype(np.float32),fr),open(L+'parole.pkl','wb'));print(len(voc),voc[-20:],p[voc[-1]])
