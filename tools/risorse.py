"""Crea caratteri, logo, icona e tessera di prova. Uso: python3 risorse.py logo.jpeg cartella-font uscita"""
import sys,struct,random,math
from PIL import Image,ImageDraw,ImageFont
logo,font,out=sys.argv[1:4]
SET=" !\"%'()*+,-./0123456789:;<=>?ABCDEFGHIJKLMNOPQRSTUVWXYZ_abcdefghijklmnopqrstuvwxyz$àèéìòùÀÈ’«»°·"
COL=[(241,243,232),(185,255,0),(0,0,0),(163,171,143)]
for nome,peso,dim in(("testo","SemiBold",23),("titolo","Bold",31)):
    f=ImageFont.truetype(f"{font}/BarlowCondensed-{peso}.ttf",dim);a,d=f.getmetrics();h=a+d
    w=[max(1,round(f.getlength(c))+(1 if c!=' ' else 0)) for c in SET];m=Image.new('L',(sum(w)+4*len(w),h));dr=ImageDraw.Draw(m);x=0  # 4 px fra le lettere
    for c,q in zip(SET,w):dr.text((x,0),c,font=f,fill=255);x+=q+4
    for i,c in enumerate(COL):
        im=Image.new('RGBA',m.size,c+(0,));im.putalpha(m);im.save(f"{out}/{nome}{i}.png")
    s=SET.encode();open(f"{out}/{nome}.dat","wb").write(struct.pack(">H",len(s))+s+bytes([h])+bytes(w))
src=Image.open(logo).convert('RGB')
def taglia(box,w):
    c=src.crop(box);h=round(c.height*w/c.width);return c.resize((w,h),Image.LANCZOS)
taglia((180,277,1180,484),328).quantize(32).save(f"{out}/logo.png")
i=taglia((180,277,393,479),88);q=Image.new('RGB',(88,88));q.paste(i,(0,(88-i.height)//2));q.quantize(32).save(f"{out}/icona.png")
# Tessera finta: solo per misurare la velocità, non è una mappa.
r=random.Random(5230);t=Image.new('RGB',(512,512));d=ImageDraw.Draw(t)
for k in range(40):
    x,y,a=r.random()*512,r.random()*512,r.random()*6;p=[(x,y)]
    for _ in range(30):a+=r.uniform(-.3,.3);x+=math.cos(a)*24;y+=math.sin(a)*24;p.append((x,y))
    d.line(p,fill=(185,255,0) if k<6 else (110,130,60),width=8 if k<6 else 3)
t.resize((256,256),Image.LANCZOS).quantize(16).save(f"{out}/tessera.png",optimize=True)
