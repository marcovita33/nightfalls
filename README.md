<p align="center"><img src="docs/immagini/copertina.png" alt="Nightfalls sul Nokia 5230. Mappe, manuali e GPS anche senza rete."></p>

[Installazione](#installarlo) · [Anteprime](docs/schermate/README.md) · [Sviluppo](#comè-organizzato) · [English](#in-english)

## Un Nokia per la fine del mondo

**Nightfalls** trasforma un Nokia 5230 del 2009 in un kit di sopravvivenza tascabile. Anche senza rete mobile puoi orientarti con il **GPS satellitare** e fare domande all'**IA offline**. Con la [microSD già pronta](docs/installazione.md#preparare-mappe-ed-enciclopedia) hai a disposizione le mappe d'Italia, 92 schede pratiche e 80.000 voci di Wikipedia.

> **Scenario Armageddon · Ore 22:07**
>
> Blackout in tutta la città. Sei lontano da casa e il messaggio «Dove siete?» non parte. Chiedi a Nightfalls «Come ricevo notizie senza internet?» e l'IA ti mostra come ascoltare la radio FM del Nokia con gli auricolari.
>
> Tra i luoghi salvati apri «Campo sportivo», il punto di ritrovo concordato con la tua famiglia. Tocchi «Freccia» e, appena il GPS aggancia i satelliti, vedi in che direzione andare. Mancano 850 metri in linea d'aria.

## Che cosa fa

### Trovare la strada

<p align="center">
<a href="docs/schermate/README.md#mappe-e-gps"><img src="docs/immagini/orientarsi-1.png" width="440" alt="La mappa di Roma e il segnale dei satelliti sullo schermo del Nokia 5230"></a>
</p>

- Mappe dell'Italia con ricerca delle località, dalla vista di una regione fino ai sentieri.
- GPS con satelliti, segnale, precisione e freccia per tornare a un punto salvato.
- «Portami lì»: 216.000 posti utili (fontanelle, ospedali, farmacie, rifugi) e percorso a piedi calcolato dal telefono.

### Sapere che cosa fare

<p align="center">
<a href="docs/schermate/README.md#sos-e-guide"><img src="docs/immagini/emergenze-1.png" width="440" alt="Il pannello SOS e la scelta delle emergenze guidate sul Nokia 5230"></a>
</p>

- «Guidami»: nove percorsi passo per passo, con tempi e suono per il ritmo del massaggio cardiaco.
- 92 schede su primo soccorso, acqua, blackout, orientamento, radio e riparazioni. Ogni scheda cita la fonte.
- Le schede sono pensate per quando i soccorsi non possono arrivare. Se possono arrivare, chiamarli viene prima di tutto.

### Chiedere

<p align="center">
<a href="docs/schermate/README.md#manuali-e-wikipedia"><img src="docs/immagini/sapere-1.png" width="440" alt="Due risposte sul Nokia 5230, una dai manuali e una da Wikipedia"></a>
</p>

L'IA cerca le risposte direttamente sul telefono. Una piccola rete neurale interpreta la domanda, anche scritta in fretta, e mostra un passaggio dei manuali o di Wikipedia con la sua fonte. Se è in dubbio tra due schede le propone entrambe. [Come è fatta](train/ia/README.md).

### Creare app dal telefono

<p align="center">
<a href="docs/schermate/README.md#app-e-giochi"><img src="docs/immagini/creare-1.png" width="440" alt="L'elenco dei modelli e l'editor dei livelli sul Nokia 5230"></a>
</p>

Gestionali (spese, magazzino, turni, orto) e piccoli giochi, costruiti con il dito. Il telefono può anche scrivere un file `.jar` con l'app finita.

### E poi

Note, liste, diario con foto, scorte con scadenze, piano di sopravvivenza, sveglie, calcolatrice, convertitore, Sole e Luna, radio FM, invio con Bluetooth, SMS e Morse.

[Tutte le anteprime e le schermate originali](docs/schermate/README.md)

## Installarlo

Serve un Nokia 5230. Gli altri Symbian S60 5th Edition non sono stati provati.

1. Scarica [`Nightfalls.jar`](dist/Nightfalls.jar) e, se vuoi vedere i satelliti già durante la ricerca e usare la radio FM, [`Nightfalls-GPS.sis`](dist/Nightfalls-GPS.sis).
2. Collega il telefono con il cavo in modalità «Archivio di massa» e copia i file sulla microSD.
3. Sul telefono apri Gestione file e tocca i file per installarli.

Il JAR da solo contiene manuali, IA, 12.000 voci di Wikipedia e una mappa generale. Mappe dettagliate, strade ed enciclopedia completa occupano circa 550 MB e non stanno in git. La [guida completa](docs/installazione.md) spiega dove vanno e come si preparano.

## Come funziona

Nightfalls è scritto in Java ME per Symbian S60 5th Edition e gira su un Nokia 5230 con 128 MB di RAM e uno schermo da 360×640. Tutti i dati restano sul telefono e sulla microSD.

```mermaid
%%{init: {'theme':'base','themeVariables':{'primaryColor':'#161b0d','primaryTextColor':'#f1f3e8','primaryBorderColor':'#b9ff00','lineColor':'#7fae00','clusterBkg':'#0a0d06','clusterBorder':'#3c4a12','titleColor':'#b9ff00','edgeLabelBackground':'#3c4a12','tertiaryTextColor':'#f1f3e8','fontSize':'18px'}}}%%
flowchart TB
  subgraph T[Nokia 5230]
    A[Nightfalls.jar<br/>Java ME] --- B[Manuali, guide<br/>e rete dell'IA]
    G[Nightfalls GPS<br/>programma nativo C++] -- satelliti e radio --> A
  end
  subgraph S[microSD]
    M[Mappe e strade]
    W[80.000 voci<br/>di Wikipedia]
  end
  M --> A
  W --> A
  O[(OpenStreetMap<br/>Overture Maps)] -. tools/mappe .-> M
  K[(Wikipedia)] -. train/ia .-> W
```

- **Interfaccia.** Ogni schermata, tastiera compresa, è disegnata dall'app: il tema del telefono non si vede mai.
- **IA.** Un transformer di 2 strati con pesi a 8 bit, eseguito in Java puro.
- **Mappe.** Un formato proprio a tessere, letto un pezzo alla volta per restare nella memoria del telefono.
- **Parte nativa.** Java su Symbian riceve i satelliti solo dopo la prima posizione. Un programma C++ li legge prima e li passa all'app.

## Com'è organizzato

Per installare Nightfalls bastano i [pacchetti pronti](dist/) e la [guida per il Nokia](docs/installazione.md). Per modificare l'app parti da [`Nightfalls.java`](app/src/Nightfalls.java) o consulta la [mappa dei sorgenti](app/README.md).

| Dove | Che cosa trovi |
|---|---|
| [`app/`](app/) | [Sorgenti Java ME](app/src/), [motore di ricerca](app/ia/src/), [manuali e guide](app/contenuti/), [prove](app/prove/) |
| [`nativo/`](nativo/) | Componenti Symbian in C++ per [satelliti e radio](nativo/satelliti/), [menu](nativo/menu/) e [tema](nativo/tema/) |
| [`tools/`](tools/) | [Comandi di sviluppo](tools/README.md) e strumenti per il JAR, la grafica, le mappe e gli indici |
| [`train/ia/`](train/ia/) | Addestramento e valutazione dell'IA, con le [domande](train/ia/dati/) |
| [`dist/`](dist/) | JAR e SIS da installare. I [pacchetti sperimentali](dist/sperimentali/) hanno rischi specifici |
| [`docs/`](docs/) | [Installazione](docs/installazione.md), [fonti e licenze](docs/fonti-e-licenze.md), immagini e schermate |
| [`sistema/`](sistema/) | Nightfalls OS, esperimento Linux per un telefono simulato |
| [`storia/`](storia/) | BLACKOUT N1 e l'app usata per misurare il telefono |

### Compilare

Per compilare ed eseguire le prove su PC servono un JDK completo (consigliato 17 o 21), Python 3, una shell Unix e `curl`. Al primo avvio lo script scarica le librerie da Maven Central in `lib/`.

```sh
tools/build.sh               # crea build/nightfalls/Nightfalls.jar
tools/prove.sh               # esegue le prove su PC
tools/prove-ia.sh manuali    # misura le risposte dell'IA
```

Il comando `tools/build.sh nightfalls Nightfalls` aggiorna anche `dist/Nightfalls.jar`. La [guida agli strumenti](tools/README.md) spiega come rigenerare le risorse e le schermate.

## Stato e limiti

Le [anteprime della 3.1.0](docs/schermate/README.md) mostrano l'app eseguita su PC, con GPS simulato e dati di esempio. La [foto originale del Nokia 5230](docs/immagini/nokia-vero.jpg) documenta la prova sul telefono con la versione 2.3.

| Parte | Stato |
|---|---|
| App 3.1.0 | Prove su PC superate. Sul Nokia vero è stata usata la 2.3.1; le funzioni più recenti non hanno ancora una conferma. |
| Satelliti e radio nativi | Provati in un processore ARM simulato |
| Menu, tema e riquadro dei satelliti | Sperimentali. Il primo tema ha impedito di aprire il menu del telefono. |
| Nightfalls OS | Parte solo in un telefono simulato, non sul 5230 |

- **Non sostituisce un medico.** 47 sezioni su 345 non hanno ancora una fonte verificata, e l'app le segnala.
- **L'IA può sbagliare scheda.** Su 118 domande d'emergenza scritte apposta, 94 hanno aperto subito quella giusta, 20 l'hanno proposta tra due o tre, 4 l'hanno mancata.
- Le mappe coprono solo l'Italia e i testi sono in italiano.

## Licenze

Il codice, i manuali e la grafica di Nightfalls sono sotto [licenza MIT](LICENSE): si possono usare, modificare e distribuire, conservando l'avviso. Dati e componenti di altri mantengono le loro licenze: OpenStreetMap (ODbL), Wikipedia (CC BY-SA 4.0), Barlow (OFL) e gli altri elencati in [fonti e licenze](docs/fonti-e-licenze.md).

Nightfalls è un progetto indipendente, senza legami con Nokia, OpenStreetMap o Wikimedia.

## In English

Nightfalls turns a 2009 Nokia 5230 into an offline survival companion: maps of Italy with on-device walking routes, GPS, 92 sourced how-to cards, step-by-step emergency guides, 80,000 Wikipedia articles and a small neural network that understands questions and answers with sourced passages instead of generated text. It is written in Java ME, with a native Symbian C++ helper for satellites and FM radio. The app and its documentation are in Italian.
