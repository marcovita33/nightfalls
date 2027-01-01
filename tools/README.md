# Compilare e provare Nightfalls

Esegui i comandi dalla radice del progetto. Per lavorare sull'app usa un JDK completo 17 o 21, una shell Unix, Python 3 e `curl`. Al primo avvio [`build.sh`](build.sh) scarica le API Java ME e ProGuard in `lib/`. Le compilazioni successive riusano le stesse librerie.

## Sviluppo locale

```sh
tools/build.sh
tools/prove.sh
tools/prove-ia.sh manuali
```

Il JAR locale si trova in `build/nightfalls/Nightfalls.jar`. Dopo una modifica ricompila prima di lanciare le prove. La prima suite restituisce un errore se fallisce una verifica. La seconda misura le risposte corrette sulle [domande dei manuali](../train/ia/dati/prova.txt).

| Operazione | Comando |
|---|---|
| Provare una domanda dalla tastiera del PC | `tools/prove-ia.sh chiedi` |
| Provare le voci di Wikipedia incluse nel JAR | `tools/prove-ia.sh wiki` |
| Provare l'enciclopedia completa | `tools/prove-ia.sh wiki /percorso/microSD/Nightfalls` |
| Compilare l'[app storica di misura](../storia/prova/) | `tools/build.sh prova` |
| Salvare le schermate in una cartella temporanea | `tools/schermate/fai.sh /percorso/microSD build/schermate-png` |

Per le schermate servono anche Bash, `unzip` e una copia della microSD con `Nightfalls/mappe` e `Nightfalls/ia`. Senza il secondo argomento lo script aggiorna [`docs/schermate/`](../docs/schermate/). Sia le schermate sia [Nightfalls OS](../sistema/) usano le risorse del JAR locale se presente, altrimenti quelle del JAR in `dist/`.

### Aggiornare le anteprime

Dopo aver aggiornato le schermate, esegui `tools/schermate/anteprime.sh` dalla radice con Bash e ImageMagick 7. Puoi usare anche i PNG già presenti, senza microSD. Lo script ricrea la copertina e le otto coppie della [galleria](../docs/schermate/README.md) in `docs/immagini/`.

La [cornice del Nokia](schermate/modelli/nokia-5230.png) deriva dalla [foto originale](../docs/immagini/nokia-vero.jpg), ritoccata e raddrizzata. Nella galleria ciascun PNG occupa 360 × 640 pixel a partire dal punto (62, 180) della cornice. Solo in copertina il telefono e la schermata vengono ridimensionati e ruotati insieme.

## Risorse del JAR

Per compilare bastano le risorse già nel repository. Rigenerale quando cambiano i dati di partenza.

| Dati | Strumento | Destinazione nel progetto |
|---|---|---|
| Manuali, guide e modelli | [`jar/`](jar/) durante la compilazione | `build/nightfalls/fuse/` |
| Caratteri, icone e illustrazioni | [`grafica/`](grafica/) | [`app/res/grafica/`](../app/res/grafica/) |
| Mappa generale ed elenco dei blocchi | [`mappe/blocchi.py`](mappe/blocchi.py) | [`app/res/mappe/`](../app/res/mappe/) |
| Indice alfabetico e argomenti | [`titoli/fai.sh`](titoli/fai.sh) | [`app/res/indice/`](../app/res/indice/) |
| Rete e indici dei manuali | [`indici.py`](../train/ia/indici.py) con `rete` | [`app/ia/res/rete/`](../app/ia/res/rete/) |
| Voci di Wikipedia incluse nel JAR | [`indici.py`](../train/ia/indici.py) con `jar` | [`app/ia/res/wikipedia/`](../app/ia/res/wikipedia/) |

Le risorse finiscono alla radice del JAR. Solo le illustrazioni restano sotto `fig/`. I nomi interni sono quelli che l'app usa sul Nokia.

Dopo aver aggiornato i [pacchetti di Wikipedia](../train/ia/README.md#rifare-tutto), esegui `tools/build.sh`, poi `tools/titoli/fai.sh /percorso/microSD/Nightfalls` e infine ricompila per includere il nuovo indice.

## Pacchetti per il telefono

`tools/build.sh nightfalls Nightfalls` copia il JAR appena compilato anche in [`dist/Nightfalls.jar`](../dist/Nightfalls.jar). Il secondo argomento sceglie il nome del file senza estensione. Senza questo argomento la compilazione lascia intatti i pacchetti distribuiti.

Il [componente GPS con riquadro](../nativo/satelliti/) si compila separatamente. La sua destinazione è [`dist/sperimentali/`](../dist/sperimentali/). Per l'installazione ordinaria segui la [guida](../docs/installazione.md).
