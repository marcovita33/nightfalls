"""Dalle voci di Wikipedia scelte ricava testo pulito e fatti brevi. Uso: voci.py sel.jsonl voci.jsonl
Ogni riga prodotta: [titolo, altri nomi, testo, fatti {etichetta: testo}, medica]"""
import sys,re,json,multiprocessing as mp
import orjson
MESI='gennaio febbraio marzo aprile maggio giugno luglio agosto settembre ottobre novembre dicembre'.split()
TESTA=re.compile(r"^(La neutralità di questa voce.*?(discussione\.|Wikipedia\.)|Motivo: [^.]*\.|Questa voce .{3,160}? è solo un abbozzo\.|Contribuisci a migliorarla[^.]*\.|Per favore[^.]*\.|Sebbene vi siano[^.]*\.|Per contribuire, correggi[^.]*\.|Non rimuovere questo avviso[^.]*\.|Disambiguazione - .*?\(disambigua\)\.|Disambiguazione - .*?vedi [^.]*\.|Le informazioni riportate non sono consigli medici.*?avvertenze\.|Questa voce o sezione .*?(uso delle fonti\.|progetto di riferimento\.|Wikipedia\.)|Questa voce o sezione [^.]*\.|Puoi migliorare questa voce[^.]*\.|Commento: [^.]*\.|Segui i suggerimenti[^.]*\.|Voce principale: [^.]*\.|[\"«][^.]{1,80}rimanda qui\.( Se stai cercando[^.]*\.)?|Se stai cercando[^.]*\.|Nota disambigua[^.]*\.)\s*")
DENTRO=re.compile(r"Lo stesso argomento in dettaglio: .*?(?<=[a-zà-ù)\d])\.(?= [A-ZÈ]|$)|Le informazioni riportate non sono consigli medici.*?avvertenze\.|Puoi migliorare questa voce[^.]*\.|Questa voce o sezione [^.]*\.|Segui i suggerimenti[^.]*\.|\[senza fonte\]|\[[^\]]{0,25}\]|\((AFI|IPA|pronuncia)[^)]*\)")
def pari(t):
    """Toglie le parentesi con caratteri che il telefono non mostra o rumore di pronuncia."""
    def f(m):
        s=m.group(0)
        if re.search(r'AFI|ascolta|pronuncia|\?,|\?\)',s) or any(ord(c)>0x24f and c not in '’‘“”–—…€−√×' for c in s):
            d=re.findall(r'[^;,()]*\b\d{3,4}\b[^;,()]*',s) if re.search(r'\d{1,2}º? (%s) \d'%'|'.join(MESI),s) else []
            k=[x.strip(' ;,') for x in re.split(r';',s[1:-1]) if re.search(r'\d{3,4}',x) and all(ord(c)<0x250 or c in '’–—' for c in x) and 'AFI' not in x]
            return '('+'; '.join(k)+')' if k and d else ''
        return s
    for _ in range(2):t=re.sub(r'\((?:[^()]|\([^()]*\))*\)',f,t)
    return t
OK=set('’‘“”–—…€−√×°')
def netto(t):
    while True:
        n=TESTA.sub('',t,count=1)
        if n==t:break
        t=n
    t=t.replace('\u200b','').replace('\xa0',' ').replace('\u202f',' ').replace('\u2009',' ').replace('\u00ad','')
    t=DENTRO.sub('',pari(t));t=re.sub(r'(?<=\d) (?=\d{3}\b)','.',t)
    t=t.replace('“','"').replace('”','"').replace('’',"'").replace('‘',"'").replace('–','-').replace('—','-').replace('−','-').replace('…','...').replace('×','x')
    t=''.join(c if ord(c)<0x100 or c in '€√' else SOST.get(c,'') for c in t)
    t=re.sub(r'\(\s*[;,.\s]*\)','',t);t=re.sub(r'\(\s*[;,]\s*','(',t);t=re.sub(r'\s+([,.;:)])',r'\1',t);t=re.sub(r'"\s*"','',t)
    return re.sub(r'\.\.(?!\.)','.',re.sub(r'\s+',' ',t).replace('...','\x01')).replace('\x01','...').strip()
import unicodedata
SOST={}
for k in range(0x100,0x2000):
    d=unicodedata.normalize('NFD',chr(k))[0]
    if ord(d)<128:SOST[chr(k)]=d
SOST.update({'ł':'l','Ł':'L','đ':'d','Đ':'D','ı':'i','œ':'oe','Œ':'OE','ħ':'h','₂':'2','₃':'3','₄':'4','₁':'1','₅':'5','₆':'6','₀':'0','₇':'7','₈':'8','₉':'9','→':'>','≈':'circa ','•':'-','′':"'",'″':'"','π':'pi','α':'alfa','β':'beta','γ':'gamma','μ':'µ','Ω':'ohm','≤':'<=','≥':'>='})
SIGLE=re.compile(r'(?:\b(?:[A-Za-z]|dott|sig|prof|ing|ca|cfr|es|ecc|pag|vol|St|Dr|Mr|Jr|art|nn|lett|lat|ted|ingl|gr|fr|sec|cit|op|ed|Mt|Gen|cm|km|kg|max|min|tel|Ss|Sig|Dott|Prof|Mons|[aA]v|dC|aC|C)|\d)$')
def frasi(t):
    o=[];i=0
    for m in re.finditer(r'[.!?]["»)]*\s+(?=["«(]?[A-ZÈÀÉÌÒÙ0-9])',t):
        p=t[i:m.start()]
        if t[m.start()]=='.' and SIGLE.search(p) and not re.search(r'\d{2,}$| [a-z]{1,2}\d*$',p) :continue
        o.append(t[i:m.end()].strip());i=m.end()
    if t[i:].strip():o.append(t[i:].strip())
    return o
NOBOX=('cita','nota disambigua','torna','vedi','f','nd','a','o','p','c','s','t','w','avvisounicode','organizzare','citazione','infobox ordine','quote','voce principale','da aggiornare','film immagini')
def scatola(s):
    s=re.sub(r'<!--.*?-->|<ref[^>/]*/>|<ref.*?</ref>','',s,flags=re.S);best=(None,{})
    for m in re.finditer(r'\{\{\s*([^|{}\n]+?)\s*(?=\n?\s*\|)',s):
        nome=m.group(1).strip().lower().replace('_',' ')
        if nome.split()[0]=='cita' or nome in NOBOX:continue
        j=m.end();d=2;q=0;cur=[];parti=[]
        while j<len(s):
            c=s[j:j+2]
            if c=='{{':d+=2;cur.append(c);j+=2;continue
            if c=='}}':
                d-=2;j+=2
                if d<=0:break
                cur.append(c);continue
            if c=='[[':q+=1;cur.append(c);j+=2;continue
            if c==']]':q-=1;cur.append(c);j+=2;continue
            if s[j]=='|' and d==2 and q<=0:parti.append(''.join(cur));cur=[];j+=1;continue
            cur.append(s[j]);j+=1
        parti.append(''.join(cur));o={}
        for p in parti:
            if '=' in p:
                a,b=p.split('=',1);b=b.strip()
                if b:o[a.strip().lower().replace('_',' ')]=b
        if len(o)>=4 and len(o)>len(best[1])*3:best=(nome,o)
        if nome=='bio':return nome,o
    return best
PAESI=dict(ITA='Italia',FRA='Francia',DEU='Germania',CHE='Svizzera',AUT='Austria',ESP='Spagna',GBR='Regno Unito',USA='Stati Uniti',JPN='Giappone',CHN='Cina',RUS='Russia',PRT='Portogallo',GRC='Grecia',BEL='Belgio',NLD='Paesi Bassi',POL='Polonia',CAN='Canada',BRA='Brasile',ARG='Argentina',AUS='Australia',IND='India',MEX='Messico',TUR='Turchia',EGY='Egitto',SWE='Svezia',NOR='Norvegia',DNK='Danimarca',FIN='Finlandia',IRL='Irlanda',HRV='Croazia',SVN='Slovenia',NZL='Nuova Zelanda',NPL='Nepal',IDN='Indonesia',CHL='Cile',PER='Perù',UKR='Ucraina',ROU='Romania',HUN='Ungheria',CZE='Repubblica Ceca',ALB='Albania',MAR='Marocco',TUN='Tunisia',ZAF='Sudafrica',KEN='Kenya',TZA='Tanzania',PAK='Pakistan',ISL='Islanda')
def val(v,mx=170):
    v=re.sub(r'<!--.*?-->|<ref[^>/]*/>|<ref.*?(</ref>|$)|\[\[(File|Immagine):[^\]]*\]\]','',v,flags=re.S|re.I)
    v=re.sub(r'<br\s*/?>|\n\s*\*?',', ',v)
    v=re.sub(r'\{\{\s*(?:M|formatnum|TA|nowrap|small|unità)\s*[|:]\s*([^{}|]*)(?:\|\s*(?:ul?|unità)\s*=\s*([^{}|]*)|\|[^{}]*)*\}\}',lambda m:m.group(1)+(' '+m.group(2) if m.group(2) else ''),v,flags=re.I)
    v=re.sub(r'\{\{\s*([A-Z]{3})\s*\}\}',lambda m:PAESI.get(m.group(1),''),v)
    for _ in range(3):v=re.sub(r'\{\{[^{}]*\}\}','',v)
    if '{{' in v or '}}' in v or '[[File' in v:v=v.split('{{')[0]
    v=re.sub(r'\[\[(?:[^\]|]*\|)?([^\]]*)\]\]',r'\1',v);v=re.sub(r'<[^>]*>|\[https?:\S*\s*|\'\'+|\]','',v).replace('&nbsp;',' ').replace('&minus;','-')
    v=netto(v);v=re.sub(r'(?:,\s*){2,}|(?<!\d),(?=\S)',', ',v).strip(' ,;:')
    if v in PAESI:v=PAESI[v]
    v=v.rstrip('.') if v.endswith('a.C.') else v
    if len(v)>mx:
        k=v.rfind(',',0,mx);v=v[:k] if k>mx//2 else ''
    return '' if re.search(r'[{}|=]|https?:',v) else v
def num(v,u=''):
    v=val(v,40)
    m=re.fullmatch(r'(\d+)[.](\d{1,2})',v)
    if m:v=m.group(1)+','+m.group(2)
    if re.fullmatch(r'\d{4,}(,\d+)?',v):
        a,*b=v.split(',');v=f'{int(a):,}'.replace(',','.')+(','+b[0] if b else '')
    if re.fullmatch(r'[\d.,\s]+',v):v+=u
    return v if re.fullmatch(r'[\d.,]+( ?[^\d,]{1,25})?(\([^)]*\))?',v) else ''
def data(gm,a):
    gm,a=val(gm or '',30),val(a or '',30);return (('il ' if re.match(r'\d',gm) else '')+gm+' '+a if gm else 'nel '+a) if a else ''
SEMPLICI={ # etichetta: parametri possibili (N:unità = numero)
'capitale':['capitale','capitale principale','capoluogo'],'abitanti':['abitanti#','popolazionetotale#','popolazione#'],'superficie':['superficie# km²','superficietotale# km²','superficie km2# km²'],
'altezza':['altezza# m','altitudine# m'],'lunghezza':['lunghezza# km'],'profondità':['profondità# m'],'portata':['portata# m³/s'],
'valuta':['valuta','moneta'],'lingua':['lingua','lingue','lingua ufficiale'],'continente':['continente'],'confini':['confini','divisioni confinanti'],'governo':['governo'],'presidente':['presidente'],
'sindaco':['amministratore locale'],'patrono':['patrono'],'festivo':['festivo'],'nome abitanti':['nome abitanti','nomeabitanti'],'prefisso':['prefisso','prefisso telefonico','telefono'],'cap':['codice postale','cap'],
'fondazione':['data fondazione','fondazione','annofondazione','datafondazione','indipendenza'],'fondatore':['fondatori','fondatore'],'sede':['sede'],'settore':['settore'],
'regista':['regista'],'uscita':['anno uscita','annoorig','anno prima visione'],'attori':['attori'],'autore':['autore','artista','soggetto'],
'dove':['ubicazione','luogo'],'architetto':['architetto','progetto','progettista'],'costruzione':['periodo costruzione','iniziocostr'],'formula':['formula','formula bruta'],
'data':['data'],'esito':['esito'],'nasce':['nasce'],'sfocia':['sfocia'],'bacino':['bacino'],'affluenti':['affluenti'],'stadio':['stadio'],'colori':['colori'],'allenatore':['allenatore'],
'ricorrenza':['ricorrenza'],'protettore':['patrono di'],'predecessore':['predecessore'],'successore':['successore'],'padre':['padre'],'madre':['madre'],'coniuge':['consorte','coniuge 1','coniuge'],'figli':['figli'],
'regno':['inizio regno'],'velocità':['velocità max','velocità'],'peso':['peso','peso a vuoto'],'ingredienti':['ingredienti'],'inno':['inno'],'fusione':['temperatura di fusione','punto fusione'],'ebollizione':['temperatura di ebollizione','punto ebollizione'],
'simbolo':['simbolo'],'numero atomico':['numero atomico'],'vittime':['vittime'],'genere':['genere'],'religione':['religione'],'catena':['catenamontuosa'],'prima salita':['dataprimasalita'],
'detentore':['detentore','vincitore'],'diametro':['diametro eq','raggio medio'],'massa':['massa'],'periodo orbitale':['periodo orbitale'],'gruppo':['gruppo'],'colore':[]}
def fatti(t,o):
    r={}
    if t is None:return r
    f=o.get('sesso','M').strip().upper().startswith('F')
    if t=='bio':
        n=data(o.get('giornomesenascita'),o.get('annonascita'));l=val(o.get('luogonascita',''),50)
        if n or l:r['nato']=('Nata' if f else 'Nato')+(' a '+l if l else '')+(' '+n if n else '')+'.'
        try:
            g,m=o['giornomesenascita'].replace('º','').split()[:2];nn=(int(o['annonascita']),MESI.index(m.lower())+1,int(g))
        except Exception:nn=None
        d=data(o.get('giornomesemorte'),o.get('annomorte'));l=val(o.get('luogomorte',''),50)
        if d or l:
            e=''
            try:
                g,m=o['giornomesemorte'].replace('º','').split()[:2];dd=(int(o['annomorte']),MESI.index(m.lower())+1,int(g))
                e=dd[0]-nn[0]-(dd[1:]<nn[1:]);e=f', a {e} anni' if 0<e<125 else ''
            except Exception:e=''
            r['morto']=('Morta' if f else 'Morto')+(' a '+l if l else '')+(' '+d if d else '')+e+'.'
        elif nn and nn[0]>1905 and 'annomorte' not in o:r['eta']='%04d%02d%02d'%nn
        a=[val(o.get(k,''),40) for k in('attività','attività2','attività3')];a=[x for x in a if x]
        if a:r['attività']=', '.join(a)+(' '+val(o.get('nazionalità',''),30)).rstrip()+'.'
        return r
    if t in('monarca','aristocratico','papa della chiesa cattolica','militare'):
        f=False
        for k,e,v in(('nato','data di nascita','luogo di nascita'),('morto','data di morte','luogo di morte')):
            d=val(o.get(e,''),60);l=val(o.get(v,o.get('nato a' if k=='nato' else 'morto a','')),60)
            if re.search(r'\d',d):r[k]=('Nascita: ' if k=='nato' else 'Morte: ')+(l+', ' if l else '')+d+'.'
    if t=='carica pubblica' and 'carica' in o:
        c=val(o['carica'],120);i=val(o.get('mandatoinizio',''),40);e=val(o.get('mandatofine',''),40)
        if c:r['carica']=c[0].upper()+c[1:]+(f', dal {i}' if i else '')+(f' al {e}' if e else '')+'.'
    metri=t in('auto','auto1','aeromobile','veicolo militare','infobox nave','arma','moto-modello',"opera d'arte")
    for k,ps in SEMPLICI.items():
        if k in r or k in('superficie','velocità','massa','diametro','periodo orbitale') and ('massa' in o or 'periodo orbitale' in o or 'periodo orbitale siderale' in o or t=='satellite'):continue
        if k in('altezza','lunghezza','peso') and metri:continue
        if k=='altezza' and t in('sportivo','pornodivo','modello'):continue
        if k in('data','dove') and t not in('conflitto','incidente','elezioni',"opera d'arte",'impianto sportivo','edizione di competizione sportiva','trattato','film'):continue
        if k=='lunghezza' and t not in('fiume','strada','ponte',"massa d'acqua",'galleria'):continue
        if k=='simbolo' and 'numero atomico' not in o:continue
        if k in('gruppo','genere','massa') and t in('montagna','anatomia','composto chimico','gruppo'):continue
        if k=='sede' and t in('malattia',):continue
        if k=='autore' and t in('tassobox',):continue
        if k=='progetto' or k=='architetto' and t=='auto':continue
        for p in ps:
            u='';n='#' in p
            if n:p,u=p.split('#')
            if p in o:
                x=num(o[p],u) if n else val(o[p])
                if k=='fondazione' and x and not re.search(r'\d',x):x=''
                if k=='costruzione' and 'finecostr' in o and x:x+=' - '+val(o['finecostr'],30)
                if k=='regno' and 'fine regno' in o and x:x+=' - '+val(o['fine regno'],60)
                if k=='uscita' and 'annoorig' in o:x=val(o['annoorig'],20)
                if x and x!='vedi tutti' and len(x)>(0 if k in('simbolo','numero atomico') else 2):r[k]=x;break
    return r
def fai(l):
    x=orjson.loads(l);t=x[4];op=x[3] or ''
    tx=netto(t[:9000]);
    if len(tx)<60:return None
    tt=netto(x[1])
    if not tt:return None
    b=re.escape(re.sub(r' \(.*','',tt));m=re.search(r"(?:(?:Il|La|Lo|I|Gli|Le|Un|Una)(?: \w+)? |L')?"+b+r"\b[^.]{0,260}? (?:è|sono|fu|era|furono|vide|indica|erano|consiste)\b",tx[:1100])
    if m and m.start()>0:
        for k in re.finditer(r"(?:Il|La|Lo|I|Gli|Le|L'|Un|Una) ?"+b+r"\b",tx[:1100]):
            if tx[k.end():k.end()+1] in ',( ' and re.search(r"[)»\d.]\s*$",tx[:k.start()]):m=k
    if m and m.start()>0:
        prima=tx[:m.start()]
        if not re.search(r'\b(è|sono|fu|era|furono)\b',prima) or prima[0] in '«"(':tx=tx[m.start():]
    fr=frasi(tx);par=[];cur='';tot=0
    for s in fr:
        if len(s)<4:continue
        if tot+len(s)>6000:break
        tot+=len(s)
        if cur and len(cur)+len(s)>420:par.append(cur);cur=s
        else:cur=(cur+' '+s).strip()
    if cur:par.append(cur)
    if not par:return None
    n,o=scatola(x[6] or '')
    med='non sono consigli medici' in t or n in('malattia',) or any(re.search(r'malattie|medicin|farmac|sintom|patolog|chirurg|tossicol',c,re.I) for c in x[7][:12]) and n not in('bio','azienda','carica pubblica')
    fa=fatti(n,o);p0=par[0]
    D=r"(?:\d{1,2}º? (?:%s) )\d{3,4}(?: a\.C\.)?"%'|'.join(MESI)
    if 'nato' not in fa:
        m=re.search(r"\(([A-Z][^,;()\d]{2,40}), ("+D+r")(?: ?- ?([A-Z][^,;()\d]{2,40}), ("+D+r"))?\)",p0[:350])
        if m:
            f=bool(re.search(r'\bè stata\b|\bè una\b|\bfu una\b',p0));z='Nata' if f else 'Nato';fa['nato']=f'{z} a {m[1]} il {m[2]}.'
            if m[4]:
                e=int(re.search(r'\d{3,4}',m[4])[0])-int(re.search(r'\d{3,4}',m[2])[0]);A,B=[(MESI.index(q.split()[1]),int(q.split()[0].strip('º'))) for q in(m[2],m[4])];e-=B<A
                fa['morto']=('Morta' if f else 'Morto')+f' a {m[3]} il {m[4]}'+(f', a {e} anni' if 0<e<125 and 'a.C.' not in m[0] else '')+'.'
            elif int(m[2][-4:])>1905:q=m[2].split();fa['eta']='%s%02d%02d'%(q[2],MESI.index(q[1])+1,int(q[0].strip('º')))
    if 'abitanti' not in fa:
        m=re.search(r'\b(?:di|con|conta|ha)(?: circa)? ([\d.]+) (?:abitanti|residenti)',p0)
        if m:fa['abitanti']=m[1]
    if 'altezza' not in fa:
        m=re.search(r"\b(?:altezza|altitudine|quota|alt[oa])\b[^.\d]{0,25}([\d.]+(?:,\d+)?) (?:m|metri)\b",p0)
        if m and (n in('montagna','edificio civile','edificio','torre',None,'vulcano')):fa['altezza']=m[1]+' m'
    if 'lunghezza' not in fa and n=='fiume':
        m=re.search(r"([\d.]+(?:,\d+)?) (?:km|chilometri)\b(?! quadr|²)",p0)
        if m:fa['lunghezza']=m[1]+' km'
    fa={k:v.replace('a.C..','a.C.') for k,v in fa.items()}
    red=[]
    for r in x[2]:
        r=netto(r)
        if r and r!=x[1] and len(r)<60 and r not in red:red.append(r)
    return json.dumps([tt,red[:25],'\n'.join(par),fa,int(med)],ensure_ascii=False)
if __name__=='__main__':
    with mp.Pool(4) as p,open(sys.argv[2],'w') as f:
        n=0
        for r in p.imap(fai,open(sys.argv[1],'rb'),chunksize=200):
            if r:f.write(r+'\n');n+=1
    print(n,'voci')
