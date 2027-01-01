# Tema Nightfalls

Tema Symbian per il Nokia 5230: sfondi, cornici, icone e colori. `crea.sh` produce `dist/sperimentali/Tema-Nightfalls.sis`.

- `segni.py`: i segni, usati anche da Menu Nightfalls, e quale segno va a quale applicazione.
- `crea.py`: disegna le parti nostre e ricolora il resto dal tema libero Haze di Nokia (vedi `LICENZA-HAZE.txt`).
- `prova.py`: rilegge il risultato e controlla struttura e rimandi, a confronto con Haze.

Il compilatore dei temi è quello pubblicato da Nokia, compilato per Linux senza modifiche.

Va installato sulla memory card: nei sorgenti, se la scheda viene tolta il telefono torna al tema di fabbrica. È il modo per uscirne se qualcosa non va.

## Che cosa è successo con la 1.0.0

Il 30/12/2026, sul Nokia 5230 vero, dopo aver messo la 1.0.0 il menu non si apriva più e alcune icone erano rimaste quelle di prima. La causa non è dimostrata. Quello che si vede nei sorgenti:

- il telefono somma le voci del tema a quelle di fabbrica in una memoria fissa e, quando è piena, continua a scrivere («cross our fingers and hope that everything fits», `AdjustAreaAllocatedSize`). La 1.0.0 aggiungeva 996 voci e portava 2,9 MB di disegni. Nei sorgenti pubblicati, più nuovi del 5230, il limite è 384 KB e ci starebbe; quello del 5230 non si conosce;
- un'icona cambia solo se il tema conosce l'identificatore dell'applicazione. L'elenco qui è quello dei sorgenti, non quello del telefono: per averlo, il riquadro dei satelliti scrive `Nightfalls/app.txt` sulla memory card.

La 1.1.0 sostituisce solo sfondi, colori, cornici e icone delle applicazioni. `prova.py` rifiuta un tema grande come la 1.0.0.

La 1.1.0 non è mai stata provata su un telefono vero. Identificatore: `0xE4F19A28`.
