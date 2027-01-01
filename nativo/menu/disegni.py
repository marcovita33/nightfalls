"""Prepara disegni.h: caratteri e segni come mappe di trasparenza, e a quale gruppo va ogni applicazione.
Uso: disegni.py CARTELLA_FONT USCITA [riquadro]  con «riquadro» solo cio' che serve ai satelliti   (Barlow, SIL Open Font License: github.com/google/fonts/tree/main/ofl/barlow)"""
import os, sys
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'tema'))
import svgelements as se
from PIL import Image, ImageDraw, ImageFont
from segni import SEGNI, APP, LAMPIONE

font, out = sys.argv[1:3]; RIQUADRO = 'riquadro' in sys.argv
CARATTERI = [chr(c) for c in [*range(32, 127), *range(160, 256)]] + list('ŒœŠšŽž–—‘’“”•…€™')
if RIQUADRO: CARATTERI = [chr(c) for c in range(32, 127)] + ['…']
ALFA, dati = bytearray(), []

def metti(im):
    b = im.getbbox() or (0, 0, 0, 0); im = im.crop(b); o = len(ALFA); ALFA.extend(im.tobytes())
    return o, im.width, im.height, b[0], b[1]
def carattere(file, corpo):
    f = ImageFont.truetype(f'{font}/{file}', corpo); r = []
    for c in CARATTERI:
        im = Image.new('L', (corpo*2, corpo*2)); ImageDraw.Draw(im).text((corpo//2, corpo//4), c, fill=255, font=f)
        o, w, h, x, y = metti(im); r.append((o, w, h, x - corpo//2, y - corpo//4, round(f.getlength(c))))
    return r
NOMI = ['satellite'] if RIQUADRO else sorted(SEGNI)
def lampione(lato):
    """Quello del logo, pieno."""
    K = 6; im = Image.new('L', (lato*K, lato*K)); d = ImageDraw.Draw(im); k = lato*K/72
    for t in LAMPIONE:
        d.polygon([((q.x-8)*k, (q.y-10)*k) for s in se.Path(t) if not isinstance(s, (se.Move, se.Close)) for q in (s.point(i/12) for i in range(13))], fill=255)
    return metti(im.resize((lato, lato), Image.LANCZOS))
def segno(n, lato, spesso):
    if n == 'lampione': return lampione(lato)
    K = 6; k = lato*K/24; im = Image.new('L', (lato*K, lato*K)); d = ImageDraw.Draw(im); s = max(1, round(spesso*K)); r = s/2
    for sub in se.Path(SEGNI[n]).as_subpaths():
        p = []
        for t in se.Path(sub):
            if isinstance(t, se.Move): p.append(t.end); continue
            m = 1 if isinstance(t, (se.Line, se.Close)) else 24
            p += [t.point(i/m) for i in range(1, m+1)]
        p = [(q.x*k, q.y*k) for q in p if q is not None]
        for a, b in zip(p, p[1:]): d.line([a, b], fill=255, width=s)
        for x, y in p: d.ellipse([x-r, y-r, x+r, y+r], fill=255)
    return metti(im.resize((lato, lato), Image.LANCZOS))

FONT = [carattere('Barlow-SemiBold.ttf', c) for c in ((20, 24, 20) if RIQUADRO else (20, 24, 32))]
PICCOLI = [segno(n, 34, 2.6) for n in NOMI]
GRANDI = [segno(n, 46, 3.6) for n in NOMI]

COMUNICA, MEDIA, INTERNET, ORIENTA, STRUMENTI, IMPOSTA, ALTRO = range(7)
GRUPPO = {
 COMUNICA: 'messaggi contatti telefono registro chat email persone segnale fax',
 MEDIA: 'fotocamera galleria musica radio video pellicola tv registratore',
 INTERNET: 'web negozio scarica', ORIENTA: 'mappa posizione bussola lampione',
 STRUMENTI: 'calendario orologio note attivita calcolatrice convertitore file libro documento tabella presentazione aiuto cerca',
 IMPOSTA: 'impostazioni profili aspetto bluetooth usb wifi sim scheda lucchetto aggiorna telefonino info app casa stella',
}
GRUPPO = {s: g for g, v in GRUPPO.items() for s in v.split()}
# Parole nel nome, per le applicazioni senza un identificatore noto (quasi tutte quelle in Java). Vale la prima che si trova.
PAROLE = [('nightfalls','lampione',ORIENTA),('blackout','lampione',ORIENTA),('whatsapp','chat',COMUNICA),('facebook','persone',COMUNICA),('messenger','chat',COMUNICA),
 ('chat','chat',COMUNICA),('skype','telefono',COMUNICA),('nimbuzz','chat',COMUNICA),('mail','email',COMUNICA),('messagg','messaggi',COMUNICA),('rubrica','contatti',COMUNICA),('contatti','contatti',COMUNICA),
 ('chiamat','telefono',COMUNICA),('registro','registro',COMUNICA),('sms','messaggi',COMUNICA),
 ('youtube','video',MEDIA),('realplayer','video',MEDIA),('video','video',MEDIA),('musica','musica',MEDIA),('music','musica',MEDIA),('lettore','musica',MEDIA),('radio','radio',MEDIA),
 ('foto','fotocamera',MEDIA),('galleria','galleria',MEDIA),('immagin','galleria',MEDIA),('camera','fotocamera',MEDIA),('podcast','radio',MEDIA),('registratore','registratore',MEDIA),
 ('opera','web',INTERNET),('browser','web',INTERNET),('web','web',INTERNET),('internet','web',INTERNET),('store','negozio',INTERNET),('negozio','negozio',INTERNET),('download','scarica',INTERNET),('scarica','scarica',INTERNET),
 ('mapp','mappa',ORIENTA),('maps','mappa',ORIENTA),('gps','posizione',ORIENTA),('posizion','posizione',ORIENTA),('punti di rif','posizione',ORIENTA),('navig','mappa',ORIENTA),('bussola','bussola',ORIENTA),
 ('calcolat','calcolatrice',STRUMENTI),('calendario','calendario',STRUMENTI),('orologio','orologio',STRUMENTI),('note','note',STRUMENTI),('convertit','convertitore',STRUMENTI),
 ('gestione file','file',STRUMENTI),('file','file',STRUMENTI),('dizionario','libro',STRUMENTI),('pdf','documento',STRUMENTI),('reader','documento',STRUMENTI),('office','documento',STRUMENTI),('zip','file',STRUMENTI),('cerca','cerca',STRUMENTI),('ricerca','cerca',STRUMENTI),('guida','aiuto',STRUMENTI),
 ('impostazion','impostazioni',IMPOSTA),('bluetooth','bluetooth',IMPOSTA),('usb','usb',IMPOSTA),('wlan','wifi',IMPOSTA),('wi-fi','wifi',IMPOSTA),('connett','wifi',IMPOSTA),('connession','segnale',IMPOSTA),('profili','profili',IMPOSTA),('temi','aspetto',IMPOSTA),
 ('aggiorna','aggiorna',IMPOSTA),('sim','sim',IMPOSTA),('gest.','app',IMPOSTA),('gestione','app',IMPOSTA),('telefono','telefonino',IMPOSTA),('dispositiv','telefonino',IMPOSTA)]

if RIQUADRO: APP, PAROLE = {}, []
def tab(nome, tipo, righe): return f'static const {tipo} {nome}[] = {{\n' + ',\n'.join('{' + ','.join(map(str, r)) + '}' for r in righe) + '};\n'
i = NOMI.index
with open(out, 'w') as f:
    f.write('// Creato da disegni.py: non modificare a mano.\n')
    f.write(''.join(f'const TInt KS_{n} = {i(n)};\n' for n in NOMI))
    f.write(f'const TInt KCaratteri = {len(CARATTERI)};\nstatic const TUint16 KCodici[] = {{' + ','.join(str(ord(c)) for c in CARATTERI) + '};\n')
    for k, t in enumerate(FONT): f.write(tab(f'KFont{k}', 'TGlifo', t))
    f.write(tab('KPiccoli', 'TGlifo', [(*g, 34) for g in PICCOLI]) + tab('KGrandi', 'TGlifo', [(*g, 46) for g in GRANDI]))
    if not RIQUADRO: f.write(tab('KNote', 'TNota', [(f'0x{u:08x}u', i(s), GRUPPO[s]) for u, s in APP.items()]) + f'const TInt KQuanteNote = {len(APP)};\n')
    if not RIQUADRO: f.write(tab('KParole', 'TParola', [(f'"{p}"', i(s), g) for p, s, g in PAROLE]) + f'const TInt KQuanteParole = {len(PAROLE)};\n')
    f.write('static const TUint8 KAlfa[] = {' + ','.join(map(str, ALFA)) + '};\n')
print(len(ALFA), 'byte di disegni')
