"""Comanda il telefono simulato: accensione, tocchi, tasti, foto dello schermo. Lo usa prova.py."""
import json, os, socket, subprocess, tempfile, time

QUI = os.path.dirname(os.path.abspath(__file__))


class Telefono:
    def __init__(self, scheda, *altro):
        self.dir = tempfile.mkdtemp()
        q, g = self.dir + "/q", self.dir + "/gps"
        self.diario = self.dir + "/diario.txt"
        self.p = subprocess.Popen([QUI + "/simulatore.sh", scheda, "-display", "none", "-audio", "none", "-qmp", f"unix:{q},server,nowait",
                                   "-serial", "file:" + self.diario, "-serial", f"unix:{g},server,nowait", *altro])
        self.s = self._apri(q)
        self.f = self.s.makefile("rw")
        self.f.readline()
        self.qmp("qmp_capabilities")
        self.gps = self._apri(g)

    def _apri(self, n):
        for _ in range(100):
            try:
                s = socket.socket(socket.AF_UNIX)
                s.connect(n)
                return s
            except OSError:
                time.sleep(.05)
        raise SystemExit("il simulatore non parte")

    def qmp(self, c, **a):
        self.f.write(json.dumps({"execute": c, "arguments": a}) + "\n")
        self.f.flush()
        while True:
            r = json.loads(self.f.readline())
            if "error" in r:
                raise RuntimeError(r["error"])
            if "return" in r:
                return r["return"]

    def _manda(self, *e):
        self.qmp("input-send-event", events=list(e))

    def _dove(self, x, y):
        return [{"type": "abs", "data": {"axis": a, "value": int((v + .5) * 32768 / n)}} for a, v, n in (("x", x, 360), ("y", y, 640))]

    def _dito(self, giu):
        return {"type": "btn", "data": {"down": giu, "button": "left"}}

    def tocca(self, x, y, ms=80, poi=.5):
        self._manda(*self._dove(x, y), self._dito(True))
        time.sleep(ms / 1000)
        self._manda(self._dito(False))
        time.sleep(poi)

    def striscia(self, x0, y0, x1, y1, passi=12, poi=.5):
        self._manda(*self._dove(x0, y0), self._dito(True))
        for i in range(1, passi + 1):
            time.sleep(.025)
            self._manda(*self._dove(x0 + (x1 - x0) * i // passi, y0 + (y1 - y0) * i // passi))
        self._manda(self._dito(False))
        time.sleep(poi)

    def tasto(self, k, poi=.5):
        for giu in (True, False):
            self._manda({"type": "key", "data": {"down": giu, "key": {"type": "qcode", "data": k}}})
        time.sleep(poi)

    def scrivi(self, s):
        """Sulla tastiera disegnata da Nightfalls, solo lettere e spazi."""
        for c in s:
            if c == " ":
                self.tocca(145, 610, 50, .08)
                continue
            for j, r in enumerate(("qwertyuiop", "asdfghjkl", "^zxcvbnm<")):
                if c in r:
                    self.tocca((2 * r.index(c) + 1) * 180 // len(r), 640 - 264 + j * 52 + 26, 50, .08)

    def foto(self, n):
        self.qmp("screendump", device="schermo", filename=os.path.abspath(n), format="png")
        return n

    def testo(self):
        return open(self.diario, errors="replace").read() if os.path.exists(self.diario) else ""

    def aspetta(self, s, secondi=40, volte=1):
        fine = time.time() + secondi
        while time.time() < fine:
            if self.testo().count(s) >= volte:
                return True
            time.sleep(.1)
        return False

    def spento(self, secondi=20):
        """La scheda che QEMU imita non ha un interruttore: a dati chiusi il nucleo si ferma e la togliamo noi."""
        ok = self.aspetta("[nightfalls] spento", secondi)
        self.strappa()
        return ok

    def strappa(self):
        """Come togliere la batteria."""
        self.p.kill()
        self.p.wait()

    def spegni(self):
        self.p.terminate()
        self.p.wait()
