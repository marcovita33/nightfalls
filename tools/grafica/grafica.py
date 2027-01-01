"""Crea caratteri, logo e icone di Nightfalls. Uso: python3 grafica.py logo.jpeg cartella-font icone.png app/res/grafica
icone.png viene da tools/grafica/icone.html: una riga di icone bianche su nero, alte 108 punti."""
import sys,struct
from PIL import Image,ImageDraw,ImageFont
logo,font,icone,out=sys.argv[1:5]
SET=''.join(map(chr,range(32,127)))+'\x01\x02\x03'+''.join(map(chr,range(0xA1,0x100)))+'√'
VERO={'\x01':'’','\x02':'…','\x03':'€'}
COL=[(241,243,232),(185,255,0),(0,0,0),(163,171,143)]
for nome,peso,dim,set_ in(("testo","SemiBold",23,SET),("medio","SemiBold",27,SET),("titolo","Bold",31,SET),("numeri","Bold",58,"0123456789.,:-+×÷/%^()√ kmseontacdipx?")):
    f=ImageFont.truetype(f"{font}/BarlowCondensed-{peso}.ttf",dim);a,d=f.getmetrics();h=a+d
    c=[VERO.get(x,x) for x in set_];w=[max(1,round(f.getlength(x))) for x in c];m=Image.new('L',(sum(w)+4*len(w),h));dr=ImageDraw.Draw(m);x=0
    for k,q in zip(c,w):
        if k=='√':  # manca nel carattere
            y=h*.3;b=a;dr.line([(x+1,b-h*.22),(x+q*.3,b),(x+q*.62,y),(x+q-1,y)],fill=255,width=max(3,dim//8),joint='curve')
        else:dr.text((x,0),k,font=f,fill=255)
        x+=q+4
    for i,k in enumerate(COL):
        im=Image.new('RGBA',m.size,k+(0,));im.putalpha(m);im.save(f"{out}/{nome}{i}.png")
    s=set_.replace('\x01','\u2019').replace('\x02','\u2026').replace('\x03','\u20ac').encode();open(f"{out}/{nome}.dat","wb").write(struct.pack(">H",len(s))+s+bytes([h])+bytes(w))
src=Image.open(logo).convert('RGB')
def taglia(box,w):
    c=src.crop(box);return c.resize((w,round(c.height*w/c.width)),Image.LANCZOS)
taglia((180,277,1180,484),328).quantize(32).save(f"{out}/logo.png")
i=taglia((180,277,393,479),88);q=Image.new('RGB',(88,88));q.paste(i,(0,(88-i.height)//2));q.quantize(32).save(f"{out}/icona.png")
m=Image.open(icone).convert('L');n=m.width//108
for j,k in enumerate((COL[1],COL[0],COL[2])):
    for s,d in(('p',30),('g',54)):
        a=Image.new('L',(n*d,d))
        for z in range(n):a.paste(m.crop((z*108,0,z*108+108,108)).resize((d,d),Image.LANCZOS),(z*d,0))
        im=Image.new('RGBA',a.size,k+(0,));im.putalpha(a);im.save(f"{out}/icone{j}{s}.png")
