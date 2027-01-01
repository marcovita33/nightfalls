# Nightfalls GPS

Programma nativo per il Nokia 5230. Legge i satelliti durante la ricerca, prima della prima posizione, e li passa a Nightfalls con due file sulla microSD. Il formato è descritto in `app/src/navigazione/Antenna.java`.

Dalla 1.1 comanda anche la radio FM (`radio.cpp`), con altri due file: `radio.chiedi` e `radio.txt`. Lo fa in un secondo processo dello stesso programma, così un errore della radio non ferma i satelliti. Usa `Radio_Utility.dll` di S60, caricata solo quando serve; nei sorgenti pubblicati non risulta un permesso speciale.

Dalla 1.2 mostra anche il riquadro dei satelliti nella schermata iniziale (`riquadro.cpp`), in un terzo processo. È una finestra piccola sopra la schermata iniziale, visibile solo quando quella è davanti: in S60 5th Edition non abbiamo trovato un modo per aggiungere un riquadro vero. Un tocco accende il GPS, un altro lo spegne, e dopo 15 minuti si spegne da solo. Trascinandolo si sposta, e il posto resta in `Nightfalls/riquadro.txt`. Lo accendono Nightfalls GPS e Menu Nightfalls quando si aprono: dopo ogni accensione del telefono serve aprirne uno.

Si usa solo la sua icona: apre lei Nightfalls e resta in attesa senza finestre. Se è già in funzione, riapre l'app e basta. Dopo sei ore senza richieste si chiude da sola.

- `crea.sh` compila e firma `dist/sperimentali/Nightfalls-GPS-riquadro.sis`. In testa allo script c'è quello che serve.
- `prova.py` esegue il programma compilato in un processore ARM simulato, con un finto Symbian intorno, e controlla che cosa scrive e come risponde la radio.
- `prova_riquadro.py` prova il riquadro allo stesso modo, tocchi compresi, e salva le schermate.

La firma è fatta in casa: l'avvio automatico all'accensione richiederebbe un certificato Symbian, che non si può più ottenere. La chiave sta fuori da git; senza la stessa chiave un aggiornamento non si installa sopra la versione precedente.

Il 30/12/2026, sul Nokia vero, il riquadro della 1.2.0 non funzionava e non si sa perché. Dalla 1.2.1 scrive sulla memory card:

- `Nightfalls/riquadro-diario.txt`: fin dove arriva l'apertura della finestra, l'identificatore del programma che sta davanti, l'esito del GPS, se è il telefono a chiuderlo. Al massimo 3000 caratteri;
- `Nightfalls/app.txt`: identificatore e nome delle applicazioni installate, per le icone del tema.

I file restano sul telefono finché non si collega al PC.

La simulazione segue i sorgenti pubblicati da Symbian, non il firmware del 5230.

Permesso richiesto: `Location`. Identificatore: `0xE4F19A27`.
