# Com'è cominciato

- `Blackout-N1.jar` e [`n1/`](n1): **BLACKOUT N1**, la prima versione. Aveva un transformer da 164.096 parametri che scriveva da solo, adatto a pochi temi: sul Nokia vero arrivava a 19,5 parole o segni al secondo. [Uso](n1/LEGGIMI.txt) e [note tecniche](n1/NOTE-TECNICHE.txt).
- `Nightfalls-Prova.jar` e [`prova/`](prova): l'app che misura satelliti, velocità, memoria e microSD del telefono. Dalla radice, `tools/build.sh prova` crea `build/prova/Nightfalls-Prova.jar`. Il generatore del logo, dei caratteri e della tessera di prova è [`risorse.py`](prova/risorse.py).

Da N1 è nata Nightfalls, riscritta da capo. L'AI ha cambiato strada: invece di scrivere testo cerca quello giusto, perché su ferite e veleni un modello così piccolo inventerebbe.
