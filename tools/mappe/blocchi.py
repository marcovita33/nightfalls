"""Divide i livelli 1 e 2 in file piccoli, che il telefono scorre in fretta. Uso: blocchi.py cartella-uscita-di-crea cartella-mappe app/res/mappe
Livello 1: blocchi di 8x8 tessere. Livello 2: 16x16. Il livello 0 e l'elenco dei blocchi vanno nel JAR."""
import sys,glob,struct,os,shutil
D,M,R=sys.argv[1:4];os.makedirs(M,exist_ok=True);elenco=[];mas=0
for f in ['1.nfm']+sorted(os.path.basename(x) for x in glob.glob(D+'/2_*.nfm')):
    b=open(f'{D}/{f}','rb').read();liv,x0,y0,w,h=struct.unpack('>B4H',b[4:13]);o=struct.unpack(f'>{w*h+1}I',b[13:13+4*(w*h+1)]);L=8 if liv==1 else 16
    for by in range(h//L):
        for bx in range(w//L):
            t=[b[o[i]:o[i+1]] for i in((by*L+y)*w+bx*L+x for y in range(L) for x in range(L))]
            if not any(t):continue
            p=13+4*(L*L+1);q=[p]
            for a in t:p+=len(a);q.append(p)
            X,Y=(x0//L+bx),(y0//L+by);elenco.append((liv,X,Y));mas=max(mas,p)
            open(f'{M}/{liv}_{X}_{Y}.nfm','wb').write(b'NFM1'+struct.pack('>B4H',liv,X*L,Y*L,L,L)+struct.pack(f'>{len(q)}I',*q)+b''.join(t))
shutil.copy(D+'/luoghi.dat',M);shutil.copy(D+'/0.nfm',R)
open(R+'/blocchi.dat','wb').write(struct.pack('>H',len(elenco))+b''.join(struct.pack('>BHH',*e) for e in elenco));print(len(elenco),'blocchi, il più grande',mas)
