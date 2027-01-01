"""Accende Nightfalls OS nel telefono simulato e controlla che parta, ricordi, si riavvii e si spenga.
Uso: sistema/prova.py [scheda.img con mappe e IA] [cartella delle foto]. Servono mtools e dosfstools."""
import hashlib, os, random, subprocess, sys, tempfile, time
from concurrent.futures import ThreadPoolExecutor

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gps
from telefono import Telefono

SCHEDA = sys.argv[1] if len(sys.argv) > 1 else None
FOTO = sys.argv[2] if len(sys.argv) > 2 else tempfile.mkdtemp()
PRONTO = "Nightfalls OS pronto"
COLONNE, RIGHE = (65, 180, 295), (245, 358, 470)
GUASTI = ("si e' fermato", "guasto", "Exception", "Error", "panic", "manca lo schermo")
os.makedirs(FOTO, exist_ok=True)


def nuova():
    f = tempfile.mktemp(suffix=".img")
    with open(f, "wb") as h:
        h.truncate(64 << 20)
    subprocess.run(["mkfs.vfat", "-F", "32", f], check=True, stdout=subprocess.DEVNULL)
    return f


def leggi(scheda, nome):
    return subprocess.run(["mtype", "-i", scheda, "::Nightfalls/sistema/" + nome], capture_output=True).stdout


def contiene(scheda, testo):
    nomi = subprocess.run(["mdir", "-b", "-i", scheda, "::Nightfalls/sistema"], capture_output=True, text=True).stdout.split("\n")
    return any(testo in leggi(scheda, n.rsplit("/", 1)[-1]) for n in nomi if n)


def acceso(scheda, *altro):
    t = Telefono(scheda, *altro)
    if not t.aspetta(PRONTO):
        t.spegni()
        raise AssertionError("non parte: " + t.testo()[-400:])
    time.sleep(1.5)
    return t


def sano(t):
    d = t.testo()
    assert not any(g in d for g in GUASTI), d[-600:]


def nota(t, s):
    t.tocca(COLONNE[2], RIGHE[1], poi=1)
    t.tocca(295, 600, poi=1)
    t.scrivi(s)
    t.tocca(320, 610, poi=2)


def apri(t, nome, c, r, attesa=3):
    prima = open(t.foto(f"{FOTO}/{nome}-0.png"), "rb").read()
    t.tocca(COLONNE[c], RIGHE[r], poi=attesa)
    dopo = open(t.foto(f"{FOTO}/{nome}.png"), "rb").read()
    os.remove(f"{FOTO}/{nome}-0.png")
    assert hashlib.md5(prima).digest() != hashlib.md5(dopo).digest(), nome + " non si apre"
    sano(t)


def memoria():
    """Una nota resta dopo il riavvio e dopo lo spegnimento, e il telefono si spegne da solo."""
    s = nuova()
    t = acceso(s)
    nota(t, "lampione")
    t.tasto("f4", 1)
    t.foto(FOTO + "/spegnere.png")
    t.tocca(180, 230)
    assert t.aspetta(PRONTO, 40, 2), "non si riavvia"
    time.sleep(1.5)
    t.tocca(COLONNE[2], RIGHE[1], poi=1)
    t.foto(FOTO + "/memoria.png")
    sano(t)
    t.tasto("f4", 1)
    t.tocca(180, 160)
    assert t.spento(), "non si spegne"
    assert contiene(s, b"ampione"), "la nota non e' sulla scheda"


def strappo():
    """Togliere la batteria subito dopo un salvataggio non perde la nota e non rovina la scheda."""
    s = nuova()
    t = acceso(s)
    nota(t, "strappo")
    t.strappa()
    assert contiene(s, b"trappo"), "la nota si e' persa"
    t = acceso(s)
    sano(t)
    t.spegni()


def senza_scheda():
    t = acceso("-")
    assert "nessuna microSD" in t.testo()
    apri(t, "senza-scheda", 0, 1)
    t.spegni()


def sezioni(quali):
    def f():
        t = acceso(SCHEDA or nuova(), "-snapshot")
        for n, c, r in quali:
            apri(t, n, c, r)
            t.tasto("f8", 1)
        t.spegni()
    f.__name__ = "sezioni " + ", ".join(q[0] for q in quali)
    return f


def posizione():
    """I satelliti si vedono anche se il ricevitore parlava gia' da prima, e il telefono non gli rimanda niente."""
    t = acceso(SCHEDA or nuova(), "-snapshot")
    t.gps.setblocking(False)
    for i in range(4):
        t.gps.sendall(gps.frasi(45.4642, 9.19, False).encode())
    t.tocca(COLONNE[1], RIGHE[0], poi=0)
    for i in range(9):
        t.gps.sendall(gps.frasi(45.4642, 9.19, i > 3).encode())
        time.sleep(1)
    t.foto(FOTO + "/satelliti.png")
    sano(t)
    try:
        assert not t.gps.recv(100), "la seriale del GPS fa eco"
    except BlockingIOError:
        pass
    t.spegni()


def sforzo(seme):
    """Apre e chiude tutto a caso, in fretta: qui sono usciti i guasti che le altre prove non vedevano."""
    def f():
        r = random.Random(seme)
        t = acceso(SCHEDA or nuova(), "-snapshot")
        t.gps.setblocking(False)
        t.s.settimeout(15)
        fine = time.time() + 40
        while time.time() < fine:
            t.tocca(r.choice(COLONNE), r.choice(RIGHE), 50, r.uniform(.05, 1))
            for _ in range(r.randint(0, 3)):
                t.tocca(r.randint(20, 340), r.randint(80, 540), 50, r.uniform(.05, .6))
                try:
                    t.gps.sendall(gps.frasi(45, 9, True).encode())
                except BlockingIOError:
                    pass
            t.tasto("f8", .2)
            sano(t)
        t.spegni()
    f.__name__ = f"sforzo {seme}"
    return f


def domanda():
    t = acceso(SCHEDA or nuova(), "-snapshot")
    t.tocca(180, 150, poi=1)
    t.scrivi("come rendo potabile acqua")
    t.tocca(320, 610, poi=8)
    t.foto(FOTO + "/domanda.png")
    sano(t)
    t.spegni()


TUTTE = [sforzo(0), sforzo(1), sforzo(2), sforzo(3), memoria, strappo, senza_scheda, posizione, domanda, sezioni([("mappa", 0, 0), ("sos", 2, 0), ("manuali", 0, 1)]),
         sezioni([("wikipedia", 1, 1), ("radio", 0, 2), ("trasmetti", 1, 2), ("strumenti", 2, 2)])]


def una(f):
    try:
        f()
        return f.__name__, None
    except Exception as e:
        return f.__name__, f"{type(e).__name__}: {e}"


with ThreadPoolExecutor(4) as e:
    esiti = list(e.map(una, TUTTE))
for n, x in esiti:
    print("SI" if x is None else "NO", n, x or "")
print("foto in", FOTO)
sys.exit(any(x for _, x in esiti))
