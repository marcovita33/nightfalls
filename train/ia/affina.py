"""Secondo addestramento, sulle domande dei manuali. Uso: affina.py lavoro minuti [seme]"""
import sys,os,pickle,time
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from rete import *
from voci import frasi
L=sys.argv[1]+'/';voc,E,fr=pickle.load(open(L+'parole.pkl','rb'));IDX={w:i+1 for i,w in enumerate(voc)}
def ids(t):return [IDX[w] for w in norm(t) if w in IDX][:MASSIMO]
S=schede();cl={s['id']:i for i,s in enumerate(S)};dom=[(cl[k.split('/')[0]],k,ids(x)) for f in('domande','domande2','domande3','domande4') if os.path.exists(f'{R}/train/ia/{f}.txt') for k,x in domande(f)]
# FINALE=1, solo per la rete da consegnare: impara anche dalle domande con cui e' gia' stata misurata
if os.environ.get('FINALE'):dom+=[(cl[k],k,ids(x)) for f in('prova','prova2') for k,x in domande(f)]
dom=[d for d in dom if d[2]]
testi=[[] for _ in S]
for i,s in enumerate(S):
    for t,x in s['sezioni']:
        testi[i].append(ids(s['titolo']+' '+t));testi[i]+=[z for z in(ids(f) for f in frasi(x.replace('\n',' '))) if len(z)>3]
NC=len(S);altro=[ids(x) for _,x in domande('altro')]
l0=[l.rstrip('\n').split(' :: ')[1].split('|') for l in open(R+'/train/ia/chiacchiere.txt') if l[0]!='#' and '::' in l]
for i,q in enumerate(l0):
    for x in q:
        if ids(x):dom.append((NC+i,'b',ids(x)))
prova=[(cl[k],ids(x),x) for k,x in domande('prova')]
def valuta(m):
    m.eval()
    with torch.no_grad():
        A=[(c,x) for c,_,x in dom if c<NC]+[(i,x) for i,t in enumerate(testi) for x in t];X=torch.cat([m(pacco([x for _,x in A[i:i+512]])) for i in range(0,len(A),512)]);y=torch.tensor([c for c,_ in A]);q=m(pacco([x or [0] for _,x,_ in prova]));h=q@X.T
        r=torch.stack([h[:,y==c].max(1).values for c in range(NC)],1);o=(-r).argsort(1);t=torch.tensor([c for c,_,_ in prova]);m.train()
        return (o[:,0]==t).float().mean().item(),(o[:,:3]==t[:,None]).any(1).float().mean().item()
if __name__=='__main__':
    torch.set_num_threads(int(os.environ.get('FILI','4')));sem=int(sys.argv[3]) if len(sys.argv)>3 else 1;torch.manual_seed(sem);rg=np.random.default_rng(sem)
    SW,I,T=pickle.load(open(L+'frasi_ia.pkl','rb'));m=Rete(len(voc));m.load_state_dict(torch.load(L+'rete0.pt'));print('prima',valuta(m),flush=True)
    per=[[d[2] for d in dom if d[0]==c] for c in range(NC+len(l0))];m.train()
    es=[torch.optim.SparseAdam([m.e],lr=float(os.environ.get('LRE','4e-4'))),torch.optim.AdamW([p for p in m.parameters() if p is not m.e],lr=6e-4,weight_decay=.02)];gr=[g for o in es for g in o.param_groups]
    for g in gr:g['base']=g['lr']
    vuote=set(IDX[w] for w in 'il lo la i gli le un una di a da in con su per che è e l d mi si ho ha non cosa come faccio fare devo posso se'.split() if w in IDX);comuni=np.arange(1,8000)
    # parole di senso vicino, prese da FastText: insegnano a riconoscere modi di dire mai scritti nelle domande
    F0=torch.from_numpy(E/np.linalg.norm(E,axis=1,keepdims=True));us=sorted({w for d in dom for w in d[2]}|{w for t in testi for x in t for w in x});VI={}
    for a in range(0,len(us),500):
        c=F0[[w-1 for w in us[a:a+500]]]@F0[:40000].T;v,i=c.topk(7,1)
        for k,w in enumerate(us[a:a+500]):
            z=[int(j)+1 for j,s in zip(i[k],v[k]) if s>.6 and int(j)+1!=w]
            if z:VI[w]=z
    PS=float(os.environ.get('SIN','.15'))
    def sporca(x,p=.12):
        y=[w for w in x if rg.random()>(.3 if w in vuote else p)]
        y=[VI[w][rg.integers(len(VI[w]))] if w in VI and w not in vuote and rg.random()<PS else w for w in y]
        if rg.random()<.15:y.insert(rg.integers(len(y)+1),int(rg.choice(comuni[:60])))
        if rg.random()<.1 and len(y)>2:i=rg.integers(len(y)-1);y[i],y[i+1]=y[i+1],y[i]
        return y[:MASSIMO] or x
    t0=time.time();fine=float(sys.argv[2])*60;n=0;C=NC+len(l0);med=None;ema=None
    while time.time()-t0<fine:
        r=(time.time()-t0)/fine
        for g in gr:g['lr']=g['base']*min(1,(n+1)/50)*(1-.95*r)
        # 48 schede per volta: 3 domande e 2 frasi ciascuna; piu' domande d'enciclopedia e frasi di Wikipedia come contrasto
        cc=rg.choice(C,40,False);x=[];y=[]
        for c in cc:
            q=per[c];
            for i in rg.choice(len(q),4,len(q)<4):x.append(sporca(q[i]));y.append(c)
            if c<NC:
                t=testi[c]
                for i in rg.choice(len(t),2,len(t)<2):x.append(sporca(t[i],.25));y.append(c)
        k=0
        for i in rg.choice(len(altro),40,False):x.append(sporca(altro[i]));y.append(-1-k);k+=1
        # coppie di Wikipedia, per non dimenticare
        a=rg.integers(0,len(I),64);s,c=I[a,0],I[a,1];j=(rg.random(64)*c).astype(int);z=(j+1)%c
        for b in range(64):
            u=[int(w) for w in SW[s[b]+j[b]] if w];v=[int(w) for w in SW[s[b]+z[b]] if w];x+=[sporca(u,.4),v];y+=[10000+b]*2
        y=torch.tensor(y);X=m(pacco(x));h=X@X.T/.07;N=len(y);h=h-torch.eye(N)*1e4;pos=(y[:,None]==y[None])&~torch.eye(N,dtype=torch.bool);lp=h-torch.logsumexp(h,1,keepdim=True);ok=pos.any(1)
        # basta somigliare ad alcune domande della scheda, non a tutte
        l=-(torch.logsumexp(lp.masked_fill(~pos,-1e4),1)-pos.sum(1).clamp(min=1).float().log())[ok].mean()*.5-((lp*pos).sum(1)/pos.sum(1).clamp(min=1))[ok].mean()*.5
        [o.zero_grad() for o in es];l.backward();[o.step() for o in es];n+=1;med=l.item() if med is None else .97*med+.03*l.item()
        if n%500==0:print(n,round(time.time()-t0),round(med,3),[round(v,3) for v in valuta(m)],flush=True)
    print('dopo',n,valuta(m));torch.save(m.state_dict(),L+(f'rete{sem}.pt' if sem>1 else 'rete.pt'))
