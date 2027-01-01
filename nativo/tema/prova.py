"""Rilegge nightfalls.skn e nightfalls.mif e controlla struttura e rimandi. Uso: prova.py cartella [riferimento.skn [nokia.skn]]"""
import collections, struct, sys
def leggi(f):
    b = open(f,'rb').read(); I = lambda o: struct.unpack_from('<i',b,o)[0]; H = lambda o: struct.unpack_from('<H',b,o)[0]
    tipi, voci, immagini, rimandi = collections.Counter(), {}, set(), []
    def pezzo(o, limite):
        n, t, v = I(o), H(o+4), H(o+6)
        assert 9 <= n and o+n <= limite and b[o+n-1] == 0xf5, (f, o, n, t)
        tipi[t, v] += 1; fine = o+n-1; q = o+8
        def figli(q, k):
            for _ in range(k): q = pezzo(q, fine)
            assert q == fine, (t, q, fine)
        if t == 0: figli(o+42, I(o+38))
        elif t == 3: figli(q+5, I(q+1))
        elif t in (13,): figli(q+6, I(q+2))
        elif t == 18: figli(q+14, I(q+10))
        elif t == 15: figli(q+8, I(q+4))
        elif t == 4:
            voci[I(q), I(q+4)] = 1
            for x in (I(q+12), I(q+16)):
                if x >= 0: immagini.add((I(q+8), x))
            assert pezzo(q+20, fine) == fine
        elif t == 6:
            k = b[q+8]; voci[I(q), I(q+4)] = 1
            for i in range(k): rimandi.append(struct.unpack_from('<ii', b, q+9+8*i))
            assert pezzo(q+9+8*k, fine) == fine
        elif t == 5: assert pezzo(q+9+6*b[q+8], fine) == fine
        return o+n
    assert pezzo(0, len(b)) == len(b)
    return b, tipi, voci, immagini, rimandi
if __name__ == '__main__':
    d = sys.argv[1]
    b, tipi, voci, immagini, rimandi = leggi(d+'/nightfalls.skn')
    print('pezzi:', sorted(tipi.items()))
    if len(sys.argv) > 2:
        r = leggi(sys.argv[2]); print('nel riferimento:', sorted(r[1].items()))
        print('tipi nuovi rispetto al riferimento:', set(tipi)-set(r[1]))
    m = open(d+'/nightfalls.mif','rb').read(); n = struct.unpack_from('<I', m, 12)[0]
    assert m[:4] == b'B##4'
    for i in range(n):
        o, l = struct.unpack_from('<II', m, 16+8*i); assert m[o:o+4] == b'C##4' and o+l <= len(m), i
    assert all(f == 1 and 16384 <= x < 16384+n for f, x in immagini), 'immagine che non esiste'
    persi = [x for x in rimandi if x not in voci]; assert not persi, persi[:5]
    print(len(voci), 'voci,', len(immagini), 'immagini e', len(rimandi), 'rimandi: tutti validi')
    if len(sys.argv) > 3:
        # Il telefono somma queste voci a quelle di fabbrica in una memoria fissa, senza controllare se ci stanno: 64 byte l'una.
        # La 1.0.0, con cui sul Nokia vero il menu non si apriva piu', ne aggiungeva 996 e aveva 2,9 MB di disegni.
        nuove = len(set(voci) - set(leggi(sys.argv[3])[2])); print(nuove, 'voci in piu\' di quelle di fabbrica,', len(m), 'byte di disegni')
        assert nuove <= 200 and len(m) <= 300000, 'tema troppo grande per il telefono'
