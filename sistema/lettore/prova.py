"""Esegue nightfallslettore.exe in un processore ARM simulato (pip install unicorn) con un finto Symbian intorno.
Controlla che copi la ROM senza errori, che superi le pagine mancanti e che scriva solo in E:\\Nightfalls\\chip\\.
Non sostituisce il telefono. Uso: python3 -I prova.py nightfallslettore.exe SYMBIAN"""
import re, struct, sys, zlib
from unicorn import *
from unicorn.arm_const import *

b = open(sys.argv[1], 'rb').read(); K = sys.argv[2] + '/oss.fcl.sf.os.kernelhwsrv/'
SERIE = 117
w = lambda o: struct.unpack_from('<I', b, o)[0]
DEF = {'euser': K + 'kernel/eka/eabi/euseru.def', 'efsrv': K + 'userlibandfileserver/fileserver/eabi/efsrvu.def', 'hal': K + 'halservices/hal/eabi/halu.def'}
nomi = {d: {int(n): s for s, n in re.findall(r'^\s*(\S+)\s*@\s*(\d+)', open(f, encoding='latin1').read(), re.M)} for d, f in DEF.items()}
CODICE, DATI, LIB, PILA, PILA2, ROM = 0x70000000, 0x400000, 0x60000000, 0x500000, 0x600000, 0x80000000
assert w(28) == 0, 'solo immagini non compresse'
cod = bytearray(b[w(100):w(100) + w(48)]); base, bd = w(76), w(80)
r = w(112); p = r + 8; fine = p + w(r)
while p < fine:  # rilocazioni, come fa il caricatore
    pag, dim = w(p), w(p+4)
    for i in range(p + 8, p + dim, 2):
        e = struct.unpack_from('<H', b, i)[0]
        if e:
            o = pag + (e & 0xfff); v = struct.unpack_from('<I', cod, o)[0]
            struct.pack_into('<I', cod, o, v if e >> 12 == 2 or (e >> 12 == 3 and v >= bd) else v - base + CODICE)
    p += dim
imp = {}; io = w(108); p = io + 4
for _ in range(w(84)):
    no, k = w(p), w(p+4); dll = b[io+no:b.index(b'\0', io+no)].decode().split('{')[0]; p += 8
    for i in range(k):
        a = LIB + 4*len(imp); imp[a] = nomi[dll][struct.unpack_from('<I', cod, w(p))[0]]; struct.pack_into('<I', cod, w(p), a); p += 4
R = [UC_ARM_REG_R0, UC_ARM_REG_R1, UC_ARM_REG_R2, UC_ARM_REG_R3]; SP, PC, LR = UC_ARM_REG_SP, UC_ARM_REG_PC, UC_ARM_REG_LR


class Telefono:
    def __init__(s, lunga=3 << 20, buchi=(), disco=True, libero=1 << 30, base=ROM, pieno_a=None):
        s.lunga, s.buchi, s.disco, s.libero, s.pieno_a = lunga, set(buchi), disco, libero, pieno_a
        s.file, s.cartelle, s.avvisi, s.thread, s.hal, s.n = {}, [], [], None, [], {}
        s.esito = s.contesto = s.salto = None
        # Una ROM finta, con in testa i campi di TRomHeader che il programma usa.
        g = bytearray((i * 2654435761 >> 13) & 255 for i in range(1 << 16)) * (lunga >> 16)
        struct.pack_into('<II', g, 140, base, lunga); s.rom = bytes(g)
        u = s.u = Uc(UC_ARCH_ARM, UC_MODE_ARM)
        u.mem_map(CODICE, 0x10000); u.mem_write(CODICE, bytes(cod))
        u.mem_map(DATI, 0x40000); u.mem_write(DATI, b[w(104):w(104) + w(52)] if w(104) else b'')
        u.mem_map(PILA - 0x2000, 0x2000); u.mem_map(PILA2 - 0x1000, 0x1000)
        for q in range(lunga >> 12):
            if q not in s.buchi:
                u.mem_map(ROM + (q << 12), 4096, UC_PROT_READ); u.mem_write(ROM + (q << 12), s.rom[q << 12:q + 1 << 12])
        u.mem_map(LIB, 0x1000); u.mem_write(LIB, struct.pack('<I', 0xe12fff1e) * 1024)
        u.hook_add(UC_HOOK_CODE, s.chiama, begin=LIB, end=LIB + 0x1000)
    def g(s, a): return struct.unpack('<I', s.u.mem_read(a, 4))[0]
    def m(s, a, v): s.u.mem_write(a, struct.pack('<I', v & 0xffffffff))
    def des(s, a, l):
        x = s.g(a); t = x >> 28; n = x & 0xfffffff
        return bytes(s.u.mem_read({0: a+4, 1: s.g(a+4), 2: s.g(a+8), 3: a+8}[t], n*l)), n, t
    def te(s, a): return s.des(a, 2)[0].decode('utf-16le')
    def agg(s, a, dati, l):
        _, n, t = s.des(a, l); k = len(dati)//l; assert t == 3 and n + k <= s.g(a+4), 'descrittore pieno'
        s.u.mem_write(a + 8 + n*l, dati); s.m(a, t << 28 | n + k)
    def torna(s, tipo):
        """Il thread che legge e' finito: si riprende da dove il programma aspettava."""
        s.thread = tipo; s.u.context_restore(s.contesto); s.contesto = None; return s.u.reg_read(LR)
    def chiama(s, u, ind, dim, _):
        r0, r1, r2, r3 = (u.reg_read(x) for x in R); sp = u.reg_read(SP); n = imp[ind]; f = 0; e = lambda *x: any(y in n for y in x)
        if e('RomHeaderAddress'): f = ROM
        elif e('HAL3Get'): s.hal.append(r0); s.m(r1, 7 * r0); f = 0 if r0 in (0, 5, 16) else -5
        elif e('RFs5Drive'):
            assert r2 in (4, 5); s.infodisco(r1, r2)
        elif e('RFs6Volume'): s.volume(r1)
        elif e('MkDirAll'): s.cartelle.append(s.te(r1))
        elif e('RFile7Replace'): s.file[r0] = [s.te(r2), b'', True]
        elif e('RFile5WriteERK6TDesC8'):
            x = s.des(r1, 1)[0]; q = s.file[r0]
            if s.pieno_a is not None and q[0].endswith('bin') and len(q[1]) >= s.pieno_a: f = -26
            else: q[1] += x
        elif e('RFile5Close'): s.chiusi = getattr(s, 'chiusi', []) + [s.file.pop(r0)]
        elif e('Next'):
            k = s.n[n] = s.n.get(n, 0) + 1
            if k > 2: f = -1
            else: x = f'pezzo\u00e8{k}'.encode('utf-16le'); s.m(r1, 3 << 28); s.agg(r1, x, 2)
        elif e('Mem5Crc32'): s.m(r0, zlib.crc32(bytes(u.mem_read(r1, r2)), s.g(r0)))
        elif e('RThread6Create'): s.thread = 3; s.fn = r2; s.arg = s.g(sp + 4); assert s.g(sp) == 0 and r3 == 0x1000
        elif e('RThread5Logon'): s.logon = r1; s.m(r1, 0x80000001)
        elif e('RThread6Resume'): s.parti = True
        elif e('ExitType'): f = s.thread
        elif e('WaitForRequest'):
            if getattr(s, 'parti', False):
                s.parti = False; s.contesto = u.context_save(); q = PILA2 - 0x100
                s.m(q + 8, s.fn); s.m(q + 12, s.arg); s.m(s.logon, 0)
                u.reg_write(SP, q); u.reg_write(UC_ARM_REG_R4, 1); s.salto = CODICE + w(72); u.emu_stop(); return
        elif n.startswith('_ZN9RNotifier6Notify'):
            assert not s.contesto
            s.avvisi.append(s.te(r2)); s.m(s.g(sp + 8), 0)
        elif e('InfoPrint'): s.avvisi.append(s.te(r1))
        elif e('User4Exit'):
            if s.contesto: s.salto = s.torna(0); u.emu_stop(); return
            s.esito = r0 - (r0 >> 31 << 32); u.emu_stop(); return
        elif e('TBufBase8C2ERK6TDesC8i', 'TBufBase16C2ERK7TDesC16i'):
            l = 1 if 'TBufBase8' in n else 2; s.m(r0, 3 << 28); s.m(r0+4, r2); s.agg(r0, s.des(r1, l)[0], l); f = r0
        elif e('TBufBase16C2Ei'): s.m(r0, 3 << 28); s.m(r0+4, r1); f = r0
        elif e('6TPtrC8C1EPKhi'): s.m(r0, 1 << 28 | r2); s.m(r0+4, r1); f = r0
        elif e('6TPtrC8C1EPKh'): s.m(r0, 1 << 28 | s.lungo(r1, 1)); s.m(r0+4, r1); f = r0
        elif e('7TPtrC16C1EPKt'): s.m(r0, 1 << 28 | s.lungo(r1, 2)); s.m(r0+4, r1); f = r0
        elif e('TDes164CopyERK7TDesC16'): x = s.des(r1, 2)[0]; s.m(r0, 3 << 28); s.agg(r0, x, 2)
        elif e('TDes166AppendERK7TDesC16'): s.agg(r0, s.des(r1, 2)[0], 2)
        elif e('TDes86AppendE5TChar'): s.agg(r0, bytes([r1]), 1)
        elif e('TDes89AppendNumEy6TRadix'): assert s.g(sp) == 16; s.agg(r0, b'%x' % (r2 | r3 << 32), 1)
        elif e('AppendNumEx'):
            v = r2 | r3 << 32; v -= v >> 63 << 64; l = 1 if 'TDes8' in n else 2; s.agg(r0, str(v).encode('ascii' if l == 1 else 'utf-16le'), l)
        elif e('TDesC83PtrEv'): f = {0: r0+4, 1: s.g(r0+4), 3: r0+8}[s.g(r0) >> 28]
        elif e('TDesC163AtCEi'): x, k, t = s.des(r0, 2); assert r1 < k; f = {0: r0+4, 1: s.g(r0+4), 3: r0+8}[t] + 2*r1
        elif e('memclr'): u.mem_write(r0, bytes(r1)); f = r0
        elif n.endswith('Ev') and e('C1Ev', 'C2Ev'): f = r0
        elif e('Close', 'Connect', 'Flush', 'InitProcess', 'SetupThreadHeap', 'SetJustInTime', 'CreateGlobal'): pass
        else: raise AssertionError('non prevista: ' + n)
        for x in R[1:] + [UC_ARM_REG_R12]: u.reg_write(x, 0xdeadbeef)
        u.reg_write(R[0], int(f) & 0xffffffff)
    def lungo(s, a, l):
        k = 0
        while bytes(s.u.mem_read(a + k*l, l)) != bytes(l): k += 1
        return k
    # Campi di TDriveInfo e TVolumeInfo, nell'ordine di f32file.h.
    def infodisco(s, a, d): s.u.mem_write(a, struct.pack('<IIII', 3, 0, 0x20, 0) if s.disco and d == 4 else bytes(16))
    def volume(s, a): s.u.mem_write(a, bytes(56)); s.u.mem_write(a + s.OFF_LIBERO, struct.pack('<q', s.libero))
    OFF_LIBERO = 32
    def vai(s):
        u = s.u; u.reg_write(SP, PILA - 0x100); u.reg_write(UC_ARM_REG_R4, 0); pc = CODICE + w(72)
        while s.esito is None:
            s.salto = None
            try: u.emu_start(pc, 0xfffffffc)
            except UcError as e:
                # Un accesso sbagliato chiude il thread che legge, mai il programma.
                assert e.errno == UC_ERR_READ_UNMAPPED and s.contesto, (e, hex(u.reg_read(PC)))
                pc = s.torna(2); continue
            if s.salto is not None: pc = s.salto
        s.tutti = getattr(s, 'chiusi', []); assert not s.file, 'file lasciato aperto'
        s.uno = {n.rsplit('\\', 1)[1]: x for n, x, _ in s.tutti}
        assert all(n.startswith('E:\\Nightfalls\\chip\\') for n, _, _ in s.tutti) and all(c == 'E:\\Nightfalls\\chip\\' for c in s.cartelle)
        return s


male = 0
def controlla(nome, ok, altro=''):
    global male; print('ok ' if ok else 'NO ', nome, altro); male += not ok
def righe(t): return dict(x.split(' ', 1) for x in t.uno['rapporto.txt'].decode('ascii').splitlines() if x.split()[0] not in ('ldd', 'pdd', 'dll', 'chunk', 'buco'))

t = Telefono().vai(); q = righe(t); testo = t.uno['rapporto.txt'].decode('ascii')
controlla('ROM copiata uguale', t.uno['rom.bin'] == t.rom)
controlla('somma di controllo', int(q['rom.crc32'], 16) == zlib.crc32(t.rom, 0), q['rom.crc32'])
controlla('rapporto completo', q['fine'] == '0' and q['rom.lunga'] == '300000' and q['rom.buchi'] == '0' and testo.count('pezzo?') == 8)
controlla('numero di serie mai chiesto', SERIE not in t.hal and len(t.hal) == 127, len(t.hal))
controlla('avvisi', len(t.avvisi) == 2 and t.avvisi[1].startswith('Finito'), t.avvisi)
buchi = [0x20, 0x21, 0x2f, 0x100, 0x2ff]
t = Telefono(buchi=buchi).vai(); q = righe(t); atteso = bytearray(t.rom)
for x in buchi: atteso[x << 12:x + 1 << 12] = bytes(4096)
controlla('pagine mancanti: vuote, il resto intero', t.uno['rom.bin'] == bytes(atteso) and int(q['rom.buchi'], 16) == 5 and q['fine'] == '0', q['rom.buchi'])
t = Telefono(lunga=5 << 20, buchi=range(1, 1280)).vai(); q = righe(t)
controlla('troppi buchi: si ferma e lo dice', t.esito == -20 and q['fine'] == 'ffffffec' and 'errore' in t.avvisi[1], t.avvisi[1])
t = Telefono(disco=False).vai(); controlla('senza microSD non scrive', not t.tutti and not t.cartelle and 'microSD' in t.avvisi[1], t.avvisi[1])
t = Telefono(libero=1 << 20).vai(); controlla('poco spazio: non scrive', not t.tutti and 'spazio' in t.avvisi[1], t.avvisi[1])
t = Telefono(pieno_a=1 << 20).vai(); controlla('scheda piena a meta\'', t.esito == -26 and righe(t)['fine'] == 'ffffffe6', t.avvisi[1])
t = Telefono(base=0x40000000).vai(); controlla('indirizzo inatteso: non legge e non scrive', not t.tutti and t.esito == -5, t.avvisi[1])
sys.exit(bool(male))
