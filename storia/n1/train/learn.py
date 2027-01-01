from examples import *
import numpy as np, math,time,json,struct
import torch
from torch import nn
from torch.nn import functional as F
from pathlib import Path
torch.set_num_threads(4)
torch.manual_seed(5230)
W=64; H=4; layers=2; limit=64; FFW=128
rows=examples()
v=['<pad>','<unk>','<q>','<m>','<s>','<ans>','<end>']+sorted(set(w for _,x,y in rows for w in x+y)-{'<unk>'})
vi={w:i for i,w in enumerate(v)}
voc=len(v)
print('Rows',len(rows),'lexicon',voc)
class Block(nn.Module):
    def __init__(s):
        super().__init__()
        s.wqkv=nn.Linear(W,3*W,bias=False);s.proj=nn.Linear(W,W,bias=False)
        s.u=nn.Linear(W,FFW,bias=False);s.v=nn.Linear(FFW,W,bias=False)
    def forward(s,x):
        b,t,c=x.shape
        y=F.layer_norm(x,(W,))
        q,k,v=[p.view(b,t,H,W//H).transpose(1,2) for p in s.wqkv(y).chunk(3,dim=-1)]
        a=F.scaled_dot_product_attention(q,k,v,is_causal=True)
        x=x+s.proj(a.transpose(1,2).reshape(b,t,c))
        return x+s.v(F.relu(s.u(F.layer_norm(x,(W,)))))
class Model(nn.Module):
    def __init__(s):
        super().__init__()
        s.wte=nn.Embedding(voc,W);s.wpe=nn.Embedding(limit,W)
        s.blocks=nn.Sequential(*[Block() for _ in range(layers)])
        s.classifier=nn.Linear(W,voc,bias=False)
        nn.init.normal_(s.wte.weight,0,.13);nn.init.normal_(s.wpe.weight,0,.032)
    def forward(s,t):
        x=s.wte(t)+s.wpe(torch.arange(t.shape[1]))
        return s.classifier(F.layer_norm(s.blocks(x),(W,)))
def encode(mode,x):
    return [vi['<'+mode+'>']]+[vi.get(w,1) for w in x]+[vi['<ans>']]
items=[]
for mode,x,y in rows:
    a=encode(mode,x)
    b=[vi[w] for w in y]+[vi['<end>']]
    assert len(a+b)<=limit
    items.append((a+b,[-1]*(len(a)-1)+b+[-1]))
lmax=max(len(x) for x,y in items)
index=torch.tensor([x+[0]*(lmax-len(x)) for x,y in items])
labels=torch.tensor([y+[-1]*(lmax-len(y)) for x,y in items])
net=Model()
print('weights',sum(p.numel() for p in net.parameters()),'max length',lmax)
out=Path('weights')
def pack():
    b=bytearray(struct.pack('>6H',0x4e31,W,H,layers,limit,voc))
    for w in v:
        t=w.encode("utf8"); b.extend(struct.pack('B',len(t))+t)
    for name,p in net.named_parameters():
        d=p.detach().numpy()
        scales=np.max(np.abs(d),axis=1).clip(1e-10)/127
        b.extend(scales.astype('>f4').tobytes())
        b.extend(np.rint(d/scales[:,None]).clip(-127,127).astype(np.int8).tobytes())
    (out/'model.tmp').write_bytes(b); (out/'model.tmp').replace(out/'n1.bin')
    print("bytes",len(b))
def demo():
    with torch.no_grad():
        for m,q in [('q','non vedo le strade nella mappa'),('q','il mio gps non prende bene dentro casa'),('q','perché il cielo è blu'),('m','per dire che sono in ritardo di znum minuti'),('s','sulla radio')]:
            idx=encode(m,tok(q)); yy=[]
            for j in range(45):
                last=int(net(torch.tensor([idx]))[0,-1].argmax())
                if last==6:break
                idx.append(last);yy.append(v[last])
            print(m,q,'=>',' '.join(yy))
if __name__=='__main__':
    opt=torch.optim.AdamW(net.parameters(),lr=0.003,weight_decay=.008)
    start=time.monotonic();nsteps=1650
    for j in range(nsteps):
        ids=torch.randint(len(items),(32,))
        xx=index[ids];yy=labels[ids]
        # Batch to longest active sequence only.
        lim=int((xx!=0).sum(1).max())
        pred=net(xx[:,:lim])
        loss=F.cross_entropy(pred.reshape(-1,voc),yy[:,:lim].reshape(-1),ignore_index=-1)
        opt.zero_grad(set_to_none=True);loss.backward()
        torch.nn.utils.clip_grad_norm_(net.parameters(),1.)
        opt.param_groups[0]['lr']=.0035*min(1,(j+1)/50)*(.2+.8*(.5+.5*math.cos(j/nsteps*math.pi)))
        opt.step()
        if j in [0,49,149,349,649,999,1349,1649]:
            print(j,round(loss.item(),3),round(time.monotonic()-start,1),'sec',flush=True)
            pack()
            if j>=349:demo()

    prompts=['gps','non vedo le strade nella mappa','il mio gps non prende bene dentro casa','perché il cielo è blu','funziona il gps senza una sim','il gps non va bene tra le case','quanti satelliti servono per il gps','perché il mio nokia non trova i satelliti','ho perso il segnale gps','non sento la radio sul nokia','a cosa servono le cuffie della radio','perché la cartina è vuota','che cos è symbian','come leggo un file di testo','come funziona il tuo modello','chi sei','quanto dista la luna dalla terra','la batteria si scarica','che sistema operativo ha questo telefono','come posso risparmiare batteria','è possibile usare una scheda da più memoria','come faccio a salvare una nota']
    with (out/'gold.tsv').open('w') as gold,torch.no_grad():
        for q in prompts:
            idx=encode('q',tok(q)); yy=[]
            for j in range(44):
                last=int(net(torch.tensor([idx]))[0,-1].argmax())
                if last==6:break
                idx.append(last);yy.append(last)
            print(q,' '.join(str(x) for x in yy),sep='\t',file=gold)
    print("training complete",flush=True)
