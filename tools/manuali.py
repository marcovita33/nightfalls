"""Unisce i manuali JSON in un solo file per il telefono. Uso: manuali.py cartella-manuali uscita/manuali.dat"""
import sys,json,glob,struct
def utf(s):
    b=s.encode();assert len(b)<65536 and all(ord(c)<65536 for c in s),s[:40];return struct.pack('>H',len(b))+b
cat={};visti=set()
for f in sorted(glob.glob(sys.argv[1]+'/*.json'),key=lambda f:('/ai-' in f,f)):
    d=json.load(open(f,encoding='utf-8'));c=cat.setdefault(d['id'],{'titolo':d['titolo'],'icona':d['icona'],'schede':[]})
    for s in d['schede']:
        assert s['id'] not in visti,'scheda doppia: '+s['id'];visti.add(s['id']);c['schede'].append(s)
prime=['soccorso','senza-soccorsi','acqua','emergenze','orientarsi','radio','riparare'];ordine=[k for k in prime if k in cat]+[k for k in cat if k not in prime and k!='nokia']+[k for k in('nokia',) if k in cat]
o=[bytes([len(ordine)])]
for k in ordine:
    c=cat[k];o+=[utf(k),utf(c['titolo']),utf(c['icona']),struct.pack('>H',len(c['schede']))]
    for s in c['schede']:
        # «da_verificare» elenca le sezioni non ancora controllate su una fonte; «*» vale per tutta la scheda.
        dv=s.get('da_verificare',[]);assert all(t=='*' or any(t==q[0] for q in s['sezioni']) for t in dv),'sezione inesistente: '+s['id']
        if '*' in dv:s=dict(s,avviso=(s['avviso']+'\n' if s['avviso'] else '')+'Testo non ancora verificato su una fonte.')
        else:s=dict(s,sezioni=[[t+' (da verificare)' if t in dv else t,x] for t,x in s['sezioni']])
        o+=[utf(s['id']),utf(s['titolo']),utf(' '.join(s['parole'])),utf(s['fonte']),utf(s['avviso']),bytes([len(s['sezioni'])])]
        fg=s.get('figure',{});assert all(t in [q[0].replace(' (da verificare)','') for q in s['sezioni']] for t in fg),'figura senza sezione: '+s['id']
        for t,x in s['sezioni']:o+=[utf(t),utf(x),utf(fg.get(t.replace(' (da verificare)',''),''))]
open(sys.argv[2],'wb').write(b''.join(o));print(len(visti),'schede in',len(ordine),'categorie')
