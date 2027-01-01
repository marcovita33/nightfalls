"""Mette il programma comune delle app create sul telefono in un solo file, che Fabbrica.java copia in ogni JAR nuovo.
Uso: python3 tools/jar/mini.py cartella-classi cartella-risorse uscita"""
import sys,os,struct,zlib
classi,res,out=sys.argv[1:4]
v=[]
for f in sorted(os.listdir(classi)):
    if f.endswith(".class"):v.append((f,open(f"{classi}/{f}","rb").read()))
assert any(n=="MiaApp.class" for n,_ in v)
for n in [f"{c}.dat" for c in("testo","medio","titolo","numeri")]+[f"{c}{i}.png" for c in("testo","medio","titolo","numeri") for i in range(4)]+[f"icone{i}p.png" for i in range(3)]:v.append((n,open(f"{res}/{n}","rb").read()))
o=struct.pack(">H",len(v))
for n,b in v:
    z=zlib.compressobj(9,zlib.DEFLATED,-15);c=z.compress(b)+z.flush();m=8
    if len(c)>=len(b):c,m=b,0
    k=n.encode();o+=struct.pack(">H",len(k))+k+struct.pack(">BIII",m,zlib.crc32(b),len(c),len(b))+c
open(out,"wb").write(o);print(f"Programma comune: {len(v)} file, {len(o)//1024} KB")
