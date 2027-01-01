"""Disegni delle schede e delle guide, larghi 328 punti.  Uso: disegni.py app/res/grafica/fig [nome ...]
Serve Chromium con Playwright per Node. I nodi si disegnano dal percorso della corda: gli incroci si calcolano e «sopra/sotto» e' scritto accanto."""
import sys,os,math,json,subprocess,tempfile
B,L,G,R,V,N='#F1F3E8','#B9FF00','#7F8A62','#FF5A3C','#3C4A12','#000000'
def li(p,c=B,w=16,f='none',x=''):return f'<polyline points="{" ".join(f"{a},{b}" for a,b in p)}" fill="{f}" stroke="{c}" stroke-width="{w}" stroke-linecap="round" stroke-linejoin="round" {x}/>'
def ce(x,y,r,c=B,f=None,w=4):return f'<circle cx="{x}" cy="{y}" r="{r}" fill="{f or c}" stroke="{c}" stroke-width="{w if f else 0}"/>'
def re(x,y,w,h,c=V,rx=4,s='none',sw=0):return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{rx}" fill="{c}" stroke="{s}" stroke-width="{sw}"/>'
def te(x,y,s,c=B,d=22,a='middle'):return f'<text x="{x}" y="{y}" fill="{c}" font-size="{d}" text-anchor="{a}">{s}</text>'
def pa(d,c=B,w=16,f='none',x=''):return f'<path d="{d}" fill="{f}" stroke="{c}" stroke-width="{w}" stroke-linecap="round" stroke-linejoin="round" {x}/>'
def fr(x0,y0,x1,y1,c=L,w=6,k=14):
    a=math.atan2(y1-y0,x1-x0);p=[(x1+k*math.cos(a+s*2.5),y1+k*math.sin(a+s*2.5)) for s in(1,-1)]
    return li([(x0,y0),(x1,y1)],c,w)+li([p[0],(x1,y1),p[1]],c,w)
def arco(d,x,y,a,c=L,w=6,k=14):
    'Curva d con la punta in x,y, diretta secondo l’angolo a in gradi.'
    a=math.radians(a);p=[(x+k*math.cos(a+s*2.5),y+k*math.sin(a+s*2.5)) for s in(1,-1)];return pa(d,c,w)+li([p[0],(x,y),p[1]],c,w)
def terra(y,x0=10,x1=318):return li([(x0,y),(x1,y)],V,6)
def x_(x,y,r=11,c=R):return li([(x-r,y-r),(x+r,y+r)],c,7)+li([(x-r,y+r),(x+r,y-r)],c,7)
def ok(x,y,c=L):return li([(x-11,y),(x-3,y+9),(x+13,y-11)],c,7)
# ---- corde
def curva(p,n=24):
    'Catmull-Rom centripeta sui punti p.'
    q=[p[0]]+list(p)+[p[-1]];o=[]
    for i in range(1,len(q)-2):
        a,b,c,d=q[i-1:i+3]
        for k in range(n):
            t=k/n;o.append(tuple(.5*(2*b[j]+(c[j]-a[j])*t+(2*a[j]-5*b[j]+4*c[j]-d[j])*t*t+(3*b[j]-a[j]-3*c[j]+d[j])*t**3) for j in(0,1)))
    return o+[tuple(map(float,p[-1]))]
def incroci(corde):
    'Tutti gli incroci: (corda, posizione, corda, posizione), in ordine lungo la prima.'
    S=[(r,i,c[i],c[i+1]) for r,c in enumerate(corde) for i in range(len(c)-1)];o=[]
    for m,(r,i,a,b) in enumerate(S):
        for s,j,c,d in S[m+1:]:
            if r==s and j-i<2:continue
            den=(b[0]-a[0])*(d[1]-c[1])-(b[1]-a[1])*(d[0]-c[0])
            if abs(den)<1e-9:continue
            t=((c[0]-a[0])*(d[1]-c[1])-(c[1]-a[1])*(d[0]-c[0]))/den;v=((c[0]-a[0])*(b[1]-a[1])-(c[1]-a[1])*(b[0]-a[0]))/den
            if 0<=t<1 and 0<=v<1:o.append((r,i+t,s,j+v))
    return o
def corda(corde,colori,sopra,w=17):
    """sopra: per ogni corda, una lettera per ogni incrocio nell'ordine in cui lo si percorre: S sopra, s sotto."""
    C=[curva(p) for p in corde];X=incroci(C);passi=sorted([(r,t,k) for k,(r,t,_,_) in enumerate(X)]+[(s,v,k) for k,(_,_,s,v) in enumerate(X)])
    n=0;su={}
    for r in range(len(C)):
        m=[q for q in passi if q[0]==r];assert len(m)==len(sopra[r]),(r,len(m),sopra[r],[tuple(map(int,C[r][int(q[1])])) for q in m])
        for q,l in zip(m,sopra[r]):su.setdefault(q[2],[]).append((r,q[1],l))
    for k,v in su.items():assert {l for _,_,l in v}=={'S','s'},('incrocio incoerente',k,[tuple(map(int,C[r][int(t)])) for r,t,l in v],v)
    o=''
    for c,k in zip(C,colori):o+=li([(round(x,1),round(y,1)) for x,y in c],N,w+8)+li([(round(x,1),round(y,1)) for x,y in c],k,w)
    for v in su.values():
        r,t,_=[q for q in v if q[2]=='S'][0];c=C[r]
        def fetta(m):
            i=j=int(t);d=0
            while i>0 and d<m:d+=math.dist(c[i],c[i-1]);i-=1
            d=0
            while j<len(c)-1 and d<m:d+=math.dist(c[j],c[j+1]);j+=1
            return [(round(x,1),round(y,1)) for x,y in c[i:j+1]]
        o+=li(fetta(w*.85),N,w+8,x='style="stroke-linecap:butt"')+li(fetta(w*1.15),colori[r],w)
    return o
SAVOIA=([(6,96),(70,96),(140,78),(215,46),(262,92),(215,140),(140,118),(78,58),(40,40),(24,80),(34,140),(90,160),(150,150),(205,100),(250,30),(300,18)],)
GASSA=([(150,4),(152,62),(202,112),(170,176),(96,140),(110,78),(182,58),(256,100),(276,186),(180,268),(66,226),(86,176),(122,136),(134,80),(118,36),(150,20),(190,34),(180,86),(162,134),(172,206)],)
PIANO=([(6,66),(80,66),(150,42),(210,52),(228,100),(210,148),(150,158),(80,134),(6,134)],[(322,66),(248,66),(178,86),(112,48),(92,100),(112,152),(178,114),(248,134),(322,134)])
def persona(x,y,s=1,c=B,braccia=((-26,30),(26,30)),t=True):
    'In piedi, vista di fronte; x,y e'' il centro delle spalle; braccia: mani rispetto alle spalle.'
    q=lambda a,b:(x+a*s,y+b*s);w=15*s
    return ce(x,y-26*s,15*s,c)+li([q(-14,4),q(-10,56)],c,w)+li([q(14,4),q(10,56)],c,w)+li([q(0,8),q(0,52)],c,24*s)+li([q(-10,56),q(-13,118)],c,w)+li([q(10,56),q(13,118)],c,w)+''.join(li([q(k,4),q(a,b)],c,13*s) for k,(a,b) in zip((-16,16),braccia))
def sdraiato(col_vicino=B,vicino=((104,118),(96,160),(52,160)),lontano=((104,72),(150,50),(196,60)),gl=((186,84),(300,80)),gv=((186,108),(300,112)),testa=(58,95),cl=B,cg=B):
    return li(gl,cg,20)+li(lontano,cl,15)+li([(106,95),(178,95)],B,46)+li(gv,B,20)+ce(*testa,24)+li(vicino,col_vicino,15)
D={}
def d(nome,h):
    def f(g):D[nome]=(h,g);return g
    return f
@d('fianco1',190)
def _():return sdraiato(L)+te(210,168,'tu sei qui',G)
@d('fianco2',190)
def _():return sdraiato()+li([(104,72),(126,122),(76,124)],N,23)+li([(104,72),(126,122),(76,124)],L,15)
@d('fianco3',190)
def _():return sdraiato(gl=((186,84),(236,40),(262,96)),cg=L)+li([(104,72),(126,122),(76,124)],N,23)+li([(104,72),(126,122),(76,124)],B,15)+arco('M286 50 Q318 100 286 150',286,150,115)
@d('fianco4',190)
def _():return li([(186,82),(306,82)],B,20)+li([(104,82),(178,82)],B,42)+li([(180,92),(226,140),(286,140)],N,29)+li([(180,92),(226,140),(286,140)],L,20)+ce(56,74,24)+li([(104,98),(100,150),(54,158)],B,15)+li([(112,92),(122,126),(66,112)],N,22)+li([(112,92),(122,126),(66,112)],L,14)+arco('M52 38 Q34 30 20 46',20,46,125)
@d('massaggio',200)
def _():return terra(186)+ce(44,160,18)+li([(74,164),(170,164)],B,28)+li([(170,168),(306,174)],B,18)+li([(214,172),(200,110),(176,58)],G,24)+li([(214,172),(262,176)],G,18)+ce(154,28,18,G)+li([(172,62),(122,140)],G,15)+ce(120,142,10,L)+fr(66,70,66,126)+te(66,58,'5-6 cm',L)
@d('laccio',210)
def _():return li([(20,60),(190,100),(310,96)],B,46)+li([(214,84),(240,108)],R,9)+li([(222,106),(236,86)],R,9)+li([(118,54),(104,108)],L,20)+li([(84,40),(150,60)],N,20)+li([(84,40),(150,60)],B,10)+arco('M96 18 Q140 8 166 40',166,40,60,L,5,12)+li([(116,140),(226,140)],B,3)+li([(116,132),(116,148)],B,3)+li([(226,132),(226,148)],B,3)+te(170,170,'5-7 cm',L)+te(270,60,'ferita',R)+te(60,14+150,'più vicino',G,18)+te(60,184,'al corpo',G,18)
@d('soffocamento',200)
def _():
    a=ce(66,48,17,B)+li([(78,76),(112,120)],B,26)+li([(112,122),(98,184)],B,17)+li([(116,122),(122,184)],B,17)+li([(80,80),(60,122)],B,12)+li([(136,56),(98,92)],G,13)+ce(148,30,15,G)+li([(146,56),(150,116)],G,24)+li([(150,116),(150,184)],G,17)+arco('M126 20 Q106 40 104 66',104,66,95,L,5,12)
    b=ce(248,38,16,B)+li([(248,66),(250,118)],B,26)+li([(250,118),(238,184)],B,16)+li([(250,118),(256,184)],B,16)+ce(282,28,15,G)+li([(284,56),(284,118)],G,22)+li([(284,118),(284,184)],G,16)+li([(284,62),(262,104),(236,100)],N,18)+li([(284,62),(262,104),(236,100)],G,12)+ce(234,98,9,L)+fr(206,112,220,80,L,5,11)
    return terra(194)+a+b+te(24,30,'5',L,30)+te(200,30,'5',L,30)
@d('neonato',180)
def _():
    a=li([(26,140),(132,84)],G,20)+ce(34,96,15,B)+li([(54,92),(100,68)],B,26)+li([(104,66),(138,62)],B,11)+li([(104,72),(136,80)],B,11)+fr(78,18,78,48)
    b=ce(196,122,16,B)+li([(222,124),(270,124)],B,28)+li([(274,118),(312,108)],B,11)+li([(274,130),(312,138)],B,11)+li([(222,60),(240,104)],G,11)+li([(256,60),(246,104)],G,11)+fr(290,40,290,80)
    return a+b+te(112,34,'5',L,30)+te(196,60,'5',L,30)+te(80,172,'testa in basso',G,18)+te(250,172,'due pollici',G,18)
@d('gassa',280)
def _():return corda(GASSA,[B],['SssSSsSssSsSSs'],14)
@d('piano',200)
def _():return corda(PIANO,[B,L],['sSssSs','SsSSsS'])
@d('parlato',200)
def _():
    p=re(20,66,288,68,V,6)
    a=lambda q,c:li(q,N,25)+li(q,c,17)
    return te(236,24,'capo',L,20,'start')+te(188,196,'corda lunga',G,20,'start')+li([(152,194),(126,60)],N,25)+p+a([(152,194),(150,150),(124,62)],B)+a([(212,138),(172,62),(166,8)],L)+a([(112,138),(212,62)],B)+li([(124,58),(118,54)],B,17)+''
@d('savoia',180)
def _():return corda(SAVOIA,[B],['SsSsSsSs'])
@d('segnali-terra',150)
def _():return li([(40,24),(80,104),(120,24)],B,20)+li([(208,24),(288,104)],B,20)+li([(288,24),(208,104)],B,20)+te(80,144,'serve aiuto')+te(248,144,'serve un medico')
@d('elicottero',210)
def _():return persona(82,72,braccia=((-40,-44),(40,-44)))+persona(246,72,braccia=((-40,-44),(40,50)),c=G)+te(26,120,'SÌ',L,30)+te(306,40,'NO',R,30)
@d('riparo',190)
def _():return terra(172)+li([(70,170),(70,40)],G,9)+li([(258,170),(258,70)],G,9)+f'<polygon points="70,40 258,70 300,168 30,168" fill="{V}" stroke="{L}" stroke-width="5" stroke-linejoin="round"/>'+f'<polygon points="70,40 30,168 118,168" fill="{N}" stroke="{L}" stroke-width="5" stroke-linejoin="round"/>'+li([(44,162),(104,162)],G,8)+fr(318,40,276,54,B,5)+te(296,26,'vento',B,20)
@d('strato',170)
def _():return ce(48,68,18)+li([(78,76),(180,78)],B,28)+li([(180,80),(296,84)],B,20)+''.join(li([(20+i*22,118+(i%2)*8),(38+i*22,104+(i%3)*6)],L,7)+li([(24+i*22,134),(44+i*22,126)],G,7) for i in range(13))+terra(152)+te(164,28,'foglie e rami, spessi una spanna',B,20)
@d('bastone',200)
def _():return ''.join([re(10,150,308,6,V)])+li([(164,150),(164,40)],B,9)+li([(164,150),(92,176)],G,7)+li([(164,150),(236,176)],G,7)+ce(92,176,9,L)+ce(236,176,9,L)+te(92,140,'2: est',L)+te(240,140,'1: ovest',L)+ce(286,34,18,L,N)+te(60,60,'dopo 15',G,20)+te(60,82,'minuti',G,20)
@d('orologio',200)
def _():
    r=lambda a,l:(164+l*math.sin(math.radians(a)),104-l*math.cos(math.radians(a)))
    return ce(164,104,76,B,N,6)+''.join(li([r(a,64),r(a,70)],B,4) for a in range(30,360,30))+te(164,52,'12',B,20)+li([(164,104),r(120,44)],L,10)+ce(*r(120,112),16,L,N)+li([r(60,-1),r(60,90)],R,5,x='stroke-dasharray="3 10"')+te(286,62,'sud',R,24)+te(70,196,'lancetta delle ore',L,20)+li([r(120,82),r(120,92)],L,5)
@d('polare',200)
def _():
    c=[(40,60),(84,72),(120,86),(156,100),(166,140),(222,132),(224,92)]
    a,b=c[5],c[6];k=lambda t:(b[0]+(b[0]-a[0])*t,b[1]+(b[1]-a[1])*t)
    o=[(24,150),(60,160),(92,166),(124,176),(128,196-6),(172,190),(170,158)];s=(256,22)
    return li(o+[o[3]],G,3)+''.join(ce(x,y,6,B) for x,y in o)+li([o[5],o[6]],L,3)+li([o[6],s],L,3,x='stroke-dasharray="3 9"')+ce(*s,11,L)+te(184,30,'Polare: nord',L,22)+te(60,132,'Grande Carro',G,20)+te(276,110,'5 volte',L,20)
@d('stecca',190)
def _():return li([(20,60),(150,86),(300,74)],B,42)+li([(160,64),(176,102)],R,6,x='stroke-dasharray="4 9"')+li([(26,96),(150,122),(306,108)],G,11)+li([(26,26),(150,52),(306,42)],G,11)+''.join(li([(x,y),(x+4,y+76)],L,9) for x,y in((62,28),(118,42),(214,42),(268,38)))+te(164,166,'legata sopra e sotto, non sulla frattura',B,19)
@d('barella',190)
def _():return li([(14,56),(314,56)],G,12)+li([(14,140),(314,140)],G,12)+f'<rect x="60" y="50" width="98" height="96" rx="8" fill="{V}" stroke="{B}" stroke-width="4"/><rect x="170" y="50" width="98" height="96" rx="8" fill="{V}" stroke="{B}" stroke-width="4"/>'+li([(109,54),(109,142)],B,3,x='stroke-dasharray="2 9"')+li([(219,54),(219,142)],B,3,x='stroke-dasharray="2 9"')+li([(60,56),(158,56)],L,16)+li([(60,140),(158,140)],L,16)+li([(170,56),(268,56)],L,16)+li([(170,140),(268,140)],L,16)+te(164,30,'pali dentro le maniche',L,20)+te(164,180,'due giacche chiuse',B,20)
@d('distillare',230)
def _():return pa('M70 90 L70 190 Q70 204 84 204 L244 204 Q258 204 258 190 L258 90',B,7)+re(76,150,176,48,V,6)+pa('M56 88 Q164 150 272 88',B,7)+li([(164,120),(164,128)],B,16)+pa('M138 140 L142 172 Q164 180 186 172 L190 140',L,5,N)+li([(148,132),(164,124),(180,132)],G,3)+''.join(li([(x,y),(x,y+6)],L,5) for x,y in((164,150),(164,162)))+''.join(pa(f'M{x} 142 q6 -8 0 -16 q-6 -8 0 -14',G,4) for x in(100,228))+te(164,60,'coperchio rovesciato',B,20)+te(40,180,'sale',G,20)+pa('M120 224 q8 -12 0 -16 M164 224 q8 -12 0 -16 M208 224 q8 -12 0 -16',R,6)
@d('spalla',200)
def _():return li([(40,92),(300,92)],G,12)+li([(64,96),(64,186)],G,10)+li([(284,96),(284,186)],G,10)+ce(76,66,17)+li([(106,68),(190,68)],B,28)+li([(190,70),(300,72)],B,18)+li([(116,76),(118,142)],N,24)+li([(116,76),(118,142)],L,14)+re(100,150,38,32,B,5)+li([(118,140),(118,152)],B,4)+fr(160,116,160,160)+te(226,132,'piano,',B,20)+te(226,156,'15-20 minuti',B,20)
@d('tre-lati',190)
def _():return pa('M40 14 Q24 90 52 184 M288 14 Q304 90 276 184',B,6)+ce(164,96,13,R)+re(116,50,96,92,'#B9FF0033',4,L,4)+li([(110,56),(110,136)],B,12)+li([(218,56),(218,136)],B,12)+li([(120,46),(208,46)],B,12)+fr(164,132,164,172,L,5)+te(164,186,'',B)+te(218,178,'aperto sotto',L,18)
@d('secchi',190)
def _():
    s=lambda x,c:pa(f'M{x-44} 60 L{x-32} 160 L{x+32} 160 L{x+44} 60 Z',c,6,V)+pa(f'M{x-44} 58 Q{x} 10 {x+44} 58',c,4)
    return s(84,B)+s(244,L)+pa('M196 62 Q204 84 214 62 Q224 86 236 62 Q248 86 260 62 Q270 84 292 62',L,5)+te(84,120,'pipì')+te(244,120,'feci')+te(244,184,'sacco e segatura',L,20)+te(84,184,'senza sacco',B,20)
def rendi(out,nomi):
    os.makedirs(out,exist_ok=True)
    with tempfile.TemporaryDirectory() as t:
        J=[]
        for n in nomi:
            h,s=D[n];s=s();J.append([n,h]);open(f'{t}/{n}.html','w').write(f'<style>@font-face{{font-family:B;src:url(file://{FONT})}}body{{margin:0;background:#000}}svg{{display:block;font-family:B,sans-serif;font-weight:600}}</style><svg width="328" height="{h}" viewBox="0 0 328 {h}">{s}</svg>')
        open(f'{t}/r.js','w').write(f"""const {{chromium}}=require('playwright');(async()=>{{const b=await chromium.launch();const p=await b.newPage();for(const [n,h] of {json.dumps(J)}){{await p.setViewportSize({{width:328,height:h}});await p.goto('file://{t}/'+n+'.html');await p.evaluate(()=>document.fonts.ready);await p.screenshot({{path:'{t}/'+n+'.png'}})}}await b.close()}})()""")
        subprocess.run(['node',f'{t}/r.js'],check=True)
        from PIL import Image
        for n in nomi:Image.open(f'{t}/{n}.png').convert('RGB').quantize(16,dither=0).save(f'{out}/{n}.png',optimize=True)
FONT=os.environ['FONT'] # BarlowCondensed-SemiBold.ttf
if __name__=='__main__':rendi(sys.argv[1],sys.argv[2:] or list(D))
