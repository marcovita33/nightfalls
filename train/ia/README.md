# L'AI di Nightfalls

Non è un modello che scrive testo. È una rete che capisce la domanda, cerca, e mostra un testo che ha già una fonte. Su un telefono del 2009 un modello generativo sarebbe troppo piccolo per non inventare, e qui si parla anche di ferite e di veleni.

Il [motore Java](../../app/ia/src/) gira sul telefono. Qui si preparano i dati e si misurano le risposte. Per la normale [compilazione dell'app](../../tools/README.md) bastano i file già presenti nel progetto.

## Come risponde

1. Corregge gli errori di battitura, confrontando le parole con le 64.000 che conosce.
2. Un transformer (2 strati, 128 dimensioni, pesi a 8 bit, più una tabella di 64.000 vettori a 4 bit) trasforma la domanda in 128 numeri.
3. Confronta quei numeri con circa 5.000 domande e frasi dei manuali, e insieme guarda quali parole coincidono.
4. Se la domanda è da enciclopedia cerca fra titoli, parole e senso delle voci di Wikipedia. Date, altezze, capitali e simili sono estratti prima, quindi la risposta è secca.
5. Se non è sicuro lo dice. In un'emergenza, se due schede sono quasi alla pari (meno di 0,065 di distacco, o 0,105 se il voto è basso), non sceglie: ne propone due o tre. Se la rete sceglie una sezione che non dice che cosa fare, aggiunge sotto quella che lo dice (`AZIONE`). Le voci mediche di Wikipedia portano sempre un avviso.

`Ia.java` contiene anche regole scritte a mano: chi non respira porta al massaggio cardiaco, al soffocamento o all'annegamento, chi parla di uccidersi trova sempre la scheda con i numeri da chiamare (`buio`), le domande di seguito («quando è morto?») restano sulla voce di prima, le domande in `curiosita.txt` aprono la voce indicata.

## File

I testi per addestramento e prove sono in [`dati/`](dati/). Alcune domande servono a entrambe le cose, come indicato nella tabella.

| File | Che cosa contiene |
|---|---|
| `domande*.txt` | domande d'addestramento, per scheda e sezione |
| `altro.txt` | domande che non riguardano i manuali |
| `chiacchiere.txt` | saluti e risposte fisse |
| `curiosita.txt` | domande comuni legate a mano a una voce |
| `prova.txt`, `prova-wiki.txt` | controllo usato mentre si regolava il motore |
| `prova2.txt`, `prova-wiki2.txt` | controllo scritto dopo |
| `emergenze-a.txt`, `emergenze-c.txt` | emergenze usate per correggere, ora nell'indice |
| `emergenze-b.txt` | emergenze misurate una volta sola, prima di entrare nell'indice |
| `soli-nuove.txt`, `soli-nuove2.txt`, `soli-nuove3.txt` | domande sulle schede di quando si resta soli; solo la terza vale ancora come misura |
| `prova-scorte.txt` | domande sulle proprie scorte e note; `prove-ia.sh scorte` controlla anche che una pagina di diario non copra mai un'emergenza |
| `prova-sezioni.txt` | la parte giusta dentro la scheda, per esempio la Stella Polare di notte (`prove-ia.sh sezioni`); le correzioni stanno in `GUIDE` di Ia.java |
| `prova-zucchero.txt` | insulina e glicemia: troppo e troppo poco non vanno mai scambiati (`prove-ia.sh zucchero`) |
| `prova-soli.txt` | «non arriva nessuno» e simili: devono aprire «Senza medico» (`prove-ia.sh soli`) |
| `prova-respiro.txt`, `prova-buio.txt` | casi che devono restare giusti |
| `prova-seguiti.txt` | conversazioni da leggere a occhio |

## Rifare tutto

I comandi seguenti si eseguono con `python3` da questa cartella. `indici.py` scrive la rete in [`app/ia/res/rete/`](../../app/ia/res/rete/), le voci del JAR in [`app/ia/res/wikipedia/`](../../app/ia/res/wikipedia/) e il pacchetto della microSD in `LAVORO/ia/`.

Serve una cartella di lavoro con `sel2.jsonl` (voci scelte dal dump di Wikipedia), `ft.model` (FastText) e `conteggi.pkl` (frequenza delle parole).

    voci.py sel2.jsonl voci.jsonl     testo pulito e fatti
    codice.py voci.jsonl codice.pkl  tabella per comprimere i testi (tokenizers 0.21)
    parole.py LAVORO                 parole conosciute
    impara.py LAVORO 20              primo addestramento, sulle frasi di Wikipedia
    affina.py LAVORO 3.5 SEME        secondo, sulle domande; si ripete con semi diversi
    media.py LAVORO rete.pt SEMI     unisce le reti
    indici.py LAVORO rete|jar|microsd

Per insegnare schede nuove senza rifare il pacchetto della microSD: copia la rete consegnata in `rete-consegnata.pt`, lancia `affina2.py LAVORO 3.5 SEME` con due semi, fai la media in `rete.pt` e poi `indici.py LAVORO rete`. La rete nuova resta quasi uguale alla vecchia sulle domande d'enciclopedia (coseno 0,997).

Nessuna risposta deve nominare il 112: lo controlla `prove-ia.sh nomina`.

Dopo una modifica ai manuali o alle domande basta l'ultimo comando con `rete`. Poi dalla radice esegui `tools/build.sh` e `tools/prove-ia.sh manuali`.

La rete consegnata è addestrata con `FINALE=1`, cioè anche sulle domande di controllo: rilanciare le prove su di essa dà numeri più alti di quelli veri. La misura onesta è quella fatta prima, 79 schede giuste su 100.

I testi dell'enciclopedia vengono da Wikipedia in italiano, licenza CC BY-SA 4.0, dump del 20 dicembre 2026.
