"""TeaVM, quando produce C, ignora «synchronized» scritto sul metodo ma rispetta i blocchi.
Qui ogni metodo sincronizzato diventa un metodo con dentro un blocco sincronizzato. Uso: blocchi.py file.java..."""
import re, sys

METODO = re.compile(r"\bsynchronized\s+(?=[\w<])")


def fine(s, i):
    """L'indice dopo la graffa che chiude quella in i, saltando testi e commenti."""
    n = 0
    while i < len(s):
        c = s[i]
        if c in "\"'":
            i += 1
            while s[i] != c:
                i += 2 if s[i] == "\\" else 1
        elif s.startswith("//", i):
            i = s.index("\n", i)
        elif s.startswith("/*", i):
            i = s.index("*/", i) + 1
        elif c == "{":
            n += 1
        elif c == "}":
            n -= 1
            if not n:
                return i + 1
        i += 1
    raise SystemExit("graffe non chiuse")


def cambia(s, classe):
    while True:
        m = METODO.search(s)
        if not m:
            return s
        a = s.index("{", m.end())
        z = fine(s, a)
        riga = s[max(s.rfind(x, 0, m.start()) for x in ";{}") + 1:a]
        su = classe + ".class" if re.search(r"\bstatic\b", riga) else "this"
        s = s[:m.start()] + s[m.end():a] + "{synchronized(" + su + ")" + s[a:z] + "}" + s[z:]


for f in sys.argv[1:]:
    s = open(f, encoding="utf-8").read()
    t = cambia(s, re.split(r"[/.]", f)[-2])
    if t != s:
        open(f, "w", encoding="utf-8").write(t)
