"""Terzo addestramento, per aggiungere schede senza rifare il pacchetto della microSD. Uso: affina2.py lavoro minuti seme
Parte dalla rete gia' consegnata (rete-consegnata.pt), impara da tutte le domande e intanto resta vicina alla rete di partenza
sulle domande e sulle frasi d'enciclopedia: i vettori delle voci, calcolati con quella, restano validi."""
import sys,glob
import affina as a
from affina import *
F2=[f for f in('domande','domande2','domande3','domande4','domande5','domande6','prova','prova2','emergenze-a','emergenze-b','emergenze-c','soli-nuove','soli-nuove2')]
torch.set_num_threads(int(os.environ.get('FILI','2')));sem=int(sys.argv[3]);torch.manual_seed(sem);rg=np.random.default_rng(sem)
SW,I,T=pickle.load(open(L+'frasi_ia.pkl','rb'));st=torch.load(L+'rete-consegnata.pt');m=Rete(len(voc));m.load_state_dict(st);v0=Rete(len(voc));v0.load_state_dict(st);v0.eval()
per=[[] for _ in range(NC+len(l0))]
for f in F2:
    for k,x in domande(f):
        if ids(x):per[cl[k.split('/')[0]]].append(ids(x))
for i,q in enumerate(l0):per[NC+i]=[ids(x) for x in q if ids(x)]
prova=[(cl[k],ids(x.split('/')[0])) for k,x in domande('soli-nuove3')]
def misura():
    m.eval()
    with torch.no_grad():
        A=[(c,x) for c in range(NC) for x in per[c]+testi[c] if x];X=torch.cat([m(pacco([x for _,x in A[i:i+512]])) for i in range(0,len(A),512)]);y=torch.tensor([c for c,_ in A]);h=m(pacco([x or [0] for _,x in prova]))@X.T
        r=torch.stack([h[:,y==c].max(1).values if (y==c).any() else torch.full((len(prova),),-1.) for c in range(NC)],1);o=(-r).argsort(1);t=torch.tensor([c for c,_ in prova])
        w=[x for x in altro if x][:2000];d=torch.cat([(m(pacco(w[i:i+500]))*v0(pacco(w[i:i+500]))).sum(1) for i in range(0,len(w),500)])
    m.train();return round((o[:,0]==t).float().mean().item(),3),round((o[:,:3]==t[:,None]).any(1).float().mean().item(),3),'vicinanza',round(d.mean().item(),4),round(d.min().item(),3)
m.train();es=[torch.optim.SparseAdam([m.e],lr=2e-4),torch.optim.AdamW([p for p in m.parameters() if p is not m.e],lr=3e-4,weight_decay=.01)];gr=[g for o in es for g in o.param_groups]
for g in gr:g['base']=g['lr']
def sporca(x,p=.12):
    y=[w for w in x if rg.random()>p];return y or x
PV=float(os.environ.get('VICINA','20'));t0=time.time();fine=float(sys.argv[2])*60;n=0;C=NC+len(l0);altro=[x for x in altro if x];print('prima',misura(),flush=True)
while time.time()-t0<fine:
    r=(time.time()-t0)/fine
    for g in gr:g['lr']=g['base']*min(1,(n+1)/50)*(1-.95*r)
    x=[];y=[]
    for c in rg.choice(C,40,False):
        q=per[c]
        for i in rg.choice(len(q),4,len(q)<4):x.append(sporca(q[i]));y.append(c)
        if c<NC:
            for i in rg.choice(len(testi[c]),2,len(testi[c])<2):x.append(sporca(testi[c][i],.25));y.append(c)
    na=len(x);k=[altro[i] for i in rg.choice(len(altro),64,False)];f=[[int(w) for w in SW[i] if w] for i in rg.integers(0,len(SW),64)];x+=k+[z or [1] for z in f];y+=[-1-i for i in range(128)]
    y=torch.tensor(y);p=pacco(x);X=m(p)
    with torch.no_grad():V=v0(p[na:])
    h=X@X.T/.07;N=len(y);h=h-torch.eye(N)*1e4;pos=(y[:,None]==y[None])&~torch.eye(N,dtype=torch.bool);lp=h-torch.logsumexp(h,1,keepdim=True);ok=pos.any(1)
    l=-(torch.logsumexp(lp.masked_fill(~pos,-1e4),1)-pos.sum(1).clamp(min=1).float().log())[ok].mean()*.5-((lp*pos).sum(1)/pos.sum(1).clamp(min=1))[ok].mean()*.5+PV*(1-(X[na:]*V).sum(1)).mean()
    [o.zero_grad() for o in es];l.backward();[o.step() for o in es];n+=1
    if n%300==0:print(n,round(time.time()-t0),round(l.item(),3),misura(),flush=True)
print('dopo',n,misura());torch.save(m.state_dict(),L+f'rete{sem}.pt')
