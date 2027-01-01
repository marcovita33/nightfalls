"""Crea i disegni e la descrizione del tema Nightfalls.
Uso: crea.py HAZE USCITA NOKIA.skn AknsConstants.hrh
  HAZE   cartella con haze.zip aperto (SymbianSource, oss.FCL.sf.mw.uiresources, Eclipse Public License 1.0)
  NOKIA.skn  il tema di fabbrica pubblicato, compilato: dice quali voci il telefono ha gia'
Il telefono somma le voci del tema a quelle di fabbrica in una memoria fissa e non controlla se ci stanno
(CAknsSrvChunkMaintainer::AdjustAreaAllocatedSize). Percio' qui si sostituiscono solo voci che esistono gia', e solo
quelle che stanno sotto o intorno al testo: i segni piccoli restano quelli di Nokia. Di nuovo ci sono solo le icone.
Sfondi, cornici e icone delle applicazioni sono nostri. Gli altri segni piccoli vengono dal tema libero Haze,
ricolorati: per questo il tema pubblicato porta l'avviso della licenza (LICENZA-HAZE.txt)."""
import os, random, re, sys
from xml.etree import ElementTree as X
from segni import traccia, APP, LAMPIONE

haze, out, nokia, costanti = sys.argv[1:5]
os.makedirs(out, exist_ok=True)
LIME, OLIVA, SCURO, BIANCO = '#b9ff00', '#3f4c12', '#12170a', '#f2f4e8'
UID = '0xE4F19A28'

def svg(nome, corpo, w=88, h=88, tira=False):
    par = 'none' if tira else 'xMidYMid meet'
    open(f'{out}/{nome}', 'w').write(f'<?xml version="1.0" encoding="UTF-8"?>\n<svg xmlns="http://www.w3.org/2000/svg" version="1.1" '
        f'baseProfile="tiny" width="{w}" height="{h}" viewBox="0 0 {w} {h}" preserveAspectRatio="{par}">{corpo}</svg>\n')

# ---- Colori: dal ciano e dal grigio di Haze al nero e verde acido.
RAMPA = [(0,(0,0,0)), (.30,(0x1c,0x24,0x08)), (.56,(0x55,0x74,0x04)), (.78,(0xa2,0xdc,0x10)), (.92,(0xd8,0xf5,0x8a)), (1,(0xf2,0xf4,0xe8))]
def colore(h):
    h = h.lstrip('#')
    if len(h) == 3: h = ''.join(c*2 for c in h)
    r, g, b = (int(h[i:i+2], 16)/255 for i in (0,2,4))
    if r > .55 and r > 1.7*g and r > 1.7*b: return '#%02x%02x%02x' % (255, int(40+110*g), int(20+110*b))  # il rosso resta un avviso
    if g > .45 and g > 1.5*r and g > 1.5*b: return LIME  # verde «rispondi»
    l = .3*r + .59*g + .11*b
    if r > .85 and .4 < g < .8 and b < .4: l = .74  # arancio
    for (a, x), (z, y) in zip(RAMPA, RAMPA[1:]):
        if l <= z:
            t = (l-a)/(z-a)
            return '#%02x%02x%02x' % tuple(round(p+(q-p)*t) for p, q in zip(x, y))
    return '#f2f4e8'
def ricolora(nome):
    t = open(f'{trova(nome)}', encoding='utf-8', errors='replace').read()
    t = re.sub(r'<switch>|</switch>|<foreignObject.*?</foreignObject>|<foreignObject[^>]*/>|<!--.*?-->|<!DOCTYPE.*?>(?=\s*<svg)', '', t, flags=re.S)
    # Attributi che non cambiano il disegno e che il formato del Nokia non prevede.
    t = re.sub(r'\s(contentScriptType|contentStyleType|zoomAndPan|xml:space|xlink:(type|actuate|show)|enable-background|xmlns:xlink)="[^"]*"', '', t)
    if 'mask' not in nome: t = re.sub(r'#[0-9a-fA-F]{6}\b|(?<==")#[0-9a-fA-F]{3}(?=")', lambda m: colore(m[0]), t)
    if 'scroll' in nome and 'handle' in nome: t = re.sub(r'#[0-9a-f]{6}', LIME, t)
    open(f'{out}/{nome}', 'w').write(t)
elenco = {f.lower(): f for f in os.listdir(haze)}
def trova(nome): return f'{haze}/{elenco[nome.lower()]}'

# ---- Cornici ad angoli tagliati. Angolo e lati hanno lo stesso spessore: 10 unita' per lato.
def poli(p, c, o=1): return f'<polygon fill="{c}" fill-opacity="{o}" points="{" ".join(f"{x},{y}" for x, y in p)}"/>'
def rett(x, y, w, h, c, o=1): return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" fill="{c}" fill-opacity="{o}"/>'
def gira(p, k): return [((10-x) if 'r' in k else x, (10-y) if 'b' in k else y) for x, y in p]
def pezzo(nome, parte, bordo, fondo, s=1.4, taglio=6.5):
    d = taglio + s*.6
    if parte in ('tl','tr','bl','br'):
        c = poli(gira([(taglio,0),(10,0),(10,10),(0,10),(0,taglio)], parte), bordo)
        c += poli(gira([(d,s),(10,s),(10,10),(s,10),(s,d)], parte), fondo)
    elif parte == 'center': c = rett(0,0,10,10,fondo)
    else:
        c = rett(0,0,10,10,bordo) + {'t':rett(0,s,10,10-s,fondo),'b':rett(0,0,10,10-s,fondo),'l':rett(s,0,10-s,10,fondo),'r':rett(0,0,10-s,10,fondo)}[parte]
    svg(nome, c, 10, 10, True)
CORNICI = [  # nome del file, bordo, fondo
 (r'^qsn_fr_button_tb_.*pressed', LIME, '#5c7a00'), (r'^qsn_fr_button_tb_.*inactive', '#23290f', '#0a0d04'),
 (r'^qsn_fr_button_tb_.*mode', LIME, SCURO), (r'^qsn_fr_button_tb_', OLIVA, SCURO),
 (r'^qsn_fr_button_.*pressed', LIME, '#5c7a00'), (r'^qsn_fr_button_.*inactive', '#23290f', '#0a0d04'), (r'^qsn_fr_button_', '#6c8a12', '#1a210a'),
 (r'^qsn_fr_function_button_.*pressed', LIME, '#5c7a00'), (r'^qsn_fr_function_button_.*inactive', '#23290f', '#0a0d04'), (r'^qsn_fr_function_button_', '#6c8a12', '#1a210a'),
 (r'^qgn_fr_sctrl_.*pressed', LIME, '#5c7a00'), (r'^qgn_fr_sctrl_', '#6c8a12', '#1a210a'),
 (r'^(s60_2_6_)?qsn_fr_(list|grid)_', LIME, '#33420a'), (r'^(s60_2_6_)?qsn_fr_input_(corner|side|center)', '#6c8a12', '#0a0d04'),
 (r'^qsn_fr_input_char_preview', LIME, '#33420a'), (r'^qsn_fr_popup_(sub_)?(corner|side|center)', LIME, '#0b0f04'),
]
def cornice(nome):
    n = nome[:-4].lower()
    m = re.search(r'_(?:corner_(tl|tr|bl|br)|side_([tblr])|(center))(?:_|$)', n)
    if not m or 'mask' in n or re.search('calc|call|popup_(heading|preview)|input_preview', n): return False
    for r, b, f in CORNICI:
        if re.search(r, n):
            pezzo(nome, m[1] or m[2] or m[3], b, f)
            return True
    return False

# ---- Icone delle applicazioni e delle cartelle.
TESSERA = [(18,4),(70,4),(84,18),(84,70),(70,84),(18,84),(4,70),(4,18)]
def icona(nome, segno):
    if segno == 'lampione':
        c = poli(TESSERA, LIME) + ''.join(f'<path fill="#000000" d="{d}"/>' for d in LAMPIONE)
    else:
        c = poli(TESSERA, '#6c8a12') + poli([(19,7),(69,7),(81,19),(81,69),(69,81),(19,81),(7,69),(7,19)], '#0e1206')
        c += f'<path fill="none" stroke="{LIME}" stroke-width="4.8" stroke-linejoin="round" stroke-linecap="round" d="{traccia(segno, 2.2, 17.6, 17.6)}"/>'
    svg(nome, c)
MENU = [('am_','scarica'),('apps_dcd','stella'),('appshell','app'),('blid','bussola'),('cams','fotocamera'),('cb','segnale'),('dm','telefonino'),('drm','lucchetto'),
 ('fmgr','file'),('folder_apps','app'),('folder_empty','file'),('folder','file'),('games','giochi'),('group_connect','wifi'),('group_apps','app'),('group_extras','stella'),('group_install','scarica'),
 ('group_media','musica'),('group_org','calendario'),('group_tools','chiave'),('home_media','casa'),('hwr','note'),('imageprint','stampa'),('imed','aspetto'),
 ('ir','segnale'),('location','posizione'),('mce','messaggi'),('mupsv','musica'),('search','cerca'),('shortcut','stella'),('simfdn','sim'),('sivc','registratore'),
 ('swupdate','aggiorna'),('trk','chiave'),('url','web'),('video','video'),('wlan','wifi')]

# ---- Sfondi.
def grad(i, x1, y1, x2, y2, fermate):
    return f'<linearGradient id="{i}" gradientUnits="userSpaceOnUse" x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}">' + ''.join(f'<stop offset="{o}" stop-color="{c}"/>' for o, c in fermate) + '</linearGradient>'
def notte(orizzontale=False):
    w, h = (640, 360) if orizzontale else (360, 640)
    b = h - 78                                        # la strada sta sopra i tasti
    c = grad('c',0,0,0,h,[(0,'#000000'),(.55,'#050702'),(1,'#0d1204')]) + f'<rect width="{w}" height="{h}" fill="url(#c)"/>'
    caso = random.Random(7)
    for i in range(34):
        x, y = caso.randrange(w), caso.randrange(int(h*.45))
        c += rett(x, y, 1.6, 1.6, '#cfe08a', .25 + .15*(i % 4))
    k = .62 if orizzontale else 1
    X = lambda v: round((w-360*k) + v*k, 1)
    Y = lambda v: round(b - (562-v)*k, 1)
    top = Y(262)
    c += grad('l',0,top,0,b,[(0,'#8fc400'),(.35,'#4c6803'),(1,'#1a2404')])
    c += f'<polygon fill="url(#l)" points="{X(236)},{top} {X(284)},{top} {X(352)},{b} {X(152)},{b}"/>'
    c += f'<path fill="none" stroke="{LIME}" stroke-width="{round(6*k,1)}" stroke-linecap="butt" d="M{X(92)} {b} L{X(92)} {Y(300)} C{X(92)} {Y(262)} {X(110)} {Y(246)} {X(146)} {Y(246)} L{X(226)} {Y(246)}"/>'
    c += f'<polygon fill="{LIME}" points="{X(222)},{Y(240)} {X(288)},{Y(240)} {X(298)},{Y(256)} {X(222)},{Y(256)}"/>' + rett(X(85), Y(506), round(14*k,1), round(56*k,1), LIME)
    return c + rett(0, b, w, 2.5, LIME)
SPECIALI = {
 'qsn_bg_screen.svg': lambda n: svg(n, grad('c',0,0,0,640,[(0,'#000000'),(.7,'#020301'),(1,'#0d1204')])+'<rect width="360" height="640" fill="url(#c)"/>', 360, 640, True),
 'qsn_bg_screen_idle.svg': lambda n: svg(n, notte(), 360, 640),
}

# ---- La descrizione del tema: quella di Haze, con i nostri nomi e colori.
t = open(f'{haze}/haze.txt','rb').read().decode('utf-16').replace('\r','')
# Voci che nominano un'altra lingua o il salvaschermo di Haze non servono.
righe, fatti, conta, saltate = [], set(), dict(nostri=0, haze=0), 0
def disegno(f):
    n = f.lower()
    if n in fatti: return
    fatti.add(n)
    if n in SPECIALI: SPECIALI[n](n); conta['nostri'] += 1; return
    if cornice(n): conta['nostri'] += 1; return
    m = re.match(r'(?:lay_ah_|s60_2_6_)*qgn_menu_(.*)\.svg', n)
    if m:
        for k, s in MENU:
            if m[1].startswith(k): icona(n, s); conta['nostri'] += 1; return
        print('icona di Haze:', n)
    ricolora(n); conta['haze'] += 1

NUMERO = {n: int(v, 0) for n, v in re.findall(r'EAknsMinor(\w+)\s*=\s*(0x[0-9a-fA-F]+|\d+)', open(costanti, encoding='latin1').read())}
import prova
DI_FABBRICA = {minore for _, minore in prova.leggi(nokia)[2]}
def serve(iid):
    if iid.startswith('LAY_AH'): return False    # arabo ed ebraico
    n = iid.split('%')[-1]
    if n in ('QsnBgScreen', 'QsnBgScreenIdle'): return True
    return NUMERO.get(n) in DI_FABBRICA and bool(re.match(r'Qsn(Fr|Bg)|QsnCpScroll|QgnFr|QgnMenu|QgnGraf\w*(Bg|Input|Line)', n))

blocco = None
for r in t.split('\n'):
    s = r.strip()
    if s.startswith('//') or not s or s.startswith('\ufeff'): continue
    if s.startswith('APPICON'): blocco = 'app'
    if blocco == 'app':
        if s == 'END': blocco = None
        continue
    # Una voce lunga (FRAME, SCALABLEITEM, BMPANIM) finisce con l'END allineato a sinistra.
    if blocco == 'salta':
        if r.startswith('END'): blocco = None
        continue
    m = re.match(r'(BITMAP|SCALABLEITEM|FRAME|BMPANIM)\s+IID=([\w%]+)', s)
    if m and (m[1] == 'BMPANIM' or not serve(m[2])):
        saltate += 1
        if m[1] != 'BITMAP': blocco = 'salta'
        continue
    if s.startswith(('UID','NAME','AUTHOR','COPYRIGHT','PROTECT')): continue
    if 'RGB=0x' in s: r = re.sub(r'RGB=0x([0-9a-fA-F]{6})', lambda m: 'RGB=0x'+colore(m[1])[1:], r)
    if '.bmp' in s:
        if 'ClockDigital' not in s: continue
        # Sagome delle cifre dell'orologio: in Haze sono rettangoli neri.
        r = re.sub(r'\S+\.bmp', 'sagoma.svg', r); s = r.strip()
        svg('sagoma.svg', rett(0,0,10,10,'#000000'), 10, 10, True); fatti.add('sagoma.svg')
    for f in re.findall(r'([^\s=]+\.svg)', s): disegno(f); r = r.replace(f, f.lower())
    righe.append(r)
    if s.startswith('SKINTYPE'):
        righe += [f'UID {UID}', 'NAME 1 "Nightfalls"', 'AUTHOR "Nightfalls"', 'COPYRIGHT "Nightfalls. Parts from Haze, Nokia, Eclipse Public License 1.0."']
# Una cornice vale solo se ci sono tutti i suoi pezzi: se ne manca uno resta intera quella di Nokia.
presenti = {m[1] for r in righe if (m := re.match(r'BITMAP\s+IID=([\w%]+)', r.strip()))}
tutte, righe, cornice_ = righe, [], None
for r in tutte:
    if r.startswith('FRAME'): cornice_ = []
    if cornice_ is None: righe.append(r); continue
    cornice_.append(r)
    if r.startswith('END'):
        pezzi = [x.strip()[4:] for x in cornice_[1:-1]]
        if set(pezzi) <= presenti: righe += cornice_
        else: print('cornice lasciata a Nokia:', cornice_[0].split('IID=')[1])
        cornice_ = None
for uid, segno in APP.items():
    n = f'app_{segno}.svg'
    if n not in fatti: icona(n, segno); fatti.add(n)
    righe += [f'APPICON UID=0x{uid:08x}', f'\tc16 {n} SOFTMASK', 'END']
open(f'{out}/nightfalls.txt','w',encoding='ascii').write('\n'.join(righe)+'\n')
print(conta, 'saltate', saltate)
