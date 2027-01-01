"""Compressione dei testi: sillabe e parole frequenti (BPE) scritte con uno o due byte. Il telefono la scioglie con una tabella."""
import struct,random,json
from collections import Counter
UNO=150            # codici da un byte; gli altri primi byte aprono un codice da due
DUE=(255-UNO)*256  # 255 introduce un carattere fuori tabella
class Codice:
    def __init__(s,testi=None,n=UNO+DUE):
        from tokenizers import Tokenizer,models,trainers,pre_tokenizers
        s.t=Tokenizer(models.BPE());s.t.pre_tokenizer=pre_tokenizers.Split(__import__('tokenizers').Regex(r" ?[^\s]+|\s+"),'isolated')
        s.t.train_from_iterator(testi,trainers.BpeTrainer(vocab_size=n,show_progress=False,max_token_length=18,initial_alphabet=[chr(c) for c in range(32,256) if not 127<=c<160]+['\n','€','√']))
        s.voc=s.t.get_vocab();s.inv={v:k for k,v in s.voc.items()};c=Counter()
        for e in s.t.encode_batch(testi[:20000]):c.update(e.ids)
        o=sorted(s.voc.values(),key=lambda i:-c[i]);s.pos={i:k for k,i in enumerate(o)};s.parole=[s.inv[i] for i in o]
    def scrivi(s,testi):
        r=[]
        for e in s.t.encode_batch(testi):
            b=bytearray()
            for i in e.ids:
                k=s.pos[i]
                if k<UNO:b.append(k)
                else:k-=UNO;b+=bytes((UNO+(k>>8),k&255))
            r.append(bytes(b))
        return r
    def tabella(s):
        """n, poi per ogni voce lunghezza e caratteri a un byte (€=1, √=2)."""
        o=bytearray(struct.pack('>H',len(s.parole)))
        for p in s.parole:
            b=p.replace('€','\x01').replace('√','\x02').encode('latin-1');o.append(len(b));o+=b
        return bytes(o)
if __name__=='__main__':
    import sys,pickle,time
    t=time.time();V=[json.loads(l) for i,l in enumerate(open(sys.argv[1])) if i%8==1 or i<4000];T=[v[2][:2500].replace('\t',' ') for v in V];random.seed(1);random.shuffle(T)
    T=[''.join(c for c in x if c in '\n€√' or 32<=ord(c)<127 or 160<=ord(c)<256) for x in T]
    c=Codice(T);r=c.scrivi(T[:3000]);print(len(c.parole),sum(map(len,r))/sum(len(x) for x in T[:3000]),time.time()-t,len(c.tabella()))
    s=c.t;c.t=s.to_str();pickle.dump(c.__dict__,open(sys.argv[2],'wb'))
