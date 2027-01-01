"""Un ricevitore GPS finto: frasi NMEA una volta al secondo, prima senza posizione e poi con.
Uso: gps.py presa-unix [lat lon]. Dal codice: frasi(...) dà il testo di un secondo."""
import math, socket, sys, time

SATELLITI = [(3, 62, 40, 41), (7, 35, 120, 36), (8, 71, 210, 44), (11, 18, 300, 28), (17, 44, 75, 38), (22, 27, 250, 31), (28, 12, 170, 22)]


def _frase(s):
    k = 0
    for c in s:
        k ^= ord(c)
    return f"${s}*{k:02X}\r\n"


def _gradi(v, cifre):
    g = int(abs(v))
    return f"{g:0{cifre}d}{(abs(v) - g) * 60:07.4f}"


def frasi(lat, lon, trovato=True, nodi=0.0, rotta=0.0, quota=122.0, quando=None):
    t = time.gmtime(quando)
    ora, giorno = time.strftime("%H%M%S.00", t), time.strftime("%d%m%y", t)
    dove = f"{_gradi(lat, 2)},{'N' if lat >= 0 else 'S'},{_gradi(lon, 3)},{'E' if lon >= 0 else 'W'}" if trovato else ",,,"
    r = [_frase(f"GPRMC,{ora},{'A' if trovato else 'V'},{dove},{nodi:.1f},{rotta:.1f},{giorno},,"),
         _frase(f"GPGGA,{ora},{dove},{1 if trovato else 0},{len(SATELLITI) if trovato else 0:02d},1.2,{quota:.1f},M,47.0,M,,"),
         _frase("GPGSA,A," + ("3," + ",".join(f"{s[0]:02d}" for s in SATELLITI) + "," * (12 - len(SATELLITI)) + ",2.1,1.2,1.7" if trovato else "1" + "," * 15))]
    n = math.ceil(len(SATELLITI) / 4)
    for i in range(n):
        r.append(_frase(f"GPGSV,{n},{i + 1},{len(SATELLITI):02d}," + ",".join(f"{p:02d},{e:02d},{a:03d},{q:02d}" for p, e, a, q in SATELLITI[i * 4:i * 4 + 4])))
    return "".join(r)


if __name__ == "__main__":
    s = socket.socket(socket.AF_UNIX)
    s.connect(sys.argv[1])
    lat, lon = (float(sys.argv[2]), float(sys.argv[3])) if len(sys.argv) > 3 else (45.4642, 9.19)
    n = 0
    while True:
        s.sendall(frasi(lat, lon, n > 5).encode())
        n += 1
        time.sleep(1)
