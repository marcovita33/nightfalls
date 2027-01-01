<p align="center"><img src="docs/immagini/copertina.png" alt="Nightfalls: mappe, manuali, enciclopedia e GPS in un Nokia del 2009"></p>

**Nightfalls trasforma un Nokia 5230 in un telefono che serve anche quando la rete non c'è più.** Mappe di tutta l'Italia, GPS, 92 schede pratiche, 80.000 voci di Wikipedia e un'AI che capisce le domande: tutto sta nel telefono e sulla microSD, e niente passa da internet.

È scritto in Java ME per Symbian S60 5th Edition e gira su un telefono del 2009 con 128 MB di RAM e uno schermo da 360×640.

[Che cosa fa](#che-cosa-fa) · [Installarlo](#installarlo) · [Come funziona](#come-funziona) · [Com'è organizzato](#comè-organizzato) · [Stato e limiti](#stato-e-limiti) · [English](#in-english)

<p align="center"><img src="docs/immagini/nokia-vero.jpg" width="390" alt="Un Nokia 5230 acceso con la schermata iniziale di Nightfalls"><br><sub>Nightfalls 2.3 su un Nokia 5230 vero. Dalla 2.4 la schermata iniziale ha nove tasti, come nella copertina.</sub></p>

## Che cosa fa

### Trovare la strada

<p align="center">
<img src="docs/immagini/orientarsi-1.png" width="390" alt="Mappa dell'Italia e schermata dei satelliti">
<img src="docs/immagini/orientarsi-2.png" width="390" alt="Fontanelle più vicine e percorso a piedi">
</p>

- Mappe dell'Italia con ricerca delle località, dalla vista di una regione fino ai sentieri.
- GPS con satelliti, segnale, precisione e freccia per tornare a un punto salvato.
- «Portami lì»: 216.000 posti utili (fontanelle, ospedali, farmacie, rifugi) e percorso a piedi calcolato dal telefono.

### Sapere che cosa fare

<p align="center">
<img src="docs/immagini/emergenze-1.png" width="390" alt="SOS ed elenco delle emergenze guidate">
<img src="docs/immagini/emergenze-2.png" width="390" alt="Massaggio cardiaco a tempo e scheda con disegno">
</p>

- «Guidami»: nove percorsi passo per passo, con tempi e suono per il ritmo del massaggio cardiaco.
- 92 schede su primo soccorso, acqua, blackout, orientamento, radio e riparazioni. Ogni scheda cita la fonte.
- Le schede sono pensate per quando i soccorsi non possono arrivare. Se possono arrivare, chiamarli viene prima di tutto.

### Chiedere

<p align="center">
<img src="docs/immagini/sapere-1.png" width="390" alt="Risposta dai manuali e risposta da Wikipedia">
<img src="docs/immagini/sapere-2.png" width="390" alt="Enciclopedia e indice dei manuali">
</p>

L'AI non inventa testo. Una piccola rete neurale capisce la domanda, anche scritta in fretta, e mostra un passaggio dei manuali o di Wikipedia con la sua fonte. Se è in dubbio tra due schede le propone entrambe. [Come è fatta](train/ia/LEGGIMI.md).

### Creare app dal telefono

<p align="center">
<img src="docs/immagini/creare-1.png" width="390" alt="Modelli di app ed editor dei livelli">
<img src="docs/immagini/creare-2.png" width="390" alt="Due giochi creati sul telefono">
</p>

Gestionali (spese, magazzino, turni, orto) e piccoli giochi, costruiti con il dito. Il telefono può anche scrivere un file `.jar` con l'app finita.

### E poi

Note, liste, diario con foto, scorte con scadenze, piano di sopravvivenza, sveglie, calcolatrice, convertitore, Sole e Luna, radio FM, invio con Bluetooth, SMS e Morse.

## Installarlo

Serve un Nokia 5230. Gli altri Symbian S60 5th Edition non sono stati provati.

1. Scarica [`Nightfalls.jar`](dist/Nightfalls.jar) e, se vuoi vedere i satelliti già durante la ricerca e usare la radio FM, [`Nightfalls-GPS.sis`](dist/Nightfalls-GPS.sis).
2. Collega il telefono con il cavo in modalità «Archivio di massa» e copia i file sulla microSD.
3. Sul telefono apri Gestione file e tocca i file per installarli.

Il JAR da solo contiene manuali, AI, 12.000 voci di Wikipedia e una mappa generale. Mappe dettagliate, strade ed enciclopedia completa occupano circa 550 MB e non stanno in git. La [guida completa](docs/installazione.md) spiega dove vanno e come si preparano.

## Come funziona

```mermaid
%%{init: {'theme':'base','themeVariables':{'primaryColor':'#161b0d','primaryTextColor':'#f1f3e8','primaryBorderColor':'#b9ff00','lineColor':'#7fae00','clusterBkg':'#0a0d06','clusterBorder':'#3c4a12','titleColor':'#b9ff00','edgeLabelBackground':'#3c4a12','tertiaryTextColor':'#f1f3e8','fontSize':'18px'}}}%%
flowchart TB
  subgraph T[Nokia 5230]
    A[Nightfalls.jar<br/>Java ME] --- B[Manuali, guide<br/>e rete dell'AI]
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
- **AI.** Un transformer di 2 strati con pesi a 8 bit, eseguito in Java puro.
- **Mappe.** Un formato proprio a tessere, letto un pezzo alla volta per restare nella memoria del telefono.
- **Parte nativa.** Java su Symbian riceve i satelliti solo dopo la prima posizione. Un programma C++ li legge prima e li passa all'app.

## Com'è organizzato

| Cartella | Che cosa contiene |
|---|---|
| [`app/`](app) | L'app: sorgenti in `src`, AI in `ia`, schede in `manuali`, guide in `guide.json`, grafica in `res`, prove in `prove` |
| [`nativo/`](nativo) | Programmi Symbian in C++: [satelliti e radio](nativo/satelliti/LEGGIMI.md), [menu](nativo/menu/LEGGIMI.md), [tema](nativo/tema/LEGGIMI.md) |
| [`train/ia/`](train/ia/LEGGIMI.md) | Addestramento dell'AI, domande e misure |
| [`tools/`](tools) | Creazione del JAR, prove, mappe, disegni e schermate |
| [`dist/`](dist) | File pronti per il telefono; in [`sperimentali/`](dist/sperimentali/LEGGIMI.md) quelli da non installare alla leggera |
| [`sistema/`](sistema/LEGGIMI.md) | Esperimento: Nightfalls senza Symbian, su Linux, in un telefono simulato |
| [`storia/`](storia/LEGGIMI.md) | BLACKOUT N1, la prima versione, e l'app usata per misurare il telefono |
| [`docs/`](docs) | Installazione, licenze e immagini |

### Costruirlo

Servono un JDK (da 8 a 21) e Python 3. Le librerie si scaricano da sole.

```sh
tools/build.sh nightfalls Nightfalls      # crea dist/Nightfalls.jar
tools/prove.sh                            # 226 prove delle parti senza schermo
tools/prove-ia.sh manuali                 # domande all'AI
tools/schermate/fai.sh CARTELLA_MICROSD   # rifà le schermate di questa pagina
```

Le schermate qui sopra vengono dal codice vero dell'app, eseguito su un PC con un GPS simulato al Colosseo. I dati che si vedono sono inventati.

## Stato e limiti

| Parte | Stato |
|---|---|
| App 3.1.0 | Prove su PC superate. Sul Nokia vero è stata usata la 2.3.1; le funzioni più recenti non hanno ancora una conferma. |
| Satelliti e radio nativi | Provati in un processore ARM simulato |
| Menu, tema e riquadro dei satelliti | Sperimentali. Il primo tema ha impedito di aprire il menu del telefono. |
| Nightfalls OS | Parte solo in un telefono simulato, non sul 5230 |

- **Non sostituisce un medico.** 47 sezioni su 345 non hanno ancora una fonte verificata, e l'app le segnala.
- **L'AI può sbagliare scheda.** Su 118 domande d'emergenza scritte apposta, 94 hanno aperto subito quella giusta, 20 l'hanno proposta tra due o tre, 4 l'hanno mancata.
- Le mappe coprono solo l'Italia e i testi sono in italiano.

## Licenze

Il codice, i manuali e la grafica di Nightfalls sono sotto [licenza MIT](LICENSE): si possono usare, modificare e distribuire, conservando l'avviso. Dati e componenti di altri mantengono le loro licenze: OpenStreetMap (ODbL), Wikipedia (CC BY-SA 4.0), Barlow (OFL) e gli altri elencati in [fonti e licenze](docs/fonti-e-licenze.md).

Nightfalls è un progetto indipendente, senza legami con Nokia, OpenStreetMap o Wikimedia.

## In English

Nightfalls turns a 2009 Nokia 5230 into an offline survival companion: maps of Italy with on-device walking routes, GPS, 92 sourced how-to cards, step-by-step emergency guides, 80,000 Wikipedia articles and a small neural network that understands questions and answers with sourced passages instead of generated text. It is written in Java ME, with a native Symbian C++ helper for satellites and FM radio. The app and its documentation are in Italian.
