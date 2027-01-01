"""La rete che capisce le domande: vettori di parola a 4 bit e un piccolo transformer. Serve anche a preparare gli indici."""
import re,json,glob,os,unicodedata,math
import numpy as np,torch,torch.nn as nn,torch.nn.functional as F
R=os.path.abspath(os.path.join(os.path.dirname(__file__),'..','..'))
DATI=os.path.join(os.path.dirname(os.path.abspath(__file__)),'dati')
def norm(t):
    t=''.join(c for c in unicodedata.normalize('NFD',t.lower()) if unicodedata.category(c)!='Mn')
    return re.findall(r'[a-z]+|[0-9]+',t)
def schede():
    return [s for f in sorted(glob.glob(R+'/app/contenuti/manuali/*.json')) for s in json.load(open(f,encoding='utf-8'))['schede']]
def domande(f):
    o=[]
    for l in open(f'{DATI}/{f}.txt',encoding='utf-8'):
        if l[0]!='#' and ': ' in l:
            k,q=l.strip().split(': ',1);o+=[(k,x.split('/')[0].strip()) for x in q.split('|') if x.strip()]
    return o
D,TESTE,FF,STRATI,MASSIMO=128,4,256,2,24
def quattro(w):
    """Arrotonda ogni riga a 4 bit (-7..7); il gradiente passa come se nulla fosse."""
    s=w.abs().amax(-1,keepdim=True).clamp(min=1e-6)/7
    return w+((w/s).round()*s-w).detach()
def otto(w):
    s=w.abs().amax().clamp(min=1e-6)/127
    return w+((w/s).round()*s-w).detach()
class RMS(nn.Module):
    def __init__(s):super().__init__();s.g=nn.Parameter(torch.ones(D))
    def forward(s,x):return x*s.g/(x.pow(2).mean(-1,keepdim=True)+1e-6).sqrt()
class Strato(nn.Module):
    def __init__(s):
        super().__init__();s.n1=RMS();s.n2=RMS()
        s.qkv=nn.Parameter(torch.randn(3*D,D)*.05);s.o=nn.Parameter(torch.randn(D,D)*.01);s.a=nn.Parameter(torch.randn(FF,D)*.06);s.b=nn.Parameter(torch.randn(D,FF)*.01)
    def forward(s,x,m):
        B,L,_=x.shape;q,k,v=F.linear(s.n1(x),otto(s.qkv)).view(B,L,3,TESTE,D//TESTE).permute(2,0,3,1,4)
        a=(q@k.transpose(-1,-2))/math.sqrt(D//TESTE);a=a.masked_fill(~m[:,None,None,:],-1e9).softmax(-1)
        x=x+F.linear((a@v).transpose(1,2).reshape(B,L,D),otto(s.o))
        return x+F.linear(F.relu(F.linear(s.n2(x),otto(s.a))),otto(s.b))
class Rete(nn.Module):
    def __init__(s,V,w=None):
        super().__init__();s.e=nn.Parameter(torch.randn(V+1,D)*.1 if w is None else w);s.pos=nn.Parameter(torch.zeros(MASSIMO,D));s.peso=nn.Parameter(torch.zeros(V+1));s.st=nn.ModuleList(Strato() for _ in range(STRATI));s.nf=RMS()
    def forward(s,i):
        """i: indici con 0 = vuoto. Media pesata dei vettori finali, lunghezza 1."""
        m=i>0;x=quattro(F.embedding(i,s.e,sparse=s.training))+s.pos[:i.shape[1]]
        for l in s.st:x=l(x,m)
        p=(F.embedding(i,s.peso[:,None],sparse=False)[...,0].clamp(-4,4)).exp()*m
        return F.normalize((s.nf(x)*p[...,None]).sum(1)/p.sum(1,keepdim=True).clamp(min=1e-6),dim=-1)
def pacco(l,L=MASSIMO):
    n=max(1,min(L,max((len(x) for x in l),default=1)));o=np.zeros((len(l),n),dtype=np.int64)
    for i,x in enumerate(l):x=x[:n];o[i,:len(x)]=x
    return torch.from_numpy(o)
