"""Media dei pesi di piu' addestramenti partiti dalla stessa rete: sbaglia meno di ognuno. Uso: media.py lavoro uscita semi..."""
import sys,torch
L=sys.argv[1]+'/';S=[torch.load(f'{L}rete{s}.pt') for s in sys.argv[3:]]
torch.save({k:sum(s[k] for s in S)/len(S) for k in S[0]},L+sys.argv[2])
sys.argv=[sys.argv[0],sys.argv[1]]
from affina import *
m=Rete(len(voc));m.load_state_dict(torch.load(L+'rete.pt' if False else L+'media.pt'));print('media',valuta(m))
