"""Prepara le guide passo per passo.  Uso: guide.py guide.json cartella-res uscita/guide.dat
Controlla che ogni pulsante porti da qualche parte e che ogni passo stia nello schermo 360x640, misurando con i caratteri veri."""
import sys,json,struct
sys.argv+=['']*3
G=json.load(open(sys.argv[1],encoding='utf-8'));RES=sys.argv[2]
ICONE=["gps","mem","man","tool","back","next","home","cerca","cross","acqua","luce","radio","map","tel","wiki",'calc','conv','torcia','sos','sole','tempo','lista','nota']
def utf(s):
    b=s.encode();assert all(ord(c)<256 or c in '’…€' for c in s),s;return struct.pack('>H',len(b))+b
class F:
    def __init__(s,n):
        b=open(f'{RES}/{n}.dat','rb').read();l=struct.unpack('>H',b[:2])[0];q=b[2:2+l].decode();s.w={c:b[3+l+i] for i,c in enumerate(q)}
        for a,z in zip('’…€','\x01\x02\x03'):s.w.setdefault(a,s.w.get(z,s.w['?']))
    def l(s,t):return sum(s.w[c] for c in t)
    def righe(s,t,m):
        n=0;r=''
        for p in t.split():
            q=(r+' '+p).strip()
            if s.l(q)>m and r:n+=1;r=p
            else:r=q
        return n+(r!='')
tit,med=F('titolo'),F('medio');ids={g['id']:{p['id'] for p in g['passi']} for g in G};o=[bytes([len(G)])];male=[]
for g in G:
    o+=[utf(g[k]) for k in('id','titolo','sotto')]+[bytes([ICONE.index(g['icona'])]),utf(g['scheda']),utf(g['fonte']),bytes([len(g['passi'])])]
    if tit.l(g['titolo'])>284:male.append(('titolo',g['id']))
    usati={g['passi'][0]['id']}
    for p in g['passi']:
        dove=g['id']+'#'+p['id'];h=tit.righe(p['t'],328)*40+med.righe(p['d'],328)*33+(74 if p.get('s') else 0)
        if p.get('f'):h+=struct.unpack('>I',open(f"{RES}/fig/{p['f']}.png",'rb').read(24)[20:])[0]+6
        spazio=640-60-12-len(p['p'])*66-10
        if h>spazio:male.append((dove,h,spazio))
        assert 1<=len(p['p'])<=4,dove
        for e,v in p['p']:
            if tit.l(e)>316:male.append((dove,'pulsante',e))
            if v in ids[g['id']]:usati.add(v)
            elif v.split(':')[0] in('scheda','porta') or v in('fine','manuali') or v in ids or '#' in v and v.split('#')[1] in ids[v.split('#')[0]]:pass
            else:male.append((dove,'non esiste',v))
        a=p.get('a',[0,''])
        o+=[utf(p['id']),utf(p['t']),utf(p['d']),struct.pack('>H',p.get('s',0)),utf(p.get('r','')),bytes([p.get('b',0)]),utf(p.get('n','')),struct.pack('>H',a[0]),utf(a[1]),utf(p.get('f','')),bytes([len(p['p'])])]
        for e,v in p['p']:o+=[utf(e),utf(v)]
    for x in ids[g['id']]-usati:
        if not any(v==g['id']+'#'+x for h in G for p in h['passi'] for _,v in p['p']):male.append((g['id'],'irraggiungibile',x))
if male:sys.exit('\n'.join(map(str,male)))
open(sys.argv[3],'wb').write(b''.join(o));print(len(G),'guide,',sum(len(g['passi']) for g in G),'passi')
