"""Esegue menunightfalls.exe in un processore ARM simulato (pip install unicorn pillow) con un finto Symbian intorno:
tocca i tasti, controlla quali applicazioni apre e salva le schermate. Non sostituisce il telefono.
Uso: python3 -I prova.py menunightfalls.exe SYMBIAN CARTELLA_SCHERMATE"""
import os, re, struct, sys
import numpy as np
from PIL import Image
from unicorn import *
from unicorn.arm_const import *

b = open(sys.argv[1], 'rb').read(); S, FOTO = sys.argv[2:4]; os.makedirs(FOTO, exist_ok=True)
w = lambda o: struct.unpack_from('<I', b, o)[0]
AP = S + '/oss.fcl.sf.mw.appsupport/appfw/'; GR = S + '/oss.fcl.sf.os.graphics/'
DEF = {'euser': S + '/oss.fcl.sf.os.kernelhwsrv/kernel/eka/eabi/euseru.def', 'apparc': AP + 'apparchitecture/eabi/APPARCU.DEF',
       'apgrfx': AP + 'apparchitecture/eabi/apgrfxu.def', 'viewcli': AP + 'viewserver/eabi/VIEWCLIU.DEF',
       'ws32': GR + 'windowing/windowserver/eabi/WS322U.DEF', 'fbscli': GR + 'fbs/fontandbitmapserver/eabi/FBSCLI2U.DEF',
       'efsrv': S + '/oss.fcl.sf.os.kernelhwsrv/userlibandfileserver/fileserver/eabi/efsrvu.def',
       'lbs': S + '/oss.fcl.sf.os.lbs/locationmgmt/locationcore/LbsClient/LbsApi/EABI/LbsU.DEF'}
nomi = {d: {int(n): s for s, n in re.findall(r'^\s*(\S+)\s*@\s*(\d+)', open(f, encoding='latin1').read(), re.M)} for d, f in DEF.items() if os.path.exists(f)}
CODICE, DATI, LIB, PILA, MUCCHIO = 0x70000000, 0x400000, 0x60000000, 0x900000, 0xa00000
assert w(28) == 0, 'solo immagini non compresse'
cod = bytearray(b[w(25*4):w(25*4) + w(12*4)]); base = w(19*4); bd = w(20*4)
VERI = bytes(b[w(26*4):w(26*4) + w(13*4)]) if w(13*4) else b''
def ril(posto, buf, inizio):
    if not posto: return 0
    fine = posto + 8 + w(posto); p = posto + 8; n = 0
    while p < fine:
        pag, dim = w(p), w(p+4)
        for i in range(p + 8, p + dim, 2):
            e = struct.unpack_from('<H', b, i)[0]
            if not e: continue
            o = pag + (e & 0xfff); t = e >> 12; v = struct.unpack_from('<I', buf, o)[0]; assert t in (1, 2, 3), t
            struct.pack_into('<I', buf, o, v if t == 2 or (t == 3 and v >= bd) else v - base + CODICE); n += 1
        p += dim
    return n
dat = bytearray(VERI); n = ril(w(28*4), cod, base) + ril(w(29*4), dat, bd)
imp = {}; io = w(27*4); p = io + 4
for _ in range(w(21*4)):
    no, k = w(p), w(p+4); dll = b[io+no:b.index(b'\0', io+no)].decode().split('{')[0]; p += 8
    for i in range(k):
        o = w(p); p += 4; x = struct.unpack_from('<I', cod, o)[0]; a = LIB + 4*len(imp); assert x >> 16 == 0
        imp[a] = nomi[dll][x]; struct.pack_into('<I', cod, o, a)
print(len(imp), 'funzioni importate,', n, 'rilocazioni, dati', len(VERI), 'bss', w(17*4))
struct.pack_into('<I', cod, 12, 0x1234)
if '-v' in sys.argv: print('\n'.join(sorted(imp.values())))
R = [UC_ARM_REG_R0, UC_ARM_REG_R1, UC_ARM_REG_R2, UC_ARM_REG_R3]
PENDE = 0x80000001
class Fine(Exception): pass

class Telefono:
    FUOCO = 1; IDENTITA = ['00', 'e4f19a29', 'Menu Nightfalls']
    def altro(s, n, *r): raise AssertionError('non prevista: ' + n)
    def __init__(s, app, gesti, misura=(360, 640), aperte=(), ora=(21, 47)):
        s.app, s.gesti, s.misura, s.aperte, s.ora = app, list(gesti), misura, set(aperte), ora
        s.h = MUCCHIO; s.segnali = 0; s.aperto = []; s.stati = {}; s.davanti = True; s.coda = []; s.foglio = {}; s.minpila = 1 << 32; s.schermo = None; s.nome = None; s.tic = False; s.gruppi_attivi = 0; s.lista = 0; s.ridisegna = False; s.pila_ok = 0
        u = s.u = Uc(UC_ARCH_ARM, UC_MODE_ARM)
        u.mem_map(CODICE, (len(cod) + 0xfff) & ~0xfff); u.mem_write(CODICE, bytes(cod))
        u.mem_map(DATI, 0x100000); u.mem_write(DATI, bytes(dat)); u.mem_map(PILA - 0x2000, 0x2000); u.mem_map(MUCCHIO, 0x400000)
        u.mem_map(LIB, 0x1000); u.mem_write(LIB, struct.pack('<I', 0xe12fff1e) * 1024)
        u.hook_add(UC_HOOK_CODE, s.chiama, begin=LIB, end=LIB + 0x1000)
    def g(s, a): return struct.unpack('<I', s.u.mem_read(a, 4))[0]
    def m(s, a, *v):
        for i, x in enumerate(v): s.u.mem_write(a + 4*i, struct.pack('<I', x & 0xffffffff))
    def des(s, a, l):
        x = s.g(a); t = x >> 28; n = x & 0xfffffff
        q = {0: a+4, 1: s.g(a+4), 2: s.g(a+8), 3: a+8}[t]
        return bytes(s.u.mem_read(q, n*l)), q, n, t
    def te(s, a): return s.des(a, 2)[0].decode('utf-16le')
    def agg(s, a, dati, l):
        _, q, n, t = s.des(a, l); k = len(dati)//l; assert t in (2, 3) and n + k <= s.g(a+4), 'descrittore pieno'
        s.u.mem_write(q + n*l, dati); s.m(a, t << 28 | n + k)
    def nuovo(s, n): a = s.h; s.h += (n + 15) & ~15; assert s.h < MUCCHIO + 0x400000; return a
    def fatto(s, chi, v=0): s.m(s.stati.pop(chi), v); s.segnali += 1
    def foto(s, nome): Image.fromarray(s.schermo).save(f'{FOTO}/{nome}.png')
    def info(s, a, x):
        uid, nome, *_ = x; s.m(a, uid)
        for o, t in ((4, f'z:\\sys\\bin\\{uid:x}.exe'), (4+520, nome), (4+1040, nome)):
            assert s.g(a+o+4) == 256; s.u.mem_write(a+o+8, t.encode('utf-16le')); s.m(a+o, 3 << 28 | len(t))
    # Il programma aspetta: qui il finto telefono decide che cosa succede dopo.
    def attendi(s):
        while not s.segnali:
            if s.ridisegna and 'rid' in s.stati: s.ridisegna = False; s.fatto('rid'); break
            if s.coda and 'eve' in s.stati: s.fatto('eve'); break
            assert s.gesti, 'finiti i gesti'
            c, *a = s.gesti.pop(0)
            if c == 'giu': s.coda.append(('p', 0, *a))
            elif c == 'su': s.coda.append(('p', 1, *a))
            elif c == 'trascina': s.coda.append(('p', 6, *a))
            elif c == 'tocca': s.coda += [('p', 0, *a), ('p', 1, *a)]
            elif c == 'foto': s.foto(a[0])
            elif c == 'controlla': assert a[0](s), (a[1], s.aperto)
            elif c == 'dietro': s.coda.append((10,))
            elif c == 'davanti': s.coda.append((11,))
            elif c == 'riapri': s.coda.append((1000, 4))
            elif c == 'gira': s.misura = a[0]; s.coda.append((20,))
            elif c == 'tempo':
                if a: s.ora = a[0]
                assert s.tic == ('tim' in s.stati)
                if 'tim' in s.stati: s.tic = False; s.fatto('tim')
            elif c == 'ridisegna': s.ridisegna = True
            elif c == 'chiudi': s.coda.append((1000, 1))
        s.segnali -= 1
    def evento(s, a):
        x = s.coda.pop(0) if s.coda else (0,)
        s.u.mem_write(a, bytes(16+32))
        if x[0] == 'p': s.m(a, 5, 2); s.m(a+16, x[1], 0, x[2], x[3], x[2], x[3])
        else: s.m(a, x[0], 1); s.m(a+16, *(x[1:] or (0,)))
    def chiama(s, u, ind, dim, _):
        r0, r1, r2, r3 = (u.reg_read(x) for x in R); n = imp[ind]; f = 0; sp = u.reg_read(UC_ARM_REG_SP)
        s.minpila = min(s.minpila, sp); assert sp % 8 == 0, ('pila non allineata', n)
        def e(*x): return any(k in n for k in x)
        if e('PositionServer7Connect'): f = s.altro(n, r0, r1, r2, r3)
        elif e('RProcess6Create'): assert (s.te(r1), s.te(r2)) == ('nightfallsgps.exe', 'riquadro'); s.riquadro = True
        elif e('RProcess6Resume'): assert s.riquadro
        elif n == '_ZN4User4ExitEi': raise Fine(r0)
        elif e('HandleException', 'User9Invariant'): raise AssertionError(n)
        elif n == '_ZN12CTrapCleanup3NewEv': f = s.nuovo(16)
        elif e('RFbsSession7Connect'): s.fbs = True
        elif e('CFbsBitmapC1'): v = s.nuovo(16); s.m(v+4, LIB + 4*LIBERA); s.m(r0, v); f = r0
        elif e('RWsSessionC1', 'RWindowGroupC1', 'RWindowC1', 'CWsScreenDeviceC1', 'RApaLsSessionC1', 'TApaTaskListC1'): f = r0
        elif e('CreateContext'): s.m(r1, s.nuovo(64))
        elif e('RWindowGroup9Construct'): assert r1 and r2 == s.FUOCO
        elif e('RWindow9Construct'): assert r2
        elif e('RWindowGroup7SetName'): s.nome = s.te(r1); assert s.nome.split('\0')[:3] == s.IDENTITA, s.nome
        elif e('PointerFilter'): assert (r1, r2) == (4, 0)
        elif e('SizeInPixels'): s.m(r0, *s.misura); f = r0
        elif n == '_ZN5CBasenwEjj': f = s.nuovo(r0 + r1); u.mem_write(f, bytes(r0 + r1))
        elif n == '_ZN5CBasenwEj': f = s.nuovo(r0); u.mem_write(f, bytes(r0))
        elif e('CFbsBitmap6Create'):
            assert s.fbs and r2 == 7, r2; w_, h_ = s.g(r1), s.g(r1+4); s.foglio[r0] = (w_, h_, s.nuovo(w_*h_*2 + 64))
        elif e('ScanLineLength'): assert r1 == 7; f = (r0*2 + 3) & ~3
        elif e('CFbsBitmap11DataAddress'): f = s.foglio[r0][2]; assert s.chiuso
        elif e('CFbsBitmap8LockHeap'): s.chiuso = True
        elif e('CFbsBitmap10UnlockHeap'): s.chiuso = False
        elif e('CWindowGc6BitBlt'):
            assert s.gc and (s.g(r1), s.g(r1+4)) == (0, 0); w_, h_, q = s.foglio[r2]
            x = np.frombuffer(bytes(u.mem_read(q, w_*h_*2)), '<u2').reshape(h_, w_).astype(int)
            s.schermo = np.dstack([(x >> 11)*255//31, (x >> 5 & 63)*255//63, (x & 31)*255//31]).astype('uint8')
        elif e('CWindowGc8Activate'): assert s.dentro; s.gc = True
        elif e('CWindowGc10Deactivate'): s.gc = False
        elif e('BeginRedraw'): s.dentro = True
        elif e('EndRedraw'): assert not s.gc; s.dentro = False
        elif e('RWsSession10EventReady'): assert 'eve' not in s.stati; s.stati['eve'] = r1; s.m(r1, PENDE)
        elif e('RWsSession11RedrawReady'): assert 'rid' not in s.stati; s.stati['rid'] = r1; s.m(r1, PENDE)
        elif e('RWsSession8GetEvent'): s.evento(r1)
        elif e('RTimer5After'): assert 'tim' not in s.stati; s.stati['tim'] = r1; s.m(r1, PENDE); s.tic = True
        elif n == '_ZN4User17WaitForAnyRequestEv': s.attendi()
        elif e('RApaLsSession10GetAllApps'): s.lista = 0
        elif e('RApaLsSession10GetNextApp'):
            if s.lista < len(s.app): s.info(r1, s.app[s.lista]); s.lista += 1
            else: f = -1
        elif e('GetAppCapability'):
            x = next(x for x in s.app if x[0] == r2); s.u.mem_write(s.des(r1, 1)[1], struct.pack('<IIII', 0, 0, len(x) > 2, 0)); s.m(r1, 3 << 28 | 16)
        elif e('RApaLsSession10GetAppInfo'):
            x = [x for x in s.app if x[0] == r2]; f = 0 if x else -1
            if x: s.info(r1, x[0])
        elif e('TApaAppInfoC1'):
            for o in (4, 524, 1044): s.m(r0+o, 3 << 28); s.m(r0+o+4, 256)
            f = r0
        elif e('TApaTaskList7FindApp'): s.cercata = r2; f = r0
        elif e('TApaTask6Exists'): f = s.cercata in s.aperte
        elif e('BringToForeground'): s.aperto.append(('davanti', s.cercata))
        elif n == '_ZN15CApaCommandLine4NewLEv': assert s.pila_ok; f = s.nuovo(64); s.m(f, s.nuovo(16)); s.m(s.g(f)+4, LIB + 4*LIBERA)
        elif e('SetExecutableNameL'): s.da_aprire = int(s.te(r1).split('\\')[-1][:-4], 16)
        elif e('SetCommandL'): assert r1 == 2, r1
        elif e('RApaLsSession8StartApp'): s.aperto.append(('avvia', s.da_aprire))
        elif e('CVwsSessionWrapper4NewL'): assert s.pila_ok; f = s.nuovo(32)
        elif e('CreateActivateViewEvent'): s.aperto.append(('vista', s.g(r1), s.g(r1+4))); assert r2 == s.g(r1+4)
        elif e('MarkCleanupStack') and 'Un' not in n: s.pila_ok = 1
        elif e('UnMarkCleanupStack'): s.pila_ok = 0
        elif n in ('_ZN9TBufBase8C2Ei', '_ZN9TBufBase8C1Ei', '_ZN10TBufBase16C2Ei', '_ZN10TBufBase16C1Ei'): s.m(r0, 3 << 28, r1); f = r0
        elif n in ('_ZN6TDes164ZeroEv', '_ZN5TDes84ZeroEv'): s.m(r0, s.g(r0) & 0xf0000000)
        elif n == '_ZN5TDes85FillZEi': s.m(r0, 3 << 28 | r1); u.mem_write(r0+8, bytes(r1))
        elif n in ('_ZNK6TDesC83PtrEv', '_ZNK7TDesC163PtrEv'): f = s.des(r0, 1)[1]
        elif n == '_ZNK7TDesC164LeftEi': q = s.des(r1, 2); s.m(r0, 1 << 28 | min(r2, q[2]), q[1]); f = r0
        elif n == '_ZN6TDes164CopyERK7TDesC16': x = s.des(r1, 2)[0]; s.m(r0, 3 << 28); s.agg(r0, x, 2)
        elif n == '_ZN10TBufBase16C2ERK7TDesC16i': s.m(r0, 3 << 28, r2); s.agg(r0, s.des(r1, 2)[0], 2); f = r0
        elif n == '_ZN6TDes166AppendERK7TDesC16': s.agg(r0, s.des(r1, 2)[0], 2)
        elif n == '_ZN6TDes166AppendE5TChar': s.agg(r0, struct.pack('<H', r1), 2)
        elif n == '_ZN6TDes169AppendNumEy6TRadix': assert s.g(sp) == 16; s.agg(r0, f'{r2 | r3 << 32:x}'.encode('utf-16le'), 2)
        elif n == '_ZN6TDes1619AppendNumFixedWidthEj6TRadixi': assert r2 == 10; s.agg(r0, f'{r1:0{r3}d}'.encode('utf-16le'), 2)
        elif n == '_ZNK7TDesC167CompareERKS_': x, y = s.te(r0), s.te(r1); f = (x > y) - (x < y)
        elif n == '_ZN5TTime8HomeTimeEv': pass
        elif n == '_ZNK5TTime8DateTimeEv': s.m(r0, 2026, 11, 28, *s.ora, 0, 0); f = r0
        elif n == '_ZN9TDateTimeC1ERKS_' : u.mem_write(r0, bytes(u.mem_read(r1, 28))); f = r0
        elif n in ('_ZNK9TDateTime4HourEv',): f = s.g(r0+12)
        elif n in ('_ZNK9TDateTime6MinuteEv',): f = s.g(r0+16)
        elif n == '_ZN5TRectC1Ev': f = r0
        elif n == '_ZN4User6AllocZEi': f = s.nuovo(r0); u.mem_write(f, bytes(r0))
        elif n == 'memmove': u.mem_write(r0, bytes(u.mem_read(r1, r2))); f = r0
        elif n == 'memclr': u.mem_write(r0, bytes(r1))
        elif n == '_ZN3Mem4CopyEPvPKvi': u.mem_write(r0, bytes(u.mem_read(r1, r2))); f = r0 + r2
        elif n == '_ZN3Mem5FillZEPvi': u.mem_write(r0, bytes(r1))
        elif n == '_ZN5TRectC1ERK6TPointRK5TSize':
            x, y, a, c = s.g(r1), s.g(r1+4), s.g(r2), s.g(r2+4); s.m(r0, x, y, x+a, y+c); f = r0
        elif n == '_ZNK5TRect8ContainsERK6TPoint': f = s.g(r0) <= s.g(r1) < s.g(r0+8) and s.g(r0+4) <= s.g(r1+4) < s.g(r0+12)
        elif n in ('_ZN4TRgbC1Eiii', '_ZN4TRgbC1Ei', '_ZN4TRgbC1Em'): f = r0
        elif e('Close', 'Connect', 'Rendezvous', 'InitProcess', 'SetupThreadHeap', 'CleanupStack', 'CreateLocal', 'SetExtent', 'Invalidate', 'Flush', 'GetRedraw',
               'EnableScreenChange', 'SetBackgroundColor', 'RWindowBase8Activate', 'CWsScreenDevice9Construct', 'User4Free', 'User5After', 'BaseD', 'LineD', 'BitmapD'): pass
        else: f = s.altro(n, r0, r1, r2, r3)
        for x in R[1:]: u.reg_write(x, 0xdeadbeef)
        u.reg_write(UC_ARM_REG_R12, 0xdeadbeef); u.reg_write(R[0], int(f) & 0xffffffff)
    riquadro = chiuso = dentro = gc = fbs = False
    def vai(s):
        u = s.u; info = PILA - 0x100; u.reg_write(UC_ARM_REG_SP, info); u.reg_write(UC_ARM_REG_R4, 0)
        try: u.emu_start(CODICE + w(18*4), 0xfffffffc)
        except Fine as x: assert x.args[0] == 0, x.args; assert not s.gesti, s.gesti; return s
        except UcError: print(hex(u.reg_read(UC_ARM_REG_PC)), hex(u.reg_read(UC_ARM_REG_LR)), [hex(u.reg_read(x)) for x in R]); raise
        raise AssertionError('uscita inattesa')
imp[LIB + 4*len(imp)] = 'LineD0'; LIBERA = len(imp) - 1

NOKIA = [(0x100058C5, 'Messaggi'), (0x101F4CCE, 'Rubrica'), (0x101F857A, 'Fotocamera'), (0x101F4CD5, 'Registro'), (0x101F8599, 'Galleria'),
 (0x102072C3, 'Lettore musicale'), (0x10207A89, 'Radio'), (0x10008D39, 'Web'), (0x20001F63, 'Mappe'), (0x10005901, 'Calendario'), (0x10005903, 'Orologio'),
 (0x10005902, 'Calcolatrice'), (0x10005907, 'Note'), (0x101F4668, 'Convertitore'), (0x101F84EB, 'Gestione file'), (0x100058CA, 'Registratore'),
 (0x100058EC, 'Impostazioni'), (0x100058F8, 'Profili'), (0x10005A32, 'Temi'), (0x10005951, 'Bluetooth'), (0x102068E2, 'USB'), (0x101F4CD2, 'Gestione applicazioni'),
 (0x101F6DE5, 'Gestione dispositivo'), (0x10005234, 'Guida'), (0x101F85A2, 'Punti di riferimento'), (0x101F8681, 'RealPlayer'),
 (0xE4F19A27, 'Nightfalls GPS'), (0xE4F19A29, 'Menu Nightfalls'), (0xA0001111, 'Nightfalls'), (0xA0001112, 'WhatsApp'), (0xA0001113, 'Opera Mini'), (0xA0001114, 'Ovi Store'),
 (0xA0001115, 'Bounce'), (0xA0001116, 'Zürich Città «Ωmega» con un nome davvero lunghissimo'), (0x10009999, 'Servizio nascosto', True)]
if __name__ == '__main__':
    ultimo = lambda *x: ('controlla', lambda s: s.aperto and s.aperto[-1] == x, x)
    niente = lambda k: ('controlla', lambda s: len(s.aperto) == k, k)
    t = Telefono(NOKIA, aperte=[0x101F4CCE], gesti=[
        ('foto', '1-casa'), ('tocca', 180, 90), ultimo('avvia', 0xE4F19A27), ('tocca', 90, 180), ultimo('vista', 0x100058B3, 0x10282D81),
        ('tocca', 270, 180), ultimo('avvia', 0x100058C5), ('tocca', 90, 270), ultimo('davanti', 0x101F4CCE), ('tocca', 270, 270), ultimo('avvia', 0x101F857A), niente(5),
        ('giu', 90, 360), ('foto', '2-premuto'), ('trascina', 90, 420), ('su', 90, 420), niente(5),
        ('tocca', 90, 360), ('foto', '3-comunica'), ('tocca', 180, 85), niente(6), ('dietro',), ('tempo',), ('davanti',), ('foto', '3b-ritorno'), ('tocca', 180, 610), ('foto', '4-indietro'),
        ('tocca', 270, 500), ('foto', '5-impostazioni'), ('riapri',), ('tocca', 90, 500), ('foto', '6-strumenti'),
        ('giu', 100, 400), ('trascina', 100, 395), ('trascina', 100, 300), ('foto', '7-scorri'), ('trascina', 100, -900), ('su', 100, -900), ('foto', '8-fondo'), niente(6), ('tocca', 180, 610),
        ('tocca', 90, 590), ('foto', '9-altre'), ('tocca', 180, 610), ('tocca', 270, 590), ('foto', '10-tutte'), ('tempo', (21, 48)), ('foto', '11-ora'), ('ridisegna',),
        ('tocca', 180, 610), ('gira', (640, 360)), ('foto', '12-girato'), ('tocca', 500, 220), ('foto', '13-girato-elenco'), ('chiudi',)]).vai()
    print('aperte:', [(a, *map(hex, x)) for a, *x in t.aperto], 'pila usata', PILA - 0x100 - t.minpila)
    v = Telefono([], gesti=[('tocca', 180, 90), ('foto', '14-non-si-apre'), niente(0), ('tocca', 180, 90), ('tocca', 90, 590), ('foto', '15-vuoto'), ('tocca', 90, 85), ('chiudi',)]).vai()
    tante = [(0xB0000000 + i, f'Gioco {i:03d}') for i in range(400)]
    Telefono(tante, gesti=[('tocca', 90, 590), ('giu', 100, 400), ('trascina', 100, -99999), ('su', 100, -99999), ('foto', '16-tante'), ('tocca', 100, 540), ultimo('avvia', 0xB00000F9), ('chiudi',)]).vai()
    print('PASS')
