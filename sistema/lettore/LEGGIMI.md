# Nightfalls Lettore

App per il Nokia 5230 che copia sulla microSD la ROM, cioè il sistema scritto da Nokia, e l'elenco dei suoi driver. Dalla ROM si può ricavare come Symbian comanda il chip RAPIDO: è il pezzo che manca a Nightfalls OS per il telefono vero.

**Mai installata su un telefono vero.**

- Non chiede permessi e non serve sbloccare Symbian: nei [sorgenti pubblicati](https://github.com/SymbianSource/oss.FCL.sf.os.kernelhwsrv) la ROM è «read-only for everyone» (`memmodel/epoc/multiple/arm/xmmu.cpp`). Il firmware del 5230 potrebbe comportarsi in modo diverso.
- Scrive solo `rom.bin` e `rapporto.txt` in `Nightfalls/chip/` sulla microSD. Non legge rubrica, messaggi o foto e non chiede il numero di serie.
- Legge un thread a parte: se una pagina manca si ferma lui e non il programma. Con troppi buchi, poco spazio o senza microSD si ferma e lo dice.
- Per tornare indietro si disinstalla da Gestione applicazioni e si cancella la cartella.

Che cosa non può leggere: i registri del chip dal vivo e i programmi protetti fuori dalla ROM principale. Se un driver che serve sta lì, la copia non basta.

`rom.bin` è software di Nokia: serve solo allo studio, non va in git e non va distribuito.

`crea.sh` compila e firma il pacchetto in `build/lettore/`; `prova.py` lo esegue in un processore ARM simulato con un finto Symbian intorno.
