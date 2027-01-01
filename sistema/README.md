# Nightfalls OS 0.1

Un sistema operativo il cui unico programma è Nightfalls. Sotto c'è il nucleo Linux 6.8, sopra un solo programma: gli stessi sorgenti Java di `app`, tradotti in C con TeaVM e compilati per ARM11. Non c'è Symbian e non c'è Java.

**Per ora gira solo nel telefono simulato. Sul Nokia 5230 vero non parte.**

## Che cosa dimostra il simulatore

`simulatore.sh` usa QEMU: processore ARM1136, 128 MB di RAM, schermo 360x640 a tocco, microSD, GPS su seriale. Dimostra che il sistema si accende, che Nightfalls ci gira dentro quella memoria, che i dati restano dopo un riavvio o dopo aver tolto la batteria.

Non imita il chip del 5230 (RAPIDO). Schermo, tocco, scheda e GPS sono quelli della scheda di prova ARM Versatile. Non dice niente su radio, telefonate, fotocamera, batteria e consumi, e i tempi non sono quelli del telefono.

Differenze da un telefono vero: la scheda di QEMU non ha un interruttore, quindi "Spegni" chiude i dati e ferma il nucleo.

## Che cosa manca per il Nokia vero

| Pezzo | Stato |
| --- | --- |
| Entrare al posto di Symbian | Su [Nokia E6](https://github.com/fluffleswaffles/rapuyama-linux) ed [E72](https://github.com/NathansLab/nokia-e72-linux) un'app Symbian carica Linux in RAM senza scrivere la memoria interna. Per il 5230 va riscritta, e il telefono va prima sbloccato per dare all'app tutti i permessi. |
| Chip RAPIDO: interruzioni, orologio, memoria | Nessuna documentazione pubblica trovata, nessun Linux trovato per 5230 o 5800. Si può studiare dalla ROM del telefono: vedi `lettore/`. |
| Guardiano che riavvia il telefono | Sull'E6 scatta dopo circa 4 minuti se non lo si serve. Sul 5230 è da scoprire. |
| Schermo, tocco, tasti, microSD, GPS, FM | Lo [schema elettrico](https://manualmachine.com/nokia/5230/4543759-schema/) dice quali pezzi sono, non come comandarli. |
| Telefonate e SMS | Nessun lavoro fatto. |

## Rischi e ritorno indietro

- **Caricato in RAM:** la memoria interna non si scrive, quindi un riavvio riporta Symbian. È la strada scelta. Lo sblocco che serve prima modifica invece Symbian.
- **Firmware modificato:** cancella i dati. Una [guida che copre il 5230](https://forum.gizmolord.com/topic/3153-ultimate-tutorial-to-create-your-own-custom-firmware-cfw-by-lrajesh555/) avverte che toccare il file «core» è estremamente pericoloso e che tornare a una versione più vecchia può uccidere il telefono. Resterebbe comunque Symbian.
- **Ripristino:** esiste il [ripristino via USB a telefono spento](https://gsmhostingmobile.blogspot.com/2013/09/nokia-dead-phone-usb-flashing-with.html) per i Nokia di quella generazione. La stessa guida dice che può non riuscire. Mai provato da noi.

Niente di questa cartella va installato sul telefono.

## Costruirlo e provarlo

Servono un JDK 17 o 21, Maven e gli strumenti per [compilare il JAR](../tools/README.md). Lo [script condiviso con le schermate](prepara-java.sh) prende le risorse dal JAR in `build/nightfalls/`. Se manca usa quello in `dist/`.

    apt install qemu-system-arm gcc-arm-linux-gnueabi linux-source-6.8.0 bc bison flex cpio mtools dosfstools
    sistema/nucleo/crea.sh /tmp/nucleo     # nucleo, con la patch per QEMU
    tools/build.sh                         # JAR locale con le risorse aggiornate
    sistema/crea-app.sh                    # Nightfalls in C e disco iniziale
    python3 sistema/prova.py scheda.img    # tutte le prove
    sistema/simulatore.sh scheda.img       # una finestra da toccare con il mouse

`scheda.img` è un'immagine FAT32 con la cartella `Nightfalls` della microSD. Tasti: F8 inizio, F4 accensione, Esc indietro.

## Trappole già trovate

- TeaVM in C ignora `synchronized` sui metodi: `blocchi.py` li trasforma in blocchi.
- TeaVM in C nasconde i monitor nel campo hash, dove il raccoglitore di memoria non li segue: dopo una pulizia il programma si guasta. `teavm/.../TObject.java` li tiene in un elenco.
- La seriale nasce con l'eco e rimanda al GPS ciò che riceve: tolta nel nucleo.
- Un guasto finisce nel diario con gli indirizzi: `arm-linux-gnueabi-addr2line -fe build/sistema/init-simboli INDIRIZZO`.

`teavm/` contiene file modificati di TeaVM (licenza Apache 2.0). La patch in `nucleo/` segue la licenza di Linux (GPL 2.0).
