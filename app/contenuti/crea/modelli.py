"""Modelli da cui si parte per creare un'app sul telefono. Li controlla e li scrive tools/jar/crea.py."""
FERMO,LATI,SUGIU,CASO,INSEGUE,CADE=range(6)
LIBERO,MURO,SPINGI,PORTA=range(4)
NIENTE,PRENDI,MALE,VITA,USCITA,MOLLA,POSTO=range(7)
TUTTO,ESCI,COLPISCI,RESISTI,PUNTI,CASSE=range(6)
TESTO,NUMERO,DATA,SINO,SCELTA,CONTO,LEGATO=range(7)

def cosa(nome,figura=None,muove=FERMO,veloce=1,blocca=LIBERO,tocco=NIENTE,punti=0,colpibile=0,serve="",dice=""):
    return dict(nome=nome,figura=figura or nome,muove=muove,veloce=veloce,blocca=blocca,tocco=tocco,punti=punti,colpibile=colpibile,serve=serve,dice=dice)

MURO_=cosa("Muro","Mattoni",blocca=MURO)
MONETA=cosa("Moneta",tocco=PRENDI,punti=1)
CUORE=cosa("Cuore",tocco=VITA)
BANDIERA=cosa("Uscita","Bandiera",tocco=USCITA)
CHIAVE=cosa("Chiave",tocco=PRENDI)
PORTA_=cosa("Porta",blocca=PORTA,serve="Chiave")

# Oggetti pronti da aggiungere a qualsiasi gioco.
PRONTI=[MURO_,cosa("Roccia",blocca=MURO),cosa("Terreno","Erba e terra",blocca=MURO),cosa("Albero",blocca=MURO),MONETA,cosa("Gemma",tocco=PRENDI,punti=5),cosa("Mela",tocco=PRENDI,punti=2),CUORE,CHIAVE,PORTA_,BANDIERA,
 cosa("Fantasma",muove=INSEGUE,veloce=0,tocco=MALE,punti=5,colpibile=1),cosa("Mostro",muove=LATI,veloce=0,tocco=MALE,punti=3,colpibile=1),cosa("Ragno",muove=SUGIU,tocco=MALE,punti=3,colpibile=1),cosa("Pipistrello",muove=CASO,tocco=MALE,punti=4,colpibile=1),
 cosa("Spine",tocco=MALE),cosa("Fuoco",tocco=MALE),cosa("Meteorite",muove=CADE,tocco=MALE,punti=1,colpibile=1),cosa("Mela che cade","Mela",muove=CADE,tocco=PRENDI,punti=1),
 cosa("Cassa",blocca=SPINGI),cosa("Posto","Croce a terra",tocco=POSTO),cosa("Molla",tocco=MOLLA),cosa("Pedana","Metallo",muove=LATI,veloce=0,blocca=MURO),
 cosa("Cartello",dice="Scrivi qui che cosa dice il cartello."),cosa("Persona",blocca=MURO,dice="Ciao! Scrivi qui che cosa dico."),cosa("Cespuglio")]

GIOCHI=[
dict(nome="Labirinto",spiega="Prendi le gemme e scappa dai fantasmi",parole="labirinto fantasma fantasmi pacman corridoi gemme scappare",figura="Fantasma",
 inizio="Prendi tutte le gemme. La chiave apre la porta.",vite=3,scopo=TUTTO,sfondo=1,
 cose=[cosa("Eroe","Ragazza"),MURO_,cosa("Gemma",tocco=PRENDI,punti=5),cosa("Fantasma",muove=INSEGUE,veloce=0,tocco=MALE),CHIAVE,PORTA_,CUORE,cosa("Topo",muove=CASO,veloce=0,tocco=MALE)],
 # A eroe, B muro, C gemma, D fantasma, E chiave, F porta, G cuore, H topo
 livelli=["""
BBBBBBBBBB
BA..B...CB
B.B.B.BB.B
B.B...B..B
B.BBB.B.BB
B...B....B
BB.BB.BB.B
BC....B..B
B.BBBBB.BB
B.B..C.HEB
BGBC.BBB.B
BBBBBBBBBB""","""
BBBBBBBBBBBBBBBBBBBB
BA....B.....C.B...CB
B.BBB.B.BBBB..B.BB.B
B.B.....B....BB.B..B
B.B.BBB.B.BB....B.BB
B...B.C.B..BBBB.B..B
BBB.BBB.BB....B...BB
BC....B....BB.BBB..B
B.BBB.BBBB.B....BB.B
B.B.E....B.B.BB..H.B
B.D.BBBB...B.BCFC.DB
BBBBBBBBBBBBBBBBBBBB"""]),
dict(nome="Salta e corri",spiega="Piattaforme, monete e mostri da saltare",parole="piattaforme piattaforma salta saltare mario corri correre",figura="Eroe",
 inizio="Arriva alla bandiera. Salta in testa ai mostri per eliminarli.",lato=1,vite=5,scopo=ESCI,sfondo=2,salto=1,
 cose=[cosa("Eroe"),cosa("Terreno","Erba e terra",blocca=MURO),cosa("Terra",blocca=MURO),cosa("Mattoni",blocca=MURO),MONETA,cosa("Mostro",muove=LATI,veloce=0,tocco=MALE,punti=3,colpibile=1),cosa("Spine",tocco=MALE),cosa("Molla",tocco=MOLLA),BANDIERA,CUORE,cosa("Pedana","Metallo",muove=LATI,veloce=0,blocca=MURO)],
 # A eroe, B terreno, C terra, D mattoni, E moneta, F mostro, G spine, H molla, I uscita, J cuore, K pedana
 livelli=["""
........................................
........................................
........................................
..............................EE........
..........................J...DD........
.........E.E..............D.............
.........DDD....EE......D............E..
.............E.DDDD...EE............DDD.
......E.....DD.........................I
.A.E.....F.......F.E....F..E.GG..F.H...B
BBBBBBBBBBBB..BBBBBBB..BBBBBBBBBBBBBBBBC
CCCCCCCCCCCC..CCCCCCC..CCCCCCCCCCCCCCCCC""","""
........................................
........................................
....E.E.................................
....DDD.................................
........DD...........E.E................
...........D........DDDDD.......E.......
.EE.........DD...................D......
.DD..H............E...........DD....EE..
.....DD........E.............D......DD.I
.A......F..E............F..E....GG.....B
BBBBBBBBBBBB.......K......BBBBBBBBBB..BC
CCCCCCCCCCCCGGGGGGGGGGGGGGCCCCCCCCCC..CC"""]),
dict(nome="Pioggia di mele",spiega="Prendi le mele, evita le bombe",parole="mele cadono prendere cestino pioggia schivare schiva evita bombe",figura="Mela",
 inizio="Prendi 25 mele. Se tocchi una bomba perdi una vita.",lato=1,vite=3,scopo=PUNTI,quanti=25,sfondo=3,salto=0,
 cose=[cosa("Eroe","Gatto",veloce=2),cosa("Terreno","Erba e terra",blocca=MURO),cosa("Mela",muove=CADE,veloce=1,tocco=PRENDI,punti=1),cosa("Bomba",muove=CADE,veloce=1,tocco=MALE),cosa("Stella",muove=CADE,veloce=2,tocco=PRENDI,punti=3)],
 # A eroe, B terreno, C mela, D bomba, E stella
 livelli=["""
C......C..
....D.....
..........
.C......E.
..........
.......D..
...C......
..........
..........
..........
....A.....
BBBBBBBBBB"""]),
dict(nome="Invasori",spiega="La tua astronave contro gli alieni",parole="spara sparare alieni astronave spazio invasori navicella guerra",figura="Alieno",
 inizio="L'astronave spara da sola. Elimina tutti gli alieni.",vite=3,scopo=COLPISCI,spara=2,sfondo=1,
 cose=[cosa("Eroe","Astronave"),cosa("Alieno",muove=LATI,veloce=0,tocco=MALE,punti=2,colpibile=1),cosa("Pipistrello",muove=CASO,veloce=1,tocco=MALE,punti=5,colpibile=1),cosa("Meteorite",muove=CADE,veloce=1,tocco=MALE,punti=1,colpibile=1),cosa("Roccia",blocca=MURO),CUORE],
 # A eroe, B alieno, C pipistrello, D meteorite, E roccia, F cuore
 livelli=["""
..........
.B..B..B..
..........
..B..B..B.
..........
.....D....
..........
.E..EE..E.
..........
..........
..........
.....A....""","""
.B.B.B.B..
..........
..C....C..
.B..B..B..
..........
D.......D.
..E....E..
..........
....F.....
..........
..........
.....A...."""]),
dict(nome="Casse",spiega="Rompicapo: spingi le casse al loro posto",parole="casse cassa spingi spingere sokoban rompicapo puzzle",figura="Cassa",
 inizio="Spingi ogni cassa su una croce. Le casse si spingono soltanto. Se resti bloccato: pausa, poi Rifai.",vite=1,scopo=CASSE,sfondo=4,
 cose=[cosa("Eroe"),cosa("Muro","Roccia",blocca=MURO),cosa("Cassa",blocca=SPINGI),cosa("Posto","Croce a terra",tocco=POSTO)],
 # A eroe, B muro, C cassa, D posto
 livelli=["""
BBBBBBBBBB
BBBBBBBBBB
BBBBBBBBBB
BB......BB
BB..C...BB
BBA...D.BB
BB..C...BB
BB....D.BB
BBBBBBBBBB
BBBBBBBBBB
BBBBBBBBBB
BBBBBBBBBB""","""
BBBBBBBBBB
BBBBBBBBBB
BB..BBBBBB
BBAC.....B
BB...B...B
BBB.BB.D.B
BB...C.D.B
BB...B...B
BB..C..D.B
BBBBBBBBBB
BBBBBBBBBB
BBBBBBBBBB""","""
BBBBBBBBBB
BBBBBBBBBB
B...BB...B
B.C....C.B
B..D..D..B
BB..A..BBB
BBB....C.B
BBBBD....B
BBBBBBBBBB
BBBBBBBBBB
BBBBBBBBBB
BBBBBBBBBB"""]),
dict(nome="Avventura",spiega="Parla con le persone e trova la strada",parole="avventura storia parla parlare missione racconto esplorare",figura="Persona",
 inizio="Il villaggio è al buio. Trova la lampada e torna a casa.",vite=3,scopo=TUTTO,sfondo=3,
 cose=[cosa("Eroe","Ragazza"),cosa("Albero",blocca=MURO),cosa("Muro","Mattoni",blocca=MURO),cosa("Lampada","Stella",tocco=PRENDI,punti=10,dice="Hai trovato la lampada! Ora torna a casa."),cosa("Chiave",tocco=PRENDI,dice="Una vecchia chiave. Forse apre la torre."),
  cosa("Porta",blocca=PORTA,serve="Chiave",dice="La torre è chiusa. Serve una chiave."),cosa("Nonno","Persona",blocca=MURO,dice="La lampada è nella torre a est. Ho perso la chiave vicino al lago, a sud."),cosa("Ragno",muove=SUGIU,veloce=0,tocco=MALE),cosa("Lago","Acqua",blocca=MURO),cosa("Casa",tocco=USCITA,blocca=MURO),cosa("Cartello",dice="A est la torre, a sud il lago. Attenti ai ragni."),cosa("Topo",muove=CASO,veloce=0,tocco=MALE)],
 # A eroe, B albero, C muro, D lampada, E chiave, F porta, G nonno, H ragno, I lago, J casa, K cartello, L topo
 livelli=["""
BBBBBBBBBBBBBBBBBBBB
BJ......B......CCCCB
BA..G...B..H...C..CB
B.......B......C.D.B
B..B......B....C..CB
B.......K......CFCCB
BB.BB..B.......H...B
B......B..B........B
B.II...B.....B.....B
BIIIII....L......B.B
B.III..E..B........B
BBBBBBBBBBBBBBBBBBBB"""]),
dict(nome="Gioco nuovo, dall'alto",spiega="Campo vuoto, si va in ogni direzione",parole="",figura="Eroe",inizio="",vite=3,scopo=TUTTO,sfondo=0,
 cose=[cosa("Eroe"),MURO_,MONETA,cosa("Mostro",muove=LATI,veloce=0,tocco=MALE,punti=3,colpibile=1),CUORE,BANDIERA],
 livelli=["""
..........
..........
..........
.....C....
..........
..........
..........
..........
..........
.A........
..........
.........."""]),
dict(nome="Gioco nuovo, di lato",spiega="Campo vuoto, si salta e si cade",parole="",figura="Eroe",inizio="",lato=1,vite=3,scopo=ESCI,sfondo=2,
 cose=[cosa("Eroe"),cosa("Terreno","Erba e terra",blocca=MURO),MONETA,cosa("Mostro",muove=LATI,veloce=0,tocco=MALE,punti=3,colpibile=1),cosa("Spine",tocco=MALE),BANDIERA],
 livelli=["""
..........
..........
..........
..........
..........
..........
..........
..........
..........
.A......F.
BBBBBBBBBB
BBBBBBBBBB"""]),
]
def c(tipo,nome,extra=""):return (tipo,nome,extra)
GESTIONALI=[
dict(nome="Spese",spiega="Entrate, uscite e saldo per categoria",parole="spese spesa soldi entrate uscite bilancio budget conti cassa",figura="Soldi",ordine=5,
 campi=[c(TESTO,"Che cosa"),c(NUMERO,"Entrata","€"),c(DATA,"Data"),c(NUMERO,"Uscita","€"),c(SCELTA,"Categoria","Cibo|Casa|Auto|Salute|Lavoro|Altro"),c(CONTO,"Saldo","#1|-|#3|€")]),
dict(nome="Magazzino",spiega="Pezzi, prezzo, valore e dove stanno",parole="magazzino negozio merce prodotti inventario articoli pezzi scaffale",figura="Scatola",ordine=0,
 campi=[c(TESTO,"Articolo"),c(NUMERO,"Quantità","pezzi"),c(NUMERO,"Prezzo","€"),c(TESTO,"Dove"),c(CONTO,"Valore","#1|*|#2|€")]),
dict(nome="Clienti",spiega="Rubrica con telefono, indirizzo e note",parole="clienti cliente rubrica contatti persone soci iscritti",figura="Gente",ordine=0,
 campi=[c(TESTO,"Nome"),c(TESTO,"Telefono"),c(TESTO,"Indirizzo"),c(TESTO,"Note")]),
dict(nome="Ordini",spiega="Collegati ai clienti, con totale e pagato",parole="ordini ordine vendite vendita lavori fatture consegne preventivi",figura="Foglietto",ordine=5,
 campi=[c(TESTO,"Che cosa"),c(LEGATO,"Cliente","Clienti"),c(DATA,"Data"),c(NUMERO,"Quantità",""),c(NUMERO,"Prezzo","€"),c(CONTO,"Totale","#3|*|#4|€"),c(SINO,"Pagato")]),
dict(nome="Prestiti e scambi",spiega="Chi ha che cosa, e se è tornata",parole="prestiti prestito scambi scambio baratto debiti crediti prestato",figura="Libro",ordine=7,
 campi=[c(TESTO,"Che cosa"),c(TESTO,"Con chi"),c(SCELTA,"Verso","Dato|Ricevuto"),c(DATA,"Data"),c(NUMERO,"Valore","€"),c(SINO,"Restituito")]),
dict(nome="Cure",spiega="Chi sta male, sintomi, farmaco e dose",parole="cure malati malato pazienti paziente farmaci medicine febbre salute",figura="Croce rossa",ordine=3,
 campi=[c(TESTO,"Chi"),c(DATA,"Data"),c(TESTO,"Ora"),c(NUMERO,"Temperatura","°C"),c(TESTO,"Sintomi"),c(TESTO,"Farmaco e dose")]),
dict(nome="Turni",spiega="Chi fa che cosa e quando",parole="turni turno guardia lavoro ore compiti orari presenze",figura="Calendario",ordine=2,
 campi=[c(TESTO,"Chi"),c(DATA,"Giorno"),c(SCELTA,"Turno","Mattina|Pomeriggio|Notte"),c(TESTO,"Compito"),c(NUMERO,"Ore","ore"),c(SINO,"Fatto")]),
dict(nome="Orto",spiega="Semine, raccolto e quanto ha reso",parole="orto semi semina raccolto piante giardino campo coltivare",figura="Pianta",ordine=0,
 campi=[c(TESTO,"Pianta"),c(TESTO,"Dove"),c(DATA,"Seminata il"),c(NUMERO,"Raccolto","kg"),c(TESTO,"Note")]),
dict(nome="Rifornimenti",spiega="Litri, costo al litro e chilometri",parole="benzina gasolio carburante auto moto rifornimenti rifornimento veicolo furgone",figura="Tanica",ordine=3,
 campi=[c(TESTO,"Veicolo"),c(DATA,"Data"),c(NUMERO,"Litri","litri"),c(NUMERO,"Costo","€"),c(NUMERO,"Chilometri","km"),c(CONTO,"Al litro","#3|/|#2|€")]),
]
