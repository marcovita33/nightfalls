// Parti usate da satelliti.cpp, radio.cpp e riquadro.cpp.
#ifndef COMUNE_H
#define COMUNE_H
#include <e32base.h>
#include <e32std.h>
#include <f32file.h>
#include <lbs.h>
#include <lbssatellite.h>

const TInt KSecondo = 1000000;

// La cartella Nightfalls sulla microSD, con la barra finale.
TBool Cartella(RFs& aFs, TDes& aCartella);
// Riscrive il file da capo. Il testo ha sempre la stessa lunghezza: chi legge non lo trova mai vuoto.
void Riscrivi(RFs& aFs, const TDesC& aFile, const TDesC8& aTesto);

// Seconda faccia del programma: con l'argomento KModoRadio comanda la radio FM in un processo a parte,
// cosi' un errore della radio non spegne i satelliti.
_LIT(KModoRadio, "radio");
_LIT(KRichiestaRadio, "radio.chiedi");
void LavoraRadio(RFs& aFs);

// Terza faccia: il riquadro dei satelliti nella schermata iniziale, anche lui in un processo a parte.
_LIT(KModoRiquadro, "riquadro");
void MostraRiquadro();

// Gli oggetti grandi stanno qui e non nello stack. La coda di riserva copre il caso in cui
// le librerie del telefono li usino un poco piu' grandi di quelle pubblicate.
template <class T> struct TConRiserva
	{
	T* Crea() { return new (iSpazio) T; }
	TInt64 iSpazio[(sizeof(T) + 512 + 7) / 8];
	};
enum TStato { ERiposo = 0, ERicerca = 1, ETrovata = 2 };

class TAntenna
	{
public:
	TAntenna() : iAperto(EFalse), iInCorso(EFalse), iStato(ERiposo), iNumero(0) {}
	TInt Accendi();
	void Spegni();
	void Chiedi();
	void Arrivata();
	void Scrivi(RFs& aFs, const TDesC& aFile);
public:
	RPositionServer iServer;
	RPositioner iGps;
	TPositionSatelliteInfo iDati;
	TRequestStatus iAttesa;
	TBool iAperto;
	TBool iInCorso;
	TInt iStato;
	TInt iNumero;
	};
#endif
