# Installare Nightfalls

## Che cosa serve

- Un Nokia 5230 e il suo cavo USB.
- Una microSD da almeno 2 GB per mappe ed enciclopedia completa. Senza, l'app funziona con i contenuti del JAR.

## I file

| File | Dove va | A che cosa serve |
|---|---|---|
| [`Nightfalls.jar`](../dist/Nightfalls.jar) | si installa | L'app |
| [`Nightfalls-GPS.sis`](../dist/Nightfalls-GPS.sis) | si installa | Satelliti durante la ricerca e radio FM |
| `Nightfalls/mappe` | microSD | Mappe, strade a piedi e posti utili |
| `Nightfalls/ia` | microSD | 80.000 voci di Wikipedia |

La cartella `Nightfalls` va nella radice della microSD, fuori dalle altre: il telefono deve vedere `E:/Nightfalls/mappe`.

## Passi

1. Collega il Nokia con il cavo e scegli «Archivio di massa».
2. Copia il JAR, il SIS e, se ce l'hai, la cartella `Nightfalls` sulla microSD.
3. Scollega il telefono, apri **Gestione file**, entra nella microSD e tocca i file per installarli.
4. Il telefono avvisa che l'app non è certificata. È previsto: i certificati Symbian non si possono più ottenere.
5. Se hai installato Nightfalls GPS, apri sempre la sua icona: avvia lei l'app.

Per avere meno richieste di permesso: **Impostazioni > Gestione applicazioni > App. installate**, scegli Nightfalls, poi **Opzioni > Impostazioni**.

## Preparare mappe ed enciclopedia

- Mappe: gli script in [`tools/mappe`](../tools/mappe), nell'ordine `scarica.py`, `punti.py`, `crea.py`, `blocchi.py`. Strade e posti utili: `percorsi.py`, `rifugi.py`, `utili.py`.
- Enciclopedia: segui le [istruzioni di preparazione](../train/ia/README.md#rifare-tutto).
