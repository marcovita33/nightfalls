"""Prova il riquadro dei satelliti (riquadro.cpp) nel finto Nokia di ../menu/prova.py e salva le schermate.
Uso: python3 -I prova_riquadro.py nightfallsgps.exe SYMBIAN CARTELLA_SCHERMATE [SFONDO.png]"""
import os, struct, sys
import numpy as np
from PIL import Image
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'menu'))
import prova as P

SFONDO = np.array(Image.open(sys.argv[4]).convert('RGB').resize((360, 640))) if len(sys.argv) > 4 else np.full((640, 360, 3), 70, 'uint8')
PARZIALE = 2  # KPositionPartialUpdate
CASA, VECCHIA, ALTRO = 0x102750F0, 0x101FD64C, 0x100058C5

class Riquadro(P.Telefono):
    FUOCO = 0; IDENTITA = ['20', 'e4f19a2a', 'Riquadro satelliti']
    def __init__(s, gesti, davanti=CASA, file=None, errore=0, unico=True, **k):
        super().__init__([], gesti, **k); s.fronte = davanti; s.file = dict(file or {}); s.errore = errore; s.unico = unico
        s.errore_elenco = 0; s.visibile = None; s.posto = None; s.sat = []; s.gps = False; s.cima = 0; s.minuti = 0
    def attendi(s):
        # Gesti propri del riquadro; gli altri li conosce gia' il finto telefono.
        while s.gesti and s.segnali == 0 and not s.coda and not s.ridisegna:
            c, *a = s.gesti[0]
            if c == 'fronte': s.gesti.pop(0); s.fronte = a[0]; s.coda.append((21,))
            elif c == 'gps':  # una lettura del GPS: esito e satelliti (numero, segnale, usato)
                s.gesti.pop(0); assert s.gps and 'gps' in s.stati, 'il GPS e\' spento'; s.sat = a[1]; s.fatto('gps', a[0])
            elif c == 'minuti': s.gesti.pop(0); s.minuti = a[0]
            elif c == 'scade': s.gesti.pop(0); assert 'tim' in s.stati, 'nessuna scadenza'; s.fatto('tim')
            elif c == 'foto': s.gesti.pop(0); s.scatta(a[0])
            elif c == 'controlla': s.gesti.pop(0); assert a[0](s), a[1]
            else: break
        super().attendi()
    def scatta(s, nome):
        x = SFONDO.copy()
        if s.visibile and s.fronte in (CASA, VECCHIA):
            a, b, w, h = s.posto; x[b:b+h, a:a+w] = s.schermo[:h, :w]
        Image.fromarray(x).save(f'{P.FOTO}/{nome}.png')
    def chiama(s, u, ind, dim, k):
        n = P.imp[ind]; r = [u.reg_read(x) for x in P.R]
        if 'SetExtent' in n: s.posto = (s.g(r[1]), s.g(r[1]+4), s.g(r[2]), s.g(r[2]+4))
        elif 'RTimer5After' in n: assert r[2] == 900 * 10**6
        elif 'RWindowBase8Activate' in n: assert s.visibile == 0
        elif 'RPositioner5Close' in n: assert 'gps' not in s.stati; s.gps = False
        super().chiama(u, ind, dim, k)
        if 'RApaLsSession7Connect' in n: u.reg_write(P.R[0], s.errore_elenco & 0xffffffff)
    def altro(s, n, r0, r1, r2, r3):
        e = lambda *x: any(k in n for k in x)
        if e('CommandLineLength'): return 8
        if e('4User11CommandLineER6TDes16'): s.agg(r0, 'riquadro'.encode('utf-16le'), 2)
        elif e('RMutex12CreateGlobal'): return 0 if s.unico else -11
        elif n == '_ZN9TBufBase8C2ERK6TDesC8i': s.m(r0, 3 << 28, r2); s.agg(r0, s.des(r1, 1)[0], 1); return r0
        elif n == '_ZNK3RFs3AttERK7TDesC16Rj': return 0
        elif e('RFile4Open'): s.aperto_f = s.te(r2); return 0 if s.aperto_f in s.file else -1
        elif e('RFile6Create'): s.aperto_f = s.te(r2); s.file[s.aperto_f] = b''
        elif e('RFile4Read'): s.m(r1, s.g(r1) & 0xf0000000); s.agg(r1, s.file[s.aperto_f][:s.g(r1+4)], 1)
        elif e('RFile5Write'):
            v = s.file[s.aperto_f]; d = s.des(r2, 1)[0]; assert r1 <= len(v), 'buco nel file'; s.file[s.aperto_f] = v[:r1] + d + v[r1+len(d):]
        elif e('RFs6Delete'): s.file.pop(s.te(r1), None)
        elif e('User9TickCount'): return 64 * 75
        elif e('RApaLsSessionC1', 'TApaAppInfoC1'): return r0
        elif e('RApaLsSession10GetAllApps'): s.lista = 0
        elif n == '_ZN5TDes89AppendNumEy6TRadix': assert s.g(s.u.reg_read(P.UC_ARM_REG_SP)) == 16 and r3 == 0; s.agg(r0, f'{r2:x}'.encode(), 1)
        elif e('RApaLsSession5Close'): pass
        elif e('EnableFocusChangeEvents', 'SetPointerGrab'): pass
        elif e('SetOrdinalPosition'): assert (r1, r2) == (0, 1); s.cima += 1
        elif e('SetVisible'): s.visibile = r1
        elif e('SetPosition'): s.posto = (s.g(r1), s.g(r1+4), *s.posto[2:])
        elif e('GetFocusWindowGroup'): return 77
        elif e('GetWindowGroupNameFromIdentifier'):
            assert r1 == 77
            if s.fronte is None: return -1
            s.m(r2, 3 << 28); s.agg(r2, f'40\0{s.fronte:08x}\0Casa\0'.encode('utf-16le'), 2)
        elif e('TDes8') and e('AppendNumFixedWidth') or n.startswith('_ZN5TDes819AppendNumF'): s.agg(r0, f'{r1:0{r3}d}'.encode(), 1)
        elif n == '_ZN5TDes86AppendE5TChar': s.agg(r0, bytes([r1 & 255]), 1)
        elif n == '_ZN5TDes86AppendERK6TDesC8': s.agg(r0, s.des(r1, 1)[0], 1)
        elif n == '_ZN5TDes89SetLengthEi': s.m(r0, 3 << 28 | r1)
        elif n == '_ZN5TDes89AppendNumEx': s.agg(r0, str((r3 << 32 | r2) - (r3 >> 31 << 64)).encode(), 1)
        elif n == '_ZN6TDes169AppendNumEx': s.agg(r0, str(r2).encode('utf-16le'), 2)
        elif n in ('_ZNK6TDesC83AtCEi',): q = s.des(r0, 1); assert r1 < q[2]; return q[1] + r1
        elif n == '_ZNK7TDesC163AtCEi': q = s.des(r0, 2); assert r1 < q[2]; return q[1] + 2*r1
        elif n == '_ZNK4TUideqERKS_': return s.g(r0) == s.g(r1)
        elif e('MinutesFrom'): s.m(s.g(s.u.reg_read(P.UC_ARM_REG_SP)), s.minuti)
        elif e('RPositionServer7Connect'): return s.errore
        elif e('GetNumModules'): s.m(r1, 1)
        elif e('GetModuleInfoByIndex', 'SetUpdateOptions', 'ClearSatellites', 'SetRequestor'): pass
        elif e('RPositioner4Open'): s.gps = True
        elif e('IsAvailable', 'TechnologyType'): return 1
        elif e('TPositionModuleInfo12Capabilities'): return 0x10
        elif e('DeviceLocation'): return 1
        elif e('ModuleId'): return 100
        elif e('NotifyPositionUpdate'): assert s.gps and 'gps' not in s.stati; s.stati['gps'] = r2; s.m(r2, P.PENDE)
        elif e('CancelRequest'): s.fatto('gps', -3)
        elif n == '_ZN4User14WaitForRequestER14TRequestStatus': assert s.g(r0) != P.PENDE and s.segnali; s.segnali -= 1
        elif e('RTimer6Cancel'):
            if 'tim' in s.stati: s.fatto('tim', -3)
        elif e('NumSatellitesInView'): return len(s.sat)
        elif e('GetSatelliteData'): s.m(r2, r1)
        elif e('SignalStrength'): return s.sat[s.g(r0)][1]
        elif e('IsUsed'): return s.sat[s.g(r0)][2]
        elif e('C1E', 'C2E'): return r0
        else: raise AssertionError('non prevista: ' + n)
        return 0

if __name__ == '__main__':
    che = lambda f, d: ('controlla', f, d)
    FILE = 'E:\\Nightfalls\\riquadro.txt'
    pochi = [(4, 18, 0), (17, 25, 0), (31, 9, 0)]
    tanti = [(i, 14 + (i*13) % 32, i % 3 != 0) for i in range(11)]
    y0 = 384
    t = Riquadro([
        che(lambda s: s.visibile == 1 and s.posto == (8, y0, 344, 84) and s.cima, 'in vista sulla schermata iniziale'), ('foto', 'r1-spento'),
        che(lambda s: not s.gps, 'GPS spento finche\' non si tocca'),
        ('tocca', 180, y0+40), che(lambda s: s.gps and 'tim' in s.stati, 'un tocco accende'), ('foto', 'r2-cerco'),
        ('gps', PARZIALE, pochi), ('minuti', 2), ('gps', PARZIALE, pochi), ('foto', 'r3-pochi'),
        ('fronte', ALTRO), che(lambda s: s.visibile == 0 and s.gps, 'nascosto dietro alle altre app, ma la ricerca continua'),
        ('gps', PARZIALE, pochi), ('fronte', None), che(lambda s: s.visibile == 0, 'davanti qualcosa senza nome'),
        ('fronte', VECCHIA), che(lambda s: s.visibile == 1, 'torna'), ('gps', 0, tanti), ('foto', 'r4-trovata'),
        ('giu', 180, y0+40), ('trascina', 180, y0+45), ('trascina', 180, y0-160), ('su', 180, y0-160),
        che(lambda s: s.posto[1] == y0-200 and s.gps and s.file[FILE] == b'0184', 'spostato, ricordato, GPS ancora acceso'),
        ('giu', 180, 200), ('trascina', 180, 5000), ('su', 180, 5000), che(lambda s: s.posto[1] == 640-84, 'non esce dallo schermo'),
        ('gira', (640, 360)), che(lambda s: s.posto == (148, 216, 344, 84), 'schermo girato'), ('gira', (360, 640)),
        ('gps', 0, [(i, 60, 1) for i in range(20)]), ('foto', 'r5-tantissimi'),
        ('scade',), che(lambda s: not s.gps, 'si spegne da solo'),
        ('tocca', 180, 600), ('gps', -18, []), che(lambda s: not s.gps and 'tim' not in s.stati, 'errore'), ('foto', 'r6-errore'),
        ('tocca', 180, 600), ('gps', PARZIALE, pochi), ('tocca', 180, 600), che(lambda s: not s.gps and 'tim' not in s.stati, 'un tocco spegne'),
        ('ridisegna',), ('tocca', 180, 600), ('chiudi',)]).vai()
    assert not t.gps; print('pila usata', P.PILA - 0x100 - t.minpila)
    t = Riquadro([che(lambda s: s.visibile == 0, 'avviato dietro a un\'app'), ('fronte', CASA), che(lambda s: s.visibile == 1 and s.posto[1] == 300, 'posto ricordato'),
        ('tocca', 180, 340), che(lambda s: not s.gps, 'GPS negato'), ('foto', 'r7-negato'), ('chiudi',)], davanti=ALTRO, file={FILE: b'0300'}, errore=-46).vai()
    Riquadro([che(lambda s: s.posto[1] == y0, 'file rovinato'), ('chiudi',)], file={FILE: b'zz9!'}).vai()
    # Il diario: che cosa resta scritto sulla memory card, e che non cresca senza fine.
    DIARIO, APP = 'E:\\Nightfalls\\riquadro-diario.txt', 'E:\\Nightfalls\\app.txt'
    def acceso(gesti, elenco=0, app=(), **k):
        t = Riquadro(gesti, **k); t.errore_elenco = elenco; t.app = list(app); t.vai(); return t.file
    f = acceso([('fronte', ALTRO), ('fronte', None), ('fronte', CASA), ('tocca', 180, y0+40), ('chiudi',)], app=[(0x100058c5, 'Messaggi'), (0xa0001234, 'Caff\u00e8 \u20ac')], errore=-46)
    d = [x.split(' ', 1)[1] for x in f[DIARIO].decode().split('\r\n')[:-1]]; print(d)
    assert d[0] == 'inizio versione 121' and 'finestra, esito 0' in d and 'elenco app 2' in d and 'gps acceso, esito -46' in d and d[-1] == 'chiuso dal telefono 0'
    assert [x for x in d if x.startswith('davanti')] == ['davanti 1 102750f0', 'davanti 0 100058c5', 'davanti senza nome -1', 'davanti 1 102750f0'], d
    assert f[APP] == b'100058c5 Messaggi\r\na0001234 Caff\xe8 ?\r\n', f[APP]
    f2 = acceso([('chiudi',)], elenco=-4, file={DIARIO: f[DIARIO]}); assert f2[DIARIO].startswith(f[DIARIO]) and b'elenco app -4' in f2[DIARIO]
    f2 = acceso([('chiudi',)], file={DIARIO: b'x' * 2000}); assert b'x' * 9 not in f2[DIARIO]
    f2 = acceso([('fronte', x) for _ in range(200) for x in (ALTRO, CASA)] + [('chiudi',)]); assert len(f2[DIARIO]) <= 3000
    assert Riquadro([], unico=False).vai().visibile is None
    print('PASS')
