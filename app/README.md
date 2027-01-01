# Nightfalls per Java ME

Il Nokia avvia [`Nightfalls.java`](src/Nightfalls.java), che apre [`Ui`](src/interfaccia/Ui.java). I nove pulsanti della schermata iniziale si trovano in [`Inizio.java`](src/interfaccia/Inizio.java).

## Sorgenti

| Cartella | Che cosa gestisce |
|---|---|
| [`src/interfaccia/`](src/interfaccia/) | Schermo, tocco, tastiera, caratteri e liste |
| [`src/navigazione/`](src/navigazione/) | Mappa, GPS, satelliti, luoghi e percorsi a piedi |
| [`src/lettura/`](src/lettura/) | Consultazione dei manuali, guide, domande e indice di Wikipedia |
| [`src/archivio/`](src/archivio/) | Memoria del telefono, microSD, diario, scorte e piano |
| [`src/crea/`](src/crea/) | Editor, gestionali, motore dei giochi ed esportazione in JAR |
| [`src/strumenti/`](src/strumenti/) | Calcoli, conversioni, astronomia e sveglie |
| [`src/telefono/`](src/telefono/) | Stato, batteria, invio dei dati e radio, compreso il collegamento al [programma GPS](../nativo/satelliti/) |
| [`src/symbian/`](src/symbian/) | Accesso alle API opzionali del telefono per Bluetooth, fotocamera, luci, radio e SMS |
| [`ia/src/`](ia/src/) | Ricerca e selezione delle risposte. La variante [`ia-minima/`](ia-minima/) usa le parole dei manuali |

Le cartelle di `src/` servono a ritrovare le classi. Tutte usano il package Java predefinito. Il [simulatore](../sistema/prepara-java.sh) esclude `src/symbian/` perché le cinque API dipendono dal telefono.

Le app esportate hanno un loro punto di avvio in [`MiaApp.java`](miniapp/src/MiaApp.java). Se aggiungi una dipendenza condivisa, inseriscila anche in [`miniapp/sorgenti.txt`](miniapp/sorgenti.txt).

## Contenuti e prove

- Per modificare una scheda o una guida, parti dai [manuali JSON](contenuti/manuali/) o da [`guide.json`](contenuti/guide.json).
- Per aggiungere modelli e figure all'editor, usa [`contenuti/crea/`](contenuti/crea/).
- Per aggiornare le immagini, gli indici o i dati dell'AI, segui la [guida alle risorse](../tools/README.md#risorse-del-jar). I blocchi numerati in [`res/`](res/) e [`ia/res/`](ia/res/) sono generati dagli strumenti.
- Le [prove su PC](prove/) e le [prove dell'AI](prove/ia/) si eseguono dalla radice con i [comandi di sviluppo](../tools/README.md).
