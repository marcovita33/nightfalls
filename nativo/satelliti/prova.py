"""Esegue nightfallsgps.exe in un processore ARM simulato (pip install unicorn) con un finto Symbian intorno.
Controlla avvio, importazioni, apertura di Nightfalls, formato di satelliti.txt e comandi della radio. Non sostituisce il telefono.
Uso: python3 -I prova.py nightfallsgps.exe SYMBIAN"""
import re, struct, sys
from unicorn import *
from unicorn.arm_const import *

b = open(sys.argv[1], 'rb').read(); S = sys.argv[2]
w = lambda o: struct.unpack_from('<I', b, o)[0]
A = S + '/oss.fcl.sf.mw.appsupport/appfw/apparchitecture/eabi/'; K = S + '/oss.fcl.sf.os.kernelhwsrv/'
DEF = {'euser': K + 'kernel/eka/eabi/euseru.def', 'efsrv': K + 'userlibandfileserver/fileserver/eabi/efsrvu.def',
       'lbs': S + '/oss.fcl.sf.os.lbs/locationmgmt/locationcore/LbsClient/LbsApi/EABI/LbsU.DEF',
       'apparc': A + 'APPARCU.DEF', 'apgrfx': A + 'apgrfxu.def',
       'ws32': S + '/oss.fcl.sf.os.graphics/windowing/windowserver/eabi/WS322U.DEF', 'fbscli': S + '/oss.fcl.sf.os.graphics/fbs/fontandbitmapserver/eabi/FBSCLI2U.DEF'}
nomi = {d: {int(n): s for s, n in re.findall(r'^\s*(\S+)\s*@\s*(\d+)', open(f, encoding='latin1').read(), re.M)} for d, f in DEF.items()}
CODICE, DATI, LIB, PILA, MUCCHIO = 0x70000000, 0x400000, 0x60000000, 0x500000, 0x800000
assert w(28) == 0, 'solo immagini non compresse'
cod = bytearray(b[w(25*4):w(25*4) + w(12*4)]); base = w(19*4); bd = w(20*4)
# Rilocazioni come fa il caricatore.
r = w(28*4); fine = r + 8 + w(r); p = r + 8; n = 0
while p < fine:
    pag, dim = w(p), w(p+4)
    for i in range(p + 8, p + dim, 2):
        e = struct.unpack_from('<H', b, i)[0]
        if not e: continue
        o = pag + (e & 0xfff); t = e >> 12; v = struct.unpack_from('<I', cod, o)[0]
        assert t in (1, 2, 3), t
        dati = t == 2 or (t == 3 and v >= bd)
        struct.pack_into('<I', cod, o, v if dati else v - base + CODICE); n += 1
    p += dim
assert n == w(r+4), (n, w(r+4))
imp = {}; io = w(27*4); p = io + 4
for _ in range(w(21*4)):
    no, k = w(p), w(p+4); dll = b[io+no:b.index(b'\0', io+no)].decode().split('{')[0]; p += 8
    for i in range(k):
        o = w(p); p += 4; x = struct.unpack_from('<I', cod, o)[0]; a = LIB + 4*len(imp)
        assert x >> 16 == 0
        imp[a] = nomi[dll][x]; struct.pack_into('<I', cod, o, a)
print(len(imp), 'funzioni importate,', n, 'rilocazioni')
struct.pack_into('<I', cod, 12, 0x1234)
# Radio_Utility.dll si carica a richiesta: le sue funzioni finte stanno in fondo alla pagina LIB.
EVENTO, RADIO = LIB + 0x7fc, LIB + 0x800
assert EVENTO not in imp
imp[EVENTO] = 'evento'
NR = {int(n): x for x, n in re.findall(r'^\s*(\S+)\s*@\s*(\d+)', open(S + '/oss.fcl.sf.mw.mmmw/mmserv/radioutility/radio_utility/EABI/Radio_UtilityU.DEF', encoding='latin1').read(), re.M)}
for n, x in NR.items(): imp[RADIO + 4*n] = 'RADIO' + x
STAZIONI = {89700000: ('RADIO UNO', 80), 94100000: ('\u00c8;Noi', 40), 101500000: ('', 10)}

R = [UC_ARM_REG_R0, UC_ARM_REG_R1, UC_ARM_REG_R2, UC_ARM_REG_R3]
class Fine(Exception): pass

class Telefono:
    def __init__(s, app_pronta=0, seconda=False, errore_gps=0, modo='', libreria=True, auricolari=0):
        s.modo = modo; s.libreria = libreria; s.auricolari = auricolari; s.eventi = []; s.fermo = False; s.freq = 0; s.suona = False; s.volume = None; s.figli = []; s.figlio_vivo = lambda t: True; s.cancellati = []; s.comando = lambda t: None
        s.t = 0; s.file = {}; s.cart = {'E:\\Nightfalls\\'}; s.pend = {}; s.segnali = 0; s.aperta = None; s.storia = []
        s.giri_elenco = app_pronta; s.seconda = seconda; s.errore_gps = errore_gps; s.gps = 0; s.app = 0; s.minpila = 1 << 32; s.riquadro = False
        s.h = MUCCHIO; s.fissata = None; s.richiesta = lambda t: None
        u = s.u = Uc(UC_ARCH_ARM, UC_MODE_ARM)
        u.mem_map(CODICE, 0x20000); u.mem_write(CODICE, bytes(cod))
        u.mem_map(DATI, 0x20000); u.mem_map(PILA - 0x2000, 0x2000); u.mem_map(MUCCHIO, 0x100000)
        u.mem_map(LIB, 0x1000); u.mem_write(LIB, struct.pack('<I', 0xe12fff1e) * 1024)
        u.hook_add(UC_HOOK_CODE, s.chiama, begin=LIB, end=LIB + 0x1000)
    def g(s, a): return struct.unpack('<I', s.u.mem_read(a, 4))[0]
    def m(s, a, v): s.u.mem_write(a, struct.pack('<I', v & 0xffffffff))
    # Descrittori: tipo nei 4 bit alti della lunghezza.
    def des(s, a, l):
        x = s.g(a); t = x >> 28; n = x & 0xfffffff
        q = {0: a+4, 1: s.g(a+4), 2: s.g(a+8), 3: a+8}[t]
        return bytes(s.u.mem_read(q, n*l)), q, n, t
    def te(s, a): return s.des(a, 2)[0].decode('utf-16le')
    def agg(s, a, dati, l):
        _, q, n, t = s.des(a, l); k = len(dati)//l; assert t in (2, 3) and n + k <= s.g(a+4), 'descrittore pieno'
        s.u.mem_write(q + n*l, dati); s.m(a, t << 28 | n + k)
    def nuovo(s, n): a = s.h; s.h += (n + 15) & ~15; return a
    def attendi(s, stati):
        while True:
            if s.segnali and any(s.g(x) != 0x80000001 for x in stati): s.segnali -= 1; return
            assert s.pend, 'attesa infinita'
            x = min(s.pend, key=lambda k: s.pend[k][0]); q, v = s.pend.pop(x); s.t = max(s.t, q)
            if s.t > s.limite: raise Fine
            s.m(x, v); s.segnali += 1
    def chiama(s, u, ind, dim, _):
        r0, r1, r2, r3 = (u.reg_read(x) for x in R); n = imp[ind]; f = 0; sp = u.reg_read(UC_ARM_REG_SP)
        s.minpila = min(s.minpila, sp); assert sp % 8 == 0, ('pila non allineata', n)
        def e(*x): return any(k in n for k in x)
        if n == '_ZN4User4ExitEi': raise Fine(r0)
        elif e('HandleException', 'User9Invariant'): raise AssertionError(n)
        elif n == '_ZN12CTrapCleanup3NewEv': f = s.nuovo(16)
        elif n == '_ZN15CApaCommandLine4NewLEv': f = s.nuovo(64)
        elif e('SetExecutableNameL'): s.app = s.te(r1)
        elif e('SetCommandL'): assert r1 == 2, r1  # EApaCommandRun
        elif e('RApaLsSession8StartApp'): s.aperta = (s.app, s.t)
        elif e('RApaLsSession10GetAllApps'):
            s.giri_elenco -= 1; f = 0 if s.giri_elenco < 0 else -1; s.i = 0
        elif e('RApaLsSession10GetNextApp'):
            L = [('Calcolatrice', 'z:\\sys\\bin\\calc.exe'), ('Nightfalls GPS', 'e:\\sys\\bin\\nightfallsgps.exe'), ('Nightfalls', 'e:\\private\\x\\[a].fakeapp')]
            if s.i < len(L):
                c, p = L[s.i]; s.i += 1; s.m(r1, s.i)
                for o, x in ((4, p), (4+520, c), (4+1040, c)):
                    assert s.g(r1+o+4) == 256; s.u.mem_write(r1+o+8, x.encode('utf-16le')); s.m(r1+o, 3 << 28 | len(x))
            else: f = -1
        elif e('TApaAppInfoC1'):
            for o in (4, 524, 1044): s.m(r0+o, 3 << 28); s.m(r0+o+4, 256)
            f = r0
        elif n in ('_ZN9TBufBase8C2Ei', '_ZN9TBufBase8C1Ei'): s.m(r0, 3 << 28); s.m(r0+4, r1); f = r0
        elif n == '_ZN6TDes164ZeroEv': s.m(r0, s.g(r0) & 0xf0000000)
        elif n in ('_ZNK6TDesC83AtCEi', '_ZNK7TDesC163AtCEi'):
            l = 1 if 'TDesC8' in n else 2; x, q, _, _ = s.des(r0, l); assert r1*l < len(x); f = q + r1*l
        elif n == '_ZN10TBufBase16C2Ei': s.m(r0, 3 << 28); s.m(r0+4, r1); f = r0
        elif n == '_ZN9TBufBase8C2ERK6TDesC8i':
            s.m(r0, 3 << 28); s.m(r0+4, r2); s.agg(r0, s.des(r1, 1)[0], 1); f = r0
        elif n == '_ZN6TDes164CopyERK7TDesC16': x = s.des(r1, 2)[0]; s.m(r0, 3 << 28); s.agg(r0, x, 2)
        elif n == '_ZN6TDes166AppendERK7TDesC16': s.agg(r0, s.des(r1, 2)[0], 2)
        elif n == '_ZN5TDes86AppendE5TChar': s.agg(r0, bytes([r1]), 1)
        elif n == '_ZN5TDes89AppendNumEx':
            v = r2 | r3 << 32; v -= (v >> 63) << 64; s.agg(r0, str(v).encode(), 1)
        elif n == '_ZN5TDes810AppendFillE5TChari': s.agg(r0, bytes([r1])*r2, 1)
        elif n == '_ZNK7TDesC167CompareERKS_': x, y = s.te(r0), s.te(r1); f = (x > y) - (x < y)
        elif n == '_ZNK4TUideqERKS_': f = s.g(r0) == s.g(r1)
        elif e('RMutex12CreateGlobal'): f = -11 if s.seconda else 0
        elif n == '_ZN4User5AfterE27TTimeIntervalMicroSeconds32': s.t += r1 if r0 == 0 else r0
        elif e('RTimer5After'): s.m(r1, 0x80000001); s.pend[r1] = (s.t + r2, 0)
        elif e('NotifyPositionUpdate'):
            s.info = r1; s.m(r2, 0x80000001); s.gps += 1
            ok = s.fissata is not None and s.t >= s.fissata
            s.pend[r2] = (s.t + 10**6, 0 if ok else s.PARZIALE)
        elif e('CancelRequest'):
            for x in list(s.pend):
                if s.pend[x][1] in (0, s.PARZIALE) and s.info and x == s.att: del s.pend[x]; s.m(x, -3); s.segnali += 1
        elif n == '_ZN4User14WaitForRequestER14TRequestStatus': s.attendi([r0])
        elif n == '_ZN4User14WaitForRequestER14TRequestStatusS1_': s.att = r1; s.attendi([r0, r1])
        elif n == '_ZN4User17WaitForAnyRequestEv': assert s.segnali; s.segnali -= 1
        elif n == '_ZNK3RFs3AttERK7TDesC16Rj': f = 0 if s.te(r1) in s.cart else -1
        elif e('MkDirAll'): s.cart.add(s.te(r1))
        elif n == '_ZNK3RFs5EntryERK7TDesC16R6TEntry':
            assert s.te(r1) in ('E:\\Nightfalls\\satelliti.chiedi', 'E:\\Nightfalls\\radio.chiedi'), s.te(r1)
            q = s.richiesta(s.t) if 'satelliti' in s.te(r1) else s.comando(s.t); f = -1 if q is None else 0
            if q is not None: s.u.mem_write(r2 + 8, struct.pack('<Q', q + 1))
        elif e('RFile4Open'):
            s.nome = s.te(r2); f = 0 if s.nome in s.file else -1
            if s.nome.endswith('radio.chiedi'): f = -1 if s.comando(s.t) is None else 0
        elif e('RFile6Create'): s.nome = s.te(r2); s.file[s.nome] = b''
        elif e('RFile5Write'):
            assert r1 == 0; s.file[s.nome] = x = s.des(r2, 1)[0]; assert len(x) == (192 if s.modo else 768), len(x); s.storia.append((s.t, x.decode().rstrip()))
        elif n == '_ZN4User17CommandLineLengthEv': f = len(s.modo)
        elif n == '_ZN4User11CommandLineER6TDes16': s.agg(r0, s.modo.encode('utf-16le'), 2)
        elif n == '_ZN3RFs6DeleteERK7TDesC16': s.cancellati.append(s.te(r1)); f = -1
        elif e('RProcess6Create') and s.te(r2) == 'riquadro': assert not s.modo; s.riquadro = s.aperta is None
        elif e('RProcess6Create'): assert (s.te(r1), s.te(r2)) == ('nightfallsgps.exe', 'radio'); s.figli.append(s.t)
        elif e('RProcess6Resume'): pass
        elif e('ExitType'): f = 3 if s.figlio_vivo(s.t) else 0
        elif e('RFile4Read'): x = s.comando(s.t).encode(); s.m(r2, 3 << 28); s.agg(r2, x, 1)
        elif n == '_ZN4User6AllocZEi': f = s.nuovo(r0)
        elif e('CActiveSchedulerC'): f = r0
        elif e('CActiveScheduler7Install'): s.installato = True
        elif e('CPeriodic3New'): f = s.nuovo(64)
        elif n.startswith('_ZN9CPeriodic5Start'):
            # TCallBack passa per valore: puo' stare in r3 e nello stack.
            s.battito = (r2, r3, s.g(sp)); s.eventi.append((s.t + r1, None))
        elif e('CActiveScheduler4Stop'): s.fermo = True
        elif e('CActiveScheduler5Start'): assert s.installato; s.uscita = u.reg_read(UC_ARM_REG_LR); s.prossimo(); return
        elif n == 'evento': s.prossimo(); return
        elif e('RLibrary4Load'): assert s.te(r1) == 'Radio_Utility.dll'; f = 0 if s.libreria else -1
        elif e('RLibrary6Lookup'): assert r1 in NR; f = RADIO + 4*r1
        elif n.startswith('RADIO'): f = s.radio(n[5:], r0, r1, r2, r3)
        elif e('RPositionServer7Connect'): f = s.errore_gps
        elif e('GetNumModules'): s.m(r1, 3)
        elif e('GetModuleInfoByIndex'): s.mod = r1
        elif e('IsAvailable'): f = 1
        elif e('TPositionModuleInfo12Capabilities'): f = [0x10, 0x10, 1][s.mod]
        elif e('DeviceLocation'): f = [2, 1, 1][s.mod]
        elif e('TechnologyType'): f = 1
        elif e('TPositionModuleInfo8ModuleId'): f = 100 + s.mod  # TUid: valore in r0 oppure per indirizzo
        elif e('RPositioner4OpenER15RPositionServer4TUid'): s.scelto = r2
        elif e('SetRequestor'): assert (r1, r2) == (1, 1), (r1, r2); assert s.te(r3) == 'Nightfalls GPS'
        elif e('NumSatellitesInView'): f = 3
        elif e('NumSatellitesUsed'): f = 2
        elif e('GetSatelliteData'): s.m(r2, r1)
        elif e('SatelliteId'): f = [4, 17, 31][s.g(r0)]
        elif e('SignalStrength'): f = [38, 0, 200][s.g(r0)]
        elif e('Elevation'): f = struct.unpack('<I', struct.pack('<f', [45.9, float('nan'), 0.0][s.g(r0)]))[0]
        elif e('Azimuth'): f = struct.unpack('<I', struct.pack('<f', [359.99, 256.5, -3.0][s.g(r0)]))[0]
        elif n.endswith(('C1Ev', 'C1E25TTimeIntervalMicroSecondsS0_S0_i')): f = r0
        elif e('Close', 'Connect', 'Rendezvous', 'InitProcess', 'SetupThreadHeap', 'CleanupStack', 'CreateLocal', 'SetUpdateOptions', 'ClearSatellites', 'RPositioner4Open'): pass
        else: raise AssertionError('non prevista: ' + n)
        for x in R[1:]: u.reg_write(x, 0xdeadbeef)
        u.reg_write(UC_ARM_REG_R12, 0xdeadbeef); u.reg_write(R[0], int(f) & 0xffffffff)
    # Finto pianificatore: chiama nel programma la prossima funzione in attesa e riprende da 'evento'.
    def prossimo(s):
        u = s.u
        if s.fermo: u.reg_write(UC_ARM_REG_PC, s.uscita); return
        x = min(s.eventi, key=lambda e: e[0]); s.eventi.remove(x); s.t = max(s.t, x[0])
        if s.t > s.limite: raise Fine
        if x[1] is None:
            per, fn, arg = s.battito; s.eventi.append((s.t + per, None)); regs = [arg]
        else:
            ogg, posto, *arg = x[1]; fn = s.g(s.g(ogg) + 4*posto); regs = [ogg] + arg
        for k, v in zip(R, regs + [0xdeadbeef]*3): u.reg_write(k, v & 0xffffffff)
        u.reg_write(UC_ARM_REG_LR, EVENTO); u.reg_write(UC_ARM_REG_PC, fn)
    def dopo(s, sec, *x): s.eventi.append((s.t + int(sec * 10**6), x))
    def radio(s, n, r0, r1, r2, r3):
        n = n.split('Utility', 1)[1]
        if n.startswith('4NewL'): assert r0 == 1; return 0x111
        if n.startswith('20RadioFmTuner'): assert r0 == 0x111; s.otun = r1; return 0x222
        if n.startswith('19RadioPlayer'): assert r0 == 0x111; s.oplay = r1; return 0x333
        if n.startswith('16RadioRds'): assert r0 == 0x111; return 0x444
        if n.startswith('19RequestTuner'): assert r0 == 0x222; s.dopo(.5, s.otun, 0, 0 if s.t >= s.auricolari else -12056); return 0
        if n.startswith('17GetFrequencyRange'): s.m(r1, 1); s.m(r2, 87500000); s.m(r3, 108000000); return 0
        if n.startswith('20GetMaxSignal'): s.m(r1, 60); return 0
        if n.startswith('12GetMaxVolume'): assert r0 == 0x333; s.m(r1, 10); return 0
        if n.startswith('10SetSquelch'): assert r1 == 1; return 0
        if n.startswith('15GetCapab'): s.m(r1, 1); s.m(r1+4, 2); s.m(r1+8, 0); s.m(r1+12, 0); return 0
        if n.startswith('12SetFrequency'): assert r0 == 0x222; s.freq = r1; s.dopo(.1, s.otun, 2, 0); return 0
        if n.startswith('11StationSeek'):
            assert r1 == 1; su = [f for f in sorted(STAZIONI) if f > s.freq]; s.freq = (su or sorted(STAZIONI))[0]; s.dopo(1.5, s.otun, 3, 0, s.freq); return 0
        if n.startswith('4Play'): assert r0 == 0x333; s.dopo(.1, s.oplay, 0, 1, 0); return 0
        if n.startswith('9SetVolume'): s.volume = r1; return 0
        if n.startswith('17GetSignal'): s.m(r1, STAZIONI.get(s.freq, ('', 0))[1] * 60 // 100); return 0
        if n.startswith('19GetProgrammeS'): assert r0 == 0x444; s.m(r1, 3 << 28); s.agg(r1, STAZIONI.get(s.freq, ('', 0))[0][:8].encode('utf-16le'), 2); return 0
        raise AssertionError('radio non prevista: ' + n)
    PARZIALE = None
    def vai(s, secondi):
        s.limite = secondi * 10**6; sp = PILA - 0x100
        s.u.reg_write(UC_ARM_REG_SP, sp); s.u.reg_write(UC_ARM_REG_R4, 0); s.err = None
        try: s.u.emu_start(CODICE + w(18*4), 0xfffffffc)
        except Fine as e: s.err = e
        return s

lc = open(S + '/oss.fcl.sf.os.lbs/locationmgmt/locationcore/LbsClient/LbsApi/inc/LbsErrors.h', encoding='latin1').read()
Telefono.PARZIALE = int(re.search(r'KPositionPartialUpdate\s*=\s*(-?\d+)', lc).group(1))

RISP = 'E:\\Nightfalls\\satelliti.txt'
def controlla(nome, ok, altro=''):
    print('ok ' if ok else 'NO ', nome, altro); global male; male += not ok
male = 0
s = 10**6

# 1. Telefono appena acceso (elenco pronto dopo 3 s); Java chiede il GPS dal secondo 20 al 100; posizione al secondo 60.
t = Telefono(app_pronta=3); t.fissata = 60*s; t.richiesta = lambda x: 5 if 20*s <= x < 100*s else None; t.vai(140)
st = [(x//s, r.split(';')) for x, r in t.storia]
controlla('apre Nightfalls da solo', t.aperta and t.aperta[0].endswith('.fakeapp'), t.aperta)
controlla('accende il riquadro dei satelliti', t.riquadro)
controlla('GPS spento prima della richiesta', all(r[2] == '0' for x, r in st if x < 20))
cerca = [r for x, r in st if 24 <= x < 58]
controlla('satelliti mostrati prima della posizione', len(cerca) > 25 and all(r[2] == '1' for r in cerca), ';'.join(cerca[-1]))
controlla('valori dei satelliti', all(r[4:7] == ['4,45,359,38', '17,-1,256,0', '31,0,-1,99'] for r in cerca[3:]))
controlla('posizione trovata', all(r[2] == '2' for x, r in st if 64 <= x < 98))
controlla('spento quando Java smette', st[-1][1][2] == '0' and st[-1][0] <= 103, st[-1])
controlla('riga chiusa dallo stesso numero', all(r[1] == r[-1] for _, r in st))
controlla('una riga al secondo', all(b - a <= 1 for (a, _), (b, _) in zip([x for x in st if 22 <= x[0] < 99], [x for x in st if 22 <= x[0] < 99][1:])))
controlla('nessun segnale perso o avanzato', t.segnali == 0 and not t.err.args, t.segnali)
controlla('sceglie il GPS interno autonomo', t.u.mem_read(t.scelto, 4) is not None if t.scelto > DATI else t.scelto == 101, hex(t.scelto))
print('    stack usato', PILA - 0x100 - t.minpila, 'byte su 8192')
# 2. Seconda copia: riapre l'app ed esce.
t = Telefono(seconda=True).vai(50); controlla('seconda copia: apre ed esce', t.aperta and t.err.args == (0,) and not t.storia)
# 3. Permesso negato.
t = Telefono(errore_gps=-46); t.richiesta = lambda x: 5; t.vai(30); controlla('errore riferito a Java', t.storia[-1][1].split(';')[2] == '-46', t.storia[-1][1])
# 4. Richiesta mai rinnovata: scade dopo 25 minuti; poi sei ore di riposo e si chiude.
t = Telefono(); t.richiesta = lambda x: 5; t.vai(8*3600); st = [(x//s, r.split(';')) for x, r in t.storia]
controlla('richiesta vecchia scade', 1495 <= st[-1][0] <= 1510 and st[-1][1][2] == '0', st[-1][0])
controlla('si chiude dopo sei ore di riposo', t.err.args == (0,) and 6.4 < t.t/s/3600 < 6.5, t.t/s/3600)
controlla('la radio non parte da sola', not t.figli and t.cancellati == ['E:\\Nightfalls\\radio.chiedi'], t.cancellati)
# 5. Il processo della radio parte una volta sola per richiesta, anche se si chiude male, e riparte con una nuova.
t = Telefono(); t.figlio_vivo = lambda x: x < 20*s or 41*s < x < 45*s; t.comando = lambda x: None if x < 10*s else 1 if x < 40*s else 2
t.vai(60); controlla('avvio della radio', [x // s for x in t.figli] == [10, 40], [x // s for x in t.figli])
# 6. Radio: auricolari collegati dopo 4 s, ricerca di tutte le stazioni, ascolto, volume, spegnimento.
def giro(t, limite): t.vai(limite); return [(x/s, r.split(';')) for x, r in t.storia]
def com(x):
    for da, c in ((40, None), (30, '6;3;50;6;'), (25, '5;2;94100000;5;'), (20, '4;1;101500000;4;'), (15, '3;1;94100000;3;'), (12, '2;1;89700000;9;'), (10.5, '2;1;89700000;2;'), (0, '1;1;87500000;1;')):
        if x >= da*s: return c
t = Telefono(modo='radio', auricolari=4*s); t.comando = com; st = giro(t, 60)
fatti = {}
for x, r in st: fatti.setdefault(int(r[4]), (x, r))
controlla('radio: riga intera', all(len(r) == 13 and r[0] == 'NFR1' and r[1] == r[12] for _, r in st), ';'.join(st[-1][1]))
controlla('radio: segnala gli auricolari mancanti', any(r[2] == '-12056' for x, r in st if x < 4))
controlla('radio: giro della banda', [fatti[i][1][6] for i in (1, 2, 3, 4)] == ['89700000', '94100000', '101500000', '89700000'], [(i, round(fatti[i][0], 1), fatti[i][1][6]) for i in fatti])
controlla('radio: nome e segnale', fatti[1][1][7:12] == ['80', '87500000', '108000000', '0', 'RADIO UN'] and fatti[2][1][11] == '  Noi', fatti[2][1])
controlla('radio: ascolto', fatti[5][1][6] == '94100000' and st[-1][1][10] == '1')
controlla('radio: volume', t.volume == 5, t.volume)
controlla('radio: si chiude quando Java smette', t.err.args == (0,) and 40 <= t.t/s < 41, t.t/s)
print('    stack usato', PILA - 0x100 - t.minpila, 'byte su 8192')
# 7. Libreria assente: errore riferito, nessun blocco. Richiesta dimenticata: si spegne dopo tre ore.
t = Telefono(modo='radio', libreria=False); t.comando = lambda x: '1;1;87500000;1;'; st = giro(t, 20)
controlla('radio: libreria assente', st[-1][1][2] == '-1' and st[-1][1][4] == '0', ';'.join(st[-1][1]))
t = Telefono(modo='radio'); t.comando = lambda x: '1;2;89700000;1;'; t.vai(4*3600)
controlla('radio: si spegne dopo tre ore', t.err.args == (0,) and 2.99 < t.t/s/3600 < 3.01, t.t/s/3600)
sys.exit(male)
