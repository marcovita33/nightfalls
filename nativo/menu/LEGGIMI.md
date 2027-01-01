# Menu Nightfalls

Programma nativo per il Nokia 5230: tutte le applicazioni del telefono in un posto solo, a gruppi e con tasti grandi. Non chiede permessi, non scrive file e non modifica il menu del telefono: Symbian non lo consente a un'app firmata in casa. Si usa come collegamento nella schermata iniziale.

- `menu.cpp` è il programma: una finestra, un'immagine disegnata da noi, il tocco. Senza Avkon.
- `disegno.h`: le funzioni per disegnare, usate anche dal riquadro dei satelliti.
- `disegni.py` prepara caratteri (Barlow, SIL Open Font License), segni e gruppi. Un'applicazione si riconosce dall'identificatore (`APP` in `../tema/segni.py`) o da una parola del nome (`PAROLE`). Le altre vanno in «Altre app».
- `crea.sh` compila e firma `dist/sperimentali/Menu-Nightfalls.sis`. In testa c'è quello che serve.
- `prova.py` lo esegue in un ARM simulato con un finto Symbian, tocca i tasti e salva le schermate.

Gli oggetti globali non vengono costruiti da nessuno (mancano le librerie del kit): vanno preparati in `Lavora()`.

Quando si apre accende anche il riquadro dei satelliti, se Nightfalls GPS è installato.

Mai provato su un telefono vero. Identificatore: `0xE4F19A29`.
