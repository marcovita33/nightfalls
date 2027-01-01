"""Primo addestramento, sulle voci di Wikipedia: frasi vicine devono avere vettori vicini. Uso: impara.py lavoro minuti"""
import sys,os,json,pickle,time,random,multiprocessing as mp
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from rete import *
L=sys.argv[1]+'/'
voc,E,fr=pickle.load(open(L+'parole.pkl','rb'));IDX={w:i+1 for i,w in enumerate(voc)}
def leggi(l):
    from voci import frasi
    v=json.loads(l);o=[]
    for s in frasi(v[2][:3500].replace('\n',' '))[:14]:
        i=[IDX[w] for w in norm(s) if w in IDX][:MASSIMO]
        if len(i)>=5:o.append(i)
    return [IDX[w] for w in norm(re.sub(r' \(.*','',v[0])) if w in IDX][:8],o
if __name__=='__main__':
    t0=time.time();f=L+'frasi_ia.pkl'
    if not os.path.exists(f):
        with mp.Pool(4) as p:A=[a for a in p.imap(leggi,open(L+'voci.jsonl'),chunksize=500) if len(a[1])>=2]
        S=np.zeros((sum(len(a[1]) for a in A),MASSIMO),np.int32);I=[];T=np.zeros((len(A),8),np.int32);k=0
        for n,(t,o) in enumerate(A):
            I.append((k,len(o)));T[n,:len(t)]=t
            for x in o:S[k,:len(x)]=x;k+=1
        pickle.dump((S,np.array(I),T),open(f,'wb'))
    S,I,T=pickle.load(open(f,'rb'));print(S.shape,len(I),time.time()-t0,flush=True)
    torch.manual_seed(1);rg=np.random.default_rng(1);torch.set_num_threads(4)
    w=torch.from_numpy(np.vstack([np.zeros((1,D),np.float32),E]))*1.0;m=Rete(len(voc),w)
    m.peso.data[1:]=torch.from_numpy(np.log(1e-3/(1e-3+fr/fr.sum()))).float()
    a=[p for p in m.parameters() if p is not m.e];os_=[torch.optim.SparseAdam([m.e],lr=8e-4),torch.optim.AdamW(a,lr=1.5e-3,weight_decay=.01)];gr=[g for o in os_ for g in o.param_groups]
    fine=float(sys.argv[2])*60;B=384
    TQ=[[IDX.get(w,0) for w in norm(t)] for t in("che cos'è","chi è","parlami di","cosa sono","che significa","dimmi di","","","cosa sai di","chi era")]
    t0=time.time();n=0;med=0
    # attenzione: lo strato delle parole è grande, quindi i gradienti si aggiornano solo sulle righe usate
    for g in gr:g['base']=g['lr']
    while time.time()-t0<fine:
        r=(time.time()-t0)/fine
        for g in gr:g['lr']=g['base']*min(1,n/200)*(1-r*.95)
        k=rg.integers(0,len(I),B);s,c=I[k,0],I[k,1];j=(rg.random(B)*c).astype(int);z=np.clip(j+rg.choice([-2,-1,1,2],B),0,c-1);z=np.where(z==j,(j+1)%c,z)
        q=S[s+j].copy();d=S[s+z].copy();keep=rg.random((B,1))*.7+.3;q[rg.random(q.shape)>keep]=0
        tt=rg.random(B)<.3
        ql=[list(x[x>0]) for x in q];dl=[list(x[x>0]) for x in d]
        for b in np.nonzero(tt)[0]:
            t=[x for x in T[k[b]] if x]
            if t:ql[b]=TQ[rg.integers(len(TQ))]+t;dl[b]=[x for x in S[s[b]] if x and (x not in t or rg.random()<.4)]
        x=m(pacco([[y for y in u if y] or [1] for u in ql]));y=m(pacco([u or [1] for u in dl]))
        h=x@y.T/.05;l=(F.cross_entropy(h,torch.arange(B))+F.cross_entropy(h.T,torch.arange(B)))/2
        [o.zero_grad() for o in os_];l.backward();[o.step() for o in os_];n+=1;med=.98*med+.02*l.item() if n>1 else l.item()
        if n%300==0:print(n,round(time.time()-t0),round(med,3),round((h.argmax(1)==torch.arange(B)).float().mean().item(),3),flush=True)
    torch.save(m.state_dict(),L+'rete0.pt');print('fatto',n,med)
