"""Scrive i file che il telefono legge. Uso:
  indici.py lavoro rete      parole, rete, manuali e codice dei testi in app/ia/res
  indici.py lavoro jar       enciclopedia breve, stessa cartella
  indici.py lavoro microsd   enciclopedia lunga in lavoro/ia
Formati e passi devono restare uguali a quelli di app/ia/src."""
import sys,os,json,pickle,struct,re,glob,math,time,multiprocessing as mp
from collections import Counter,defaultdict
import numpy as np
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from rete import *
from voci import frasi
L=sys.argv[1]+'/' if len(sys.argv)>1 else './';RES=R+'/app/ia/res/';SRC=R+'/app/ia/src/'
J=open(SRC+'IaTesto.java',encoding='utf-8').read()
FINALI=re.findall(r'"(\w+)"',re.search(r'FINALI=\{(.*?)\}',J).group(1));VUOTE=set(re.search(r'VUOTE="(.*?)"',J).group(1).split())
LABEL=[x.split('=')[0] for x in re.findall(r'"([^"]*=[^"]*)"',re.search(r'String\[\] VOCI=\{(.*?)\};',open(SRC+'IaFatti.java',encoding='utf-8').read(),re.S).group(1))]
def mescola(h):h&=0xffffffff;h^=h>>15;h=h*0x2c1b3c6d&0xffffffff;return h^h>>12
def impronta(w):
    h=0
    for c in w:h=h*31+ord(c)&0xffffffff
    return mescola(h)
def segno(h):return h-(1<<32) if h>>31 else h
def radice(w):
    n=len(w)
    if n<4 or w[0]<='9':return w
    for f in FINALI:
        if n-len(f)>=4 and w.endswith(f):return w[:-len(f)]
    if w[-1] in 'aeiou':
        w=w[:-1]
        if len(w)>3 and w[-1]=='i':w=w[:-1]
        if len(w)>3 and w[-1]=='h':w=w[:-1]
    return w
CLASSI=[('quando',),('dove',),('quanto','quanti','quanta','quante'),('perche',),('come',)]
def chiave(x):
    p=norm(x);k=next((i+1 for i,c in enumerate(CLASSI) if any(w in c for w in p)),0);h=k
    for r in sorted(segno(impronta(radice(w))) for w in set(p) if w not in VUOTE):h=mescola(h*31+r)
    return h
def scrivi(p,b):
    os.makedirs(os.path.dirname(p),exist_ok=True);open(p,'wb').write(b)
def utf(s):b=s.encode();return struct.pack('>H',len(b))+b
def carica(nome='rete.pt'):
    voc,E,fr=pickle.load(open(L+'parole.pkl','rb'));m=Rete(len(voc));m.load_state_dict(torch.load(L+nome));m.eval();return voc,fr,m,{w:i+1 for i,w in enumerate(voc)}
def capisci(m,IDX,testi,B=512):
    o=[];l=[[IDX[w] for w in norm(t) if w in IDX][:MASSIMO] or [0] for t in testi]
    with torch.no_grad():
        for i in range(0,len(l),B):o.append(m(pacco(l[i:i+B])).numpy())
    return np.concatenate(o)
def otto_bit(v):return np.clip(np.round(v*300),-127,127).astype(np.int8)
def fai_rete():
    voc,fr,m,IDX=carica();V=len(voc);h=np.array([segno(impronta(w)) for w in voc],np.int64);o=np.unique(h,return_index=True)[1]  # se due parole hanno la stessa impronta resta la più frequente
    for f in glob.glob(RES+'ia[!w]*'):os.remove(f)
    lf=np.log2(fr);cl=np.clip(np.round((lf-lf.min())/(lf.max()-lf.min())*40),0,40).astype(np.int8)
    scrivi(RES+'iap',struct.pack('>i',len(o))+h[o].astype('>i4').tobytes()+cl[o].tobytes())
    E=m.e.detach().numpy()[1:];sc=np.abs(E).max(1)/7;q=np.round(E/sc[:,None]).astype(int);s8=np.clip(np.round(sc/.0004),1,255).astype(np.uint8)
    # vicine: parole di radice diversa e senso simile, dai vettori di FastText che non sanno nulla delle nostre domande
    F0=pickle.load(open(L+'parole.pkl','rb'))[1];F0=F0/np.linalg.norm(F0,axis=1,keepdims=True);rad=np.array([segno(impronta(radice(w))) for w in voc]);righe=bytearray()
    q=q[o];vic=np.zeros((V,3),np.int64);pv=np.zeros((V,3),np.uint8);com=np.arange(min(V,45000))
    for a in range(0,V,1000):
        c=F0[a:a+1000]@F0[com].T;t=np.argpartition(-c,14,1)[:,:14]
        for i in range(len(c)):
            k=0;v=set([rad[a+i]])
            if voc[a+i] in VUOTE:continue
            for j in sorted(t[i],key=lambda j:-c[i,j]):
                if c[i,j]<.62 or k==3:break
                if rad[j] in v or voc[j] in VUOTE or voc[j][0]<='9':continue
                v.add(rad[j]);vic[a+i,k]=rad[j];pv[a+i,k]=int(c[i,j]*255);k+=1
    hi=(q[:,0::2]&15)<<4|(q[:,1::2]&15)
    for r,i in enumerate(o):
        righe+=hi[r].astype(np.uint8).tobytes()
        for k in range(3):righe+=struct.pack('>iB',int(vic[i,k]),int(pv[i,k]))
    for k in range(0,V,512):scrivi(f'{RES}iav{k//512}',bytes(righe[k*79:(k+512)*79]))
    b=b''
    for l in m.st:
        for w in(l.qkv,l.o,l.a,l.b):
            w=w.detach().numpy();s=max(np.abs(w).max(),1e-6)/127;b+=struct.pack('>f',s)+np.round(w/s).astype(np.int8).tobytes()
    for g in(m.st[0].n1,m.st[0].n2,m.st[1].n1,m.st[1].n2,m.nf):b+=g.g.detach().numpy().astype('>f4').tobytes()
    p=m.pos.detach().numpy();s=max(np.abs(p).max(),1e-6)/127;b+=struct.pack('>f',s)+np.round(p/s).astype(np.int8).tobytes()
    pe=np.round(m.peso.detach().numpy()[1:].clip(-4,4)*31.75).astype(np.int8);b+=struct.pack('>i',len(o))+s8[o].tobytes()+pe[o].tobytes();scrivi(RES+'iar',b)
    # manuali
    S=schede();ids=[s['id'] for s in S];sez=[(a,k) for a,s in enumerate(S) for k in range(len(s['sezioni']))];num={(S[a]['id'],k):i for i,(a,k) in enumerate(sez)}
    B=[l.rstrip('\n').split(' :: ') for l in open(R+'/train/ia/chiacchiere.txt',encoding='utf-8') if l[0]!='#' and ' :: ' in l]
    P=[]
    for f in('domande','domande2','domande3','domande4')+(('prova','prova2') if os.environ.get('FINALE') else ())+(('emergenze-a','emergenze-b','emergenze-c','domande5','domande6') if not os.environ.get('SENZA_EMERGENZE') else ()):
        if not os.path.exists(f'{R}/train/ia/{f}.txt'):continue
        for k,x in domande(f):
            a,*c=k.split('/')
            if c:P.append((num[a,int(c[0])],x))
            else:P.append((a,x))
    sicure={x for z,x in P if not isinstance(z,str)};P=[(z,x) for z,x in P if not(isinstance(z,str) and x in sicure)] # vince chi indica la sezione
    for i,(a,k) in enumerate(sez):
        s=S[a];t,x=s['sezioni'][k];P.append((i,s['titolo']+' '+t))
        for z in frasi(x.replace('\n',' ')):
            if len(norm(z))>3:P.append((i,z))
        if k==0:P.append((i,s['titolo']))
    for i,(_,x) in enumerate(B):P+=[(len(sez)+i,y) for y in x.split('|')]
    if os.path.exists(R+'/train/ia/altro.txt'):P+=[(65535,x) for _,x in domande('altro')]
    X=capisci(m,IDX,[x for _,x in P]);T=np.array([norm(x)!=[] for _,x in P])
    # le domande senza sezione vanno a quella della scheda che le somiglia di piu'
    sv=capisci(m,IDX,[S[a]['titolo']+' '+S[a]['sezioni'][k][0]+' '+S[a]['sezioni'][k][1] for a,k in sez]);lab=[]
    for j,(a,x) in enumerate(P):
        if isinstance(a,str):
            c=[i for i,(z,_) in enumerate(sez) if ids[z]==a];w=set(map(radice,norm(x)))-VUOTE
            def voto(i):
                t=S[sez[i][0]]['sezioni'][sez[i][1]];y=set(map(radice,norm(t[0]+' '+t[1])));return float(sv[i]@X[j])+.5*len(w&y)/max(1,len(w))+(.12 if sez[i][1]==0 else 0)
            a=max(c,key=voto)
        lab.append(a)
    b=struct.pack('>H',len(ids))+b''.join(map(utf,ids))+struct.pack('>H',len(sez))+b''.join(struct.pack('>hh',*z) for z in sez)+struct.pack('>H',len(B))+b''.join(utf(z[0]) for z in B)
    b+=struct.pack('>H',len(P))+np.array(lab).astype('>u2').tobytes()+otto_bit(X).tobytes()
    tf=[]
    for i,(a,k) in enumerate(sez):
        s=S[a];t,x=s['sezioni'][k];c=Counter()
        for w in norm(x):c[radice(w)]+=1
        for w in norm(t):c[radice(w)]+=3
        for w in norm(s['titolo']+' '+' '.join(s['parole'])):c[radice(w)]+=2.5
        tf.append({w:v/(v+1.2) for w,v in c.items() if w not in VUOTE})
    for f in('domande','domande2','domande3','domande4'):
        if os.path.exists(f'{R}/train/ia/{f}.txt'):pass
    for (_,x),l in zip(P,lab):
        if l<len(sez):
            for w in set(map(radice,norm(x))):
                if w not in VUOTE:tf[l][w]=max(tf[l].get(w,0),.6)
    df=Counter(w for t in tf for w in t);ter=sorted(df,key=lambda w:segno(impronta(w)));N=len(sez);pos=[0];dove=[];forza=[]
    inv=defaultdict(list)
    for i,t in enumerate(tf):
        for w,v in t.items():inv[w].append((i,v))
    for w in ter:
        for i,v in inv[w]:dove.append(i);forza.append(min(255,int(v*255)))
        pos.append(len(dove))
    idf=[min(255,int(255*math.log(1+N/df[w])/math.log(1+N))) for w in ter]
    b+=struct.pack('>H',len(ter))+b''.join(struct.pack('>i',segno(impronta(w))) for w in ter)+bytes(idf)+np.array(pos).astype('>u2').tobytes()+np.array(dove).astype('>u2').tobytes()+bytes(forza);scrivi(RES+'iam',b)
    # curiosita: impronta delle parole piene -> impronta del titolo
    cu={}
    for l in open(R+'/train/ia/curiosita.txt',encoding='utf-8'):
        if l[0]!='#' and ': ' in l:
            a,q=l.strip().split(': ',1)
            for x in q.split('|'):cu[segno(chiave(x))]=segno(impronta(' '.join(norm(a))))
    scrivi(RES+'iaq',struct.pack('>H',len(cu))+b''.join(struct.pack('>ii',k,cu[k]) for k in sorted(cu)))
    c=pickle.load(open(L+'codice.pkl','rb'));pp=[p.replace('€','\x01').replace('√','\x02').encode('latin-1') for p in c['parole']]
    scrivi(RES+'iac',struct.pack('>Hi',len(pp),sum(map(len,pp)))+bytes(map(len,pp))+b''.join(pp))
    print(V,'parole',len(P),'domande e frasi',len(ter),'radici',len(dove))
def pulisci(t):return ''.join(c for c in t if c in '\n€√' or 32<=ord(c)<127 or 160<=ord(c)<256)
COD=None
def _codice():
    global COD
    if COD is None:
        from codice import Codice
        from tokenizers import Tokenizer
        d=pickle.load(open(L+'codice.pkl','rb'));COD=Codice.__new__(Codice);COD.__dict__.update(d);COD.t=Tokenizer.from_str(d['t'])
    return COD
ART={'il','lo','la','i','gli','le','l','un','una','uno','the'}
def una(a):
    """Testo compresso, titoli e radici di una voce."""
    i,l,mx=a;t,red,tx,fa,med=json.loads(l);par=[]
    for p in tx.split('\n'):
        if sum(map(len,par))+len(p)>mx:
            if par:break
            f=frasi(p);p=''
            for s in f:
                if p and len(p)+len(s)>mx:break
                p+=(' ' if p else '')+s
            p=p[:mx+300]
        par.append('\xa6'.join(frasi(p)))
    x='\n'.join(par);fs='|'.join(chr(48+LABEL.index(k))+str(v).replace('|','/').replace('\n',' ') for k,v in fa.items() if k in LABEL)
    s=pulisci(t.replace('\n',' ')+'\n'+fs+'\n'+x.replace('|','/'));b=bytes([med])+_codice().scrivi([s])[0]
    tit={}
    def agg(u,k):
        w=norm(u)
        if not w:return
        for z,j in((w,k),(w[1:],max(k,2)) if len(w)>1 and w[0] in ART else (w,k)):
            h=impronta(' '.join(z));tit[h]=min(j,tit.get(h,9))
    agg(t,0);agg(re.sub(r' \(.*','',t),1)
    if ',' in t:agg(t.split(',')[0],3)
    for r in red:agg(r,2);agg(re.sub(r' \(.*','',r),3)
    if ('nato' in fa or 'morto' in fa) and i<25000 and len(norm(t))>1:agg(norm(t)[-1],3)
    c=Counter()
    for w in norm(t):c[radice(w)]+=6
    for r in red[:12]:
        for w in norm(r):c[radice(w)]+=1.5
    for k,p in enumerate(par):
        for w in norm(p):c[radice(w)]+=2.2 if k==0 else 1 if k<4 else .5
    n=sum(c.values());return b,tit,[(w,v/(v+1.5*(.4+.6*n/400))) for w,v in c.items() if w not in VUOTE and len(w)<24],t+'. '+frasi(tx)[0][:400]
def fai_pacco(voci,mx,fT,fP,maxlista,filex,dest,nome,celle):
    t0=time.time();li=[]
    for i,l in enumerate(open(L+'voci.jsonl')):
        if i>=voci:break
        li.append((i,l,mx))
    with mp.Pool(4) as p:V=p.map(una,li,chunksize=200)
    N=len(V);print(N,'voci',round(time.time()-t0),flush=True);tot=Counter();pr=[0];blo=[];dim=0
    def chiudi():
        b=struct.pack('>H',len(blo))+b''.join(struct.pack('>H',len(x)) for x in blo)+b''.join(blo);scrivi(dest+nome('x%d'%(len(pr)-1)),b);tot['testi']+=len(b)
    for i,v in enumerate(V):
        if dim+len(v[0])>filex:chiudi();pr.append(i);blo.clear();dim=0
        blo.append(v[0]);dim+=len(v[0])
    chiudi();T=[[] for _ in range(fT)];H=set();altri=defaultdict(list)
    for i,v in enumerate(V):
        for h,k in v[1].items():altri[h].append((k,i))
    for h,x in altri.items():
        H.add(h)
        for k,i in sorted(x)[:4]:T[(h>>8)%fT].append((segno(h),i*16+k))
    for k,x in enumerate(T):
        x.sort();b=struct.pack('>i',len(x))+b''.join(struct.pack('>i',h)+d.to_bytes(3,'big') for h,d in x);scrivi(dest+nome('t%d'%k),b);tot['titoli']+=len(b)
    inv=defaultdict(list)
    for i,v in enumerate(V):
        for w,f in v[2]:inv[w].append((f,i))
    P=[[] for _ in range(fP)];minimo=2 if voci>20000 else 1
    for w,x in inv.items():
        if len(x)<minimo or len(x)>N*.25:continue
        h=impronta(w);r=min(255,max(1,int(255*math.log(1+N/len(x))/math.log(1+N))));x.sort(key=lambda z:(-z[0],z[1]));x=x[:maxlista]
        P[(h>>8)%fP].append((segno(h),r,b''.join((i*16+min(15,max(1,round(f*15)))).to_bytes(3,'big') for f,i in x)))
    for k,x in enumerate(P):
        x.sort();u=[]
        for z in x:
            if u and u[-1][0]==z[0]:continue
            u.append(z)
        b=struct.pack('>H',len(u))+b''.join(struct.pack('>iBH',h,r,len(q)//3) for h,r,q in u)+b''.join(q for _,_,q in u);scrivi(dest+nome('p%d'%k),b);tot['parole']+=len(b)
    bit=max(8,len(H)*9//8*8);bit=(len(H)*9+7)//8*8;F=np.zeros(bit,np.uint8)
    for h in H:F[(h>>1)%bit]=1;F[(mescola(h^0x5bd1e995)>>1)%bit]=1
    F=np.packbits(F,bitorder='little').tobytes()
    # vettori delle voci, divisi in gruppi
    ce=b''
    if celle:
        torch.set_num_threads(4);_,_,m,IDX=carica();X=capisci(m,IDX,[v[3] for v in V]);rg=np.random.default_rng(1);C=X[rg.choice(N,celle,False)]
        for _ in range(8):
            a=np.concatenate([(X[i:i+8192]@C.T).argmax(1) for i in range(0,N,8192)]);C=np.stack([X[a==k].mean(0) if (a==k).any() else X[rg.integers(N)] for k in range(celle)]);C/=np.linalg.norm(C,axis=1,keepdims=True)
        a=np.concatenate([(X[i:i+8192]@C.T).argmax(1) for i in range(0,N,8192)]);ce=otto_bit(C).tobytes();s=np.abs(X).max(1)/7;q=np.round(X/s[:,None]).astype(int);nn=np.linalg.norm(q,axis=1);hi=((q[:,0::2]&15)<<4|(q[:,1::2]&15)).astype(np.uint8)
        for k in range(celle):
            i=np.nonzero(a==k)[0];b=struct.pack('>H',len(i))+b''.join(int(j).to_bytes(3,'big')+bytes([min(255,round(4000/nn[j]))])+hi[j].tobytes() for j in i);scrivi(dest+nome('v%d'%k),b);tot['senso']+=len(b)
    b=struct.pack('>iiHHH',0x4E464132,N,fT,fP,len(pr))+np.array(pr).astype('>i4').tobytes()+struct.pack('>i',len(F))+F+struct.pack('>H',celle)+ce;scrivi(dest+nome('m'),b);tot['guida']+=len(b)
    print(dict(tot),len(pr),'file di testo',round(time.time()-t0),'s')
if __name__=='__main__':
    c=sys.argv[2]
    if c=='rete':fai_rete()
    if c=='jar':
        for f in glob.glob(RES+'iaw*'):os.remove(f)
        fai_pacco(12000,750,16,32,120,48000,RES,lambda n:'iaw'+n,48)
    if c=='microsd':
        for f in glob.glob(L+'ia/*.nfa'):os.remove(f)
        fai_pacco(80000,6000,64,256,350,480000,L+'ia/',lambda n:n+'.nfa',256)
