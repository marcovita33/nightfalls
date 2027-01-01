# Miniature Italian offline assistant. Only original, synthetic examples.
import re,random,itertools
R=random.Random(5230)
def tok(s):
    return re.findall(r"[a-zàèéìòù]+|[.,?!';:]|[\d]+",s.lower().replace("’","'"))
qa=[]
def topic(q,a,b):
    qa.append((q.split('|'),a.split('|'),b.split('|')))
topic("gps|come funziona il gps|come trova la posizione il nokia|come funziona il ricevitore gps|cosa fa il gps|come mi localizza il telefono|il gps usa i satelliti|spiega gps",
      "I satelliti trasmettono la loro posizione e l'ora.|Il ricevitore ascolta i segnali inviati dai satelliti.",
      "Il Nokia combina i segnali per calcolare la tua posizione.|Il telefono ricava le coordinate confrontando i segnali ricevuti.|Il calcolo avviene sul telefono.")
topic("gps offline|il gps funziona senza internet|il gps va senza rete|serve la sim per il gps|gps senza sim|posso usare il gps senza dati|gps integrato senza connessione|come attivare il gps offline",
      "Per il GPS integrato puoi fare a meno di Internet.|Il ricevitore GPS può funzionare anche senza rete.",
      "Seleziona solo il GPS integrato e prova all'aperto.|Con il cielo libero aspetta che compaiano le coordinate.|Il primo calcolo può richiedere alcuni minuti.")
topic("quanti satelliti servono|quanti satelliti per il gps|quanti satelliti deve agganciare il gps|bastano tre satelliti|numero di satelliti|quanti satelliti ci vogliono per la posizione|quanti segnali per il gps",
      "Per la prima posizione di solito servono quattro satelliti.|Di norma il primo calcolo richiede quattro satelliti.",
      "In seguito possono bastarne tre.|Una volta calcolata la posizione a volte ne bastano tre.|Con più satelliti il risultato può migliorare.")
topic("gps non va|gps non prende|gps non aggancia|il gps non trova la posizione|non ho segnale gps|nessun segnale dentro casa|attesa gps|non trovo i satelliti|non vedo le coordinate|il gps non funziona in casa|come migliorare la ricezione del gps|sono dentro casa e non prende",
      "Prova all'aperto con il cielo libero.|Esci all'aperto e lascia fermo il Nokia.|Allontanati dai muri e cerca una zona aperta.",
      "Controlla se le barre dei satelliti si colorano.|Aspetta alcuni minuti e controlla le coordinate.|Evita di coprire l'antenna con la mano.")
topic("come leggo le barre gps|barre dei satelliti|perché le barre sono vuote|cosa indicano le tacche del gps|barre colorate gps|le barre si colorano",
      "Ogni barra corrisponde a un satellite.|Il Nokia mostra una barra per ogni satellite rilevato.",
      "Il colore indica che il telefono ha ricevuto dati utili.|La sua altezza indica la forza del segnale.")
topic("precisione gps|che significa la precisione in metri|precisione della posizione|il gps è preciso|coordinate sbagliate|il punto non è preciso|gps impreciso|errore del gps in metri",
      "La precisione in metri è una stima dell'errore.|Il punto mostrato può essere diverso dalla posizione reale.",
      "Confronta più letture all'aperto.|Se il valore è alto usa anche un riferimento visivo.|Attendi un segnale migliore prima di salvare il punto.")
topic("mappe|mappa vuota|perché la mappa è bianca|non vedo le strade|gps funziona ma non vedo nulla su mappe|vedo solo la stella|perché su ovi non vedo la mappa|cartografia offline|mappa senza strade",
      "Il GPS calcola le coordinate ma per vedere le strade servono i dati della mappa.|Puoi avere una posizione anche se manca la cartografia.",
      "Controlla se hai una mappa locale della zona.|Verifica le coordinate in Dati GPS e poi controlla la cartografia locale.")
topic("blackout gps|in caso di blackout i satelliti funzionano|se salta la corrente funziona il gps|satelliti senza corrente|se manca la corrente il gps funziona|cosa succede al gps senza elettricità",
      "Un blackout locale non spegne i satelliti in orbita.|Se manca la corrente in città i satelliti possono continuare a trasmettere.",
      "Per usare il ricevitore serve una batteria carica.|Nel lungo periodo contano anche le stazioni di controllo a terra.")
topic("salva posizione|come posso salvare un luogo|come faccio a ritrovare la bici|come ricordo dove ho parcheggiato|salvare le coordinate|come salvo un punto gps|distanza da un punto",
      "Per memorizzare un punto scrivi salva qui seguito da un nome.|In Chiedi scrivi salva qui e il nome del luogo.",
      "Per il ritorno scrivi distanza da e lo stesso nome.|Controlla la precisione prima di affidarti alla distanza in linea d'aria.")
topic("radio|radio fm non prende|come ascolto la radio|come funziona la radio fm|radio senza cuffie|radio senza auricolari|perché la radio chiede le cuffie|antenna della radio|sento solo fruscio|non sento la radio|come migliorare la radio",
      "Collega gli auricolari con il filo perché il cavo fa da antenna.|Per la radio FM il cavo degli auricolari serve da antenna.|La radio usa il filo degli auricolari come antenna.",
      "Apri la radio e prova a cercare le stazioni.|Se senti fruscio prova vicino a una finestra.|Lascia il cavo collegato anche quando usi l'altoparlante.")
topic("symbian|cos'è symbian|che sistema operativo usa il nokia|spiegami symbian|a cosa serve symbian|che cos'è il sistema operativo del telefono",
      "Symbian è il sistema operativo del Nokia.|Il sistema operativo di questo telefono si chiama Symbian.",
      "Gestisce i file e permette di avviare le applicazioni.|Gestisce la memoria e le applicazioni del telefono.")
topic("microsd|scheda di memoria|una scheda più grande rende veloce il nokia|differenza tra ram e scheda|posso aumentare la ram con la microsd|a cosa serve la ram|più memoria aumenta la potenza|perché non posso usare la scheda come ram",
      "La scheda di memoria conserva i file.|Una scheda più grande permette di conservare più documenti.",
      "La RAM serve invece ai programmi mentre lavorano.|Cambiare scheda non aumenta la potenza del processore.|La RAM disponibile per i calcoli rimane la stessa.")
topic("come risparmio energia|la batteria dura poco|batteria scarica|come far durare la batteria|risparmio batteria|consumo telefono|come aumento autonomia|come risparmiare la carica",
      "Riduci la luminosità dello schermo.|Accorcia il tempo di illuminazione dello schermo.",
      "Disattiva il Bluetooth quando hai finito il trasferimento.|Chiudi le applicazioni che non usi e limita il tempo con il GPS acceso.")
topic("come trasferisco i file|bluetooth|come inviare un file dal pc|come faccio a passare i file al telefono|come copio un documento via bluetooth|trasferimento bluetooth|dove trovo i file ricevuti",
      "Attiva il Bluetooth e invia il file dal dispositivo associato.|Usa il Bluetooth per inviare un piccolo file di prova al Nokia.",
      "Cerca il messaggio nella cartella Ricevuti.|Sul Nokia controlla la cartella dei messaggi ricevuti.")
topic("come leggo i documenti|aggiungere documenti|come importo un manuale|come apro un pdf|aprire un file di testo|come carico un testo|come importare un txt|formati dei documenti|come consultare un documento",
      "Prepara il documento come testo semplice in UTF.|Per leggere un manuale prepara prima una copia in formato TXT.",
      "In Indice tocca il pulsante per aggiungere un file e scegli il documento.|Apri il menu e scegli la funzione di importazione dei testi.")
topic("come salvo una nota|come ricordi i miei dati|come faccio a ricordare una cosa|memoria personale|come posso prendere appunti|come scrivo una nota",
      "In Chiedi scrivi ricorda che seguito dal testo da conservare.|Per creare una nota apri il menu e scegli Scrivi una nota.",
      "Puoi cercarla in seguito usando le parole principali.|Esporta una copia prima di rimuovere l'app.")
topic("chi sei|ciao|come ti chiami|cosa sai fare|presentati|come funzioni|sei intelligente|sei una rete neurale",
      "Sono una piccola rete neurale che funziona sul Nokia.|Genero testi brevi in italiano direttamente sul telefono.",
      "Posso aiutarti con domande sul GPS o scrivere un breve messaggio.|Per consultare i tuoi documenti usa Chiedi.|Posso sbagliare e non ho accesso a Internet.")
topic("come genera il testo una rete neurale|cosa è un modello linguistico|come funziona un modello linguistico|come si genera testo|come riesci a scrivere|come funziona una rete neurale generativa|come funziona il modello",
      "Il modello usa le parole precedenti per stimare quale parola viene dopo.|Una rete generativa calcola le probabilità delle parole successive.",
      "Ripete il calcolo finché la frase è completa.|Il risultato può sembrare plausibile anche quando è sbagliato.")
topic("cielo blu|perché il cielo è azzurro|perché vedo il cielo blu|perché il cielo è blu|il cielo di giorno|colore del cielo",
      "Le molecole dell'aria diffondono la luce blu più di quella rossa.|La luce blu viene diffusa in molte direzioni dall'atmosfera.",
      "Così il cielo ci appare azzurro.|La luce blu raggiunge gli occhi da molte direzioni.")
topic("luna|quanto dista la luna dalla terra|distanza tra terra e luna|la luna è lontana|distanza della luna",
      "La Luna dista in media circa trecento ottantaquattromila chilometri dalla Terra.|La distanza media della Luna è di circa trecento ottantaquattromila chilometri.",
      "La distanza cambia lungo l'orbita.|Il valore varia nel corso del mese.")
topic("che cos'è un satellite|satelliti|cosa sono i satelliti|cos'è un satellite naturale|spiegami i satelliti|a cosa servono i satelliti artificiali",
      "Un satellite si muove in orbita attorno a un altro corpo.|Un satellite può essere naturale o artificiale.",
      "La Luna è un satellite naturale della Terra.|I satelliti artificiali possono trasmettere segnali per la navigazione.")
# Short messages, written from a user prompt. znum copies a number supplied by the user.
msg=[]
def draft(q,a,b):
    msg.append((q.split('|'),a.split('|'),b.split('|')))
draft("sono in ritardo di znum minuti|arrivo fra znum minuti|ritardo znum minuti|arrivo tra znum minuti|ritardo di znum minuti|mi servono znum minuti per arrivare|arriverò con znum minuti di ritardo",
      "Ciao, arrivo tra znum minuti.|Scusa il ritardo, arrivo fra znum minuti.|Arrivo tra circa znum minuti.",
      "Mi aspetti lì?|Ti scrivo appena sono vicino.|A tra poco!|Ci vediamo lì.")
draft("sono in ritardo|arrivo tardi|ritardo|non faccio in tempo|scuse per il ritardo|ho perso il bus|sono bloccato nel traffico",
      "Scusa, sono in ritardo.|Ciao, oggi arrivo un po' tardi.|Mi dispiace, non riesco ad arrivare in orario.",
      "Ti avviso appena so quando arrivo.|Se preferisci ci vediamo direttamente lì.|Puoi aspettarmi ancora un po'?")
draft("ho poca batteria|telefono scarico|mi si sta scaricando il telefono|sono quasi senza batteria|batteria scarica",
      "Ho poca batteria e potrei non riuscire a rispondere.|Il telefono sta per spegnersi.",
      "Ti scrivo appena riesco a ricaricarlo.|Se non rispondo ti richiamo appena posso.")
draft("non ho campo|sono senza segnale|qui non prende|non ho rete|non riesco a chiamare|il telefono non prende",
      "Qui il telefono prende male.|In questa zona il segnale va e viene.",
      "Ti richiamo appena torna la linea.|Se cade la linea ti riscrivo appena posso.")
draft("sono arrivato|tutto bene sono arrivato|sono a casa|sono arrivato a casa|sono rientrato",
      "Ciao, sono arrivato e va tutto bene.|Sono appena arrivato, tutto bene.",
      "Grazie per il passaggio!|Ci sentiamo più tardi.|Ti chiamo fra poco.")
draft("chiedi dove sei|chiedi la posizione|dove ci vediamo|non ti trovo|mi sono perso|dove sei|mandami la posizione",
      "Mi mandi la tua posizione?|Dove ci incontriamo?|Mi dici dove sei?",
      "Se puoi indicami un punto facile da riconoscere.|Scrivimi il nome della strada e il numero.")
draft("possiamo rimandare|sposta appuntamento|rimanda a domani|non posso venire|oggi non riesco",
      "Oggi non riesco a venire.|Scusa, ho avuto un imprevisto.",
      "Possiamo vederci domani?|Ti va di spostare il nostro appuntamento?")
draft("ringrazia|grazie per l'aiuto|voglio dire grazie|ringraziamento|grazie",
      "Grazie davvero per il tuo aiuto.|Ti ringrazio per il tempo che mi hai dedicato.",
      "Per me ha fatto la differenza.|Spero di poter ricambiare presto.|Mi hai dato una mano enorme.")
draft("chiedi di richiamarmi|richiamami|puoi chiamarmi|vorrei sentirti|mi chiami appena puoi",
      "Mi richiami appena puoi?|Quando hai un momento mi chiami?",
      "Vorrei parlarti con calma.|Fammi sapere quando sei libero.")
# A separate creative register makes token-by-token generation directly visible.
tales=[]
def story(q,start,middle,end):
    tales.append(tuple(x.split('|') for x in (q,start,middle,end)))
story("radio|segnale|radio nel buio|messaggio|frequenza|antenna|segnale misterioso",
      "Alle tre di notte la radio si accese da sola.|Il silenzio finì con un fruscio.|La vecchia radio captò un segnale.|Nel buio una voce uscì dalla radio.",
      "Una voce lesse le mie coordinate.|Il segnale arrivava dalla Luna.|Qualcuno stava contando i secondi.|Riconobbi la voce di mio padre.",
      "Scrissi l'ora sul muro.|La batteria era sul tavolo.|Poi sentii bussare.|Risposi con due colpi sul vetro.")
story("luna|base lunare|spazio|satellite|orbita|astronauta|terra",
      "Dalla Luna la Terra sembrava spenta.|La base lunare rimase al buio.|Il satellite passò sopra la base.|Dalla finestra vedevo solo polvere e stelle.",
      "Sul vetro comparve una traccia di ghiaccio.|Un segnale debole arrivò dalla Terra.|Qualcuno aveva lasciato la radio accesa.|Una luce si accese sul bordo del cratere.",
      "Per la prima volta non ero solo.|Segnai la posizione sulla mappa.|Chiamai la base e aspettai.|La risposta arrivò dopo un anno.")
story("mare|faro|porto|nave|spiaggia|costa",
      "Il mare aveva cancellato le impronte.|Sulla costa restava acceso un solo faro.|Al porto non c'era più nessuno.|La nave apparve tra le onde.",
      "Una luce attraversò la nebbia.|La radio trasmise un nome.|Dalla nave arrivarono tre lampi.|Riconobbi un segnale nel buio.",
      "Accesi la mia torcia.|Qualcuno rispose dalla scogliera.|Sulla sabbia trovai una chiave.|Le onde si fermarono.")
story("blackout|città|fine del mondo|notte|senza corrente|città spenta|buio|cyberpunk",
      "La città si spense a mezzanotte.|La corrente mancava da tre giorni.|Il buio copriva ogni strada.|I semafori si spensero tutti insieme.",
      "Una finestra rimase illuminata.|Sul tetto brillava un punto verde.|Il telefono vibrò nella mia tasca.|Dal tunnel arrivò una musica lontana.",
      "Era il primo segno di vita da giorni.|Seguii la luce fino al ponte.|Presi la radio e uscii.|All'alba la città si accese di nuovo.")
story("nokia|telefono|messaggio dal futuro|memoria|vecchio telefono|gps",
      "Ritrovai il vecchio Nokia in un cassetto.|Il telefono segnava mezzanotte.|Sul piccolo schermo comparve un punto verde.|Dopo vent'anni il telefono si accese.",
      "C'era un messaggio con la data di domani.|Il GPS indicava un posto in mezzo al mare.|Qualcuno aveva salvato una sola nota.|Sul display apparve il mio nome.",
      "Il mittente ero io.|Mi misi in cammino.|La radio cominciò a suonare.|Guardai fuori dalla finestra e capii.")
# Keep units, names and acronyms intact through detokenization.
def examples():
    rows=[]
    for mode,dataset in [('q',qa),('m',msg),('s',tales)]:
        for i,rec in enumerate(dataset):
            qs=rec[0]
            choices=list(itertools.product(*rec[1:]))
            n={'q':122,'m':132,'s':260}[mode]
            for j in range(n):
                q=qs[j%len(qs)]
                a=' '.join(R.choice(choices)).replace('trecento ottantaquattromila','trecentottantaquattromila').replace('semplice in UTF.', 'semplice in formato TXT.')
                if mode=='q':pre=R.choice(['','','','mi spieghi','sai','dimmi','puoi spiegarmi','in pratica','per favore','sul mio telefono','aiutami','ho un dubbio'])
                elif mode=='m':pre=R.choice(['','','per dire che','di che','a un amico','breve','per avvisare che','al gruppo','a luca','che'])
                else:pre=R.choice(['','','sulla','di','breve','con un','su','sul','sulla storia di','misterioso'])
                xs=tok(pre+' '+q)
                if j%7==0 and len(xs)>2:xs.pop(R.randint(0,len(xs)-1))
                if j%5==1:xs.insert(R.randint(0,len(xs)),'<unk>')
                rows.append((mode,xs,tok(a)))
    return rows

