"""Controlla e scrive figure e modelli di «Crea app». Uso: python3 tools/jar/crea.py app/contenuti/crea uscita"""
import sys,os
sys.dont_write_bytecode=True
src,out=sys.argv[1:3];sys.path.insert(0,src);import modelli as M
fig={};nome=None
for r in open(f"{src}/figure.txt",encoding="utf-8"):
    r=r.rstrip("\n")
    if r.startswith("= "):nome=r[2:];assert nome not in fig,nome;fig[nome]=[]
    elif nome and r:fig[nome].append(r)
for k,v in fig.items():
    assert len(v)==12 and all(len(r)==12 for r in v) and set("".join(v))<=set(".0123456789abcdef"),f"figura {k}"
fig={k:"".join(v) for k,v in fig.items()}
def riga(*a):
    a=[str(x).replace("\\","\\\\").replace("\t","\\t").replace("\n","\\n") for x in a];return "\t".join(a)+"\n"
def oggetto(c):
    assert not c["serve"] or c["blocca"]==M.PORTA;return riga("oggetto",c["nome"],fig[c["figura"]],c["muove"],c["veloce"],c["blocca"],c["tocco"],c["punti"],c["colpibile"],c["serve"],c["dice"])
def gioco(g):
    n=[c["nome"] for c in g["cose"]];assert len(set(n))==len(n)<=24;s=riga("NIGHTFALLS-APP",1,"gioco")+riga("nome",g["nome"])+riga("figura",fig[g["figura"]])
    for c in g["cose"]:assert not c["serve"] or c["serve"] in n,c
    s+=riga("regole",g.get("lato",0),g["vite"],g.get("tempo",0),g["scopo"],g.get("quanti",30),g.get("spara",0),g.get("salto",1),1,g["sfondo"],g["inizio"])+"".join(map(oggetto,g["cose"]))
    for l in g["livelli"]:
        r=l.strip("\n").split("\n");w=len(r[0]);assert all(len(x)==w for x in r) and w in(10,20,30,40) and len(r) in(12,24),(g["nome"],[len(x) for x in r])
        t="".join(r);assert t.count("A")==1 and all(x=="." or ord(x)-65<len(n) for x in t),g["nome"];s+=riga("livello",w,len(r),*r)
    return s+"fine\n"
def gestionale(g):
    s=riga("NIGHTFALLS-APP",1,"gestionale")+riga("nome",g["nome"])+riga("figura",fig[g["figura"]])+riga("ordine",g["ordine"]);assert len(g["campi"])<=16 and g["ordine"]//2<len(g["campi"])
    for t,n,e in g["campi"]:
        if t==M.CONTO:
            for p in e.split("|")[0:3:2]:assert not p.startswith("#") or g["campi"][int(p[1:])][0] in(M.NUMERO,M.CONTO),(g["nome"],n)
        if t==M.LEGATO:assert e in [x["nome"] for x in M.GESTIONALI]
        s+=riga("campo",t,n,e)
    return s+"fine\n"
os.makedirs(out,exist_ok=True)
def scrivi(n,s):open(f"{out}/{n}","w",encoding="utf-8",newline="\n").write(s)
scrivi("figure.txt","".join(riga(k,v) for k,v in fig.items()))
scrivi("modelli.txt","".join(riga("modello",t,g["nome"],g["spiega"],g["parole"],fig[g["figura"]])+f(g) for t,l,f in(("gestionale",M.GESTIONALI,gestionale),("gioco",M.GIOCHI,gioco)) for g in l))
scrivi("oggetti.txt","".join(map(oggetto,M.PRONTI)))
print(len(fig),"figure,",len(M.GESTIONALI),"gestionali e",len(M.GIOCHI),"giochi da cui partire")
