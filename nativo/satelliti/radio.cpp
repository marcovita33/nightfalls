// Radio FM per Nightfalls. Java non puo' comandare il sintonizzatore; Radio_Utility.dll, la libreria usata dai
// programmi radio di S60, si'. La libreria si carica solo quando serve: se il telefono non l'ha, si riferisce l'errore.
//
// Java scrive radio.chiedi:  numero;comando;valore;numero;   comandi: 0 niente, 1 cerca in su dalla frequenza, 2 vai
//                                                            alla frequenza, 3 volume in percentuale
// Qui si riscrive radio.txt: NFR1;giro;stato;antenna;fatto;esito;frequenza;segnale;minima;massima;suona;nome;giro
//   stato   0 in accensione, 1 pronta, 2 sta eseguendo, negativo errore di Symbian
//   fatto   numero dell'ultimo comando concluso, con il suo esito (0 o errore)
// Frequenze in Hz, segnale in percentuale (-1 se ignoto). Quando radio.chiedi sparisce il programma si chiude, e il
// server della radio spegne il sintonizzatore da solo.
#include "comune.h"
#include <radioutility.h>
#include <radiofmtunerutility.h>
#include <radioplayerutility.h>
#include <radiordsutility.h>

_LIT(KRispostaRadio, "radio.txt");
_LIT(KLibreria, "Radio_Utility.dll");
_LIT8(KTestaRadio, "NFR1;");

const TInt KGiro = 400000;
const TInt KRigaRadio = 192;
// Senza comandi per tre ore si spegne: la radio dimenticata accesa scarica la batteria.
const TInt KScadenzaRadio = 3 * 3600 * (KSecondo / 100000) / (KGiro / 100000);
// Ogni quanti giri si riprova quando mancano gli auricolari.
const TInt KRiprova = 5;

// Numeri d'ordine da mmserv/radioutility/radio_utility/EABI/Radio_UtilityU.DEF.
enum TFunzione
	{
	ERdsUtilityL = 5, EPlayerUtilityL = 6, ETunerUtilityL = 7, ENewL = 8,
	EGetProgrammeService = 27, EPlay = 44, ESetVolume = 48,
	ESetSquelch = 52, EStationSeek = 53, ESetFrequency = 54, EGetCapabilities = 55, ERequestTunerControl = 60,
	EGetMaxVolume = 72, EGetFrequencyRange = 77, EGetSignalStrength = 78, EGetMaxSignalStrength = 79
	};

class TRadio : public MRadioFmTunerObserver, public MRadioPlayerObserver, public MRadioRdsObserver
	{
public:
	TRadio(RFs& aFs) : iFs(aFs), iUtility(0), iTuner(0), iPlayer(0), iRds(0), iStato(0), iAntenna(1), iNumero(0),
		iVisto(0), iComando(0), iValore(0), iFatto(0), iEsito(0), iFrequenza(0), iMinima(0), iMassima(0),
		iSegnaleMassimo(0), iVolumeMassimo(0), iSuona(0), iEta(0), iPronta(EFalse), iChiesta(EFalse) {}
	TInt Prepara();
	void Apri();
	void Giro();
private:
	TLibraryFunction F(TFunzione aNumero) const { return iLibreria.Lookup(aNumero); }
	void Semplice(TFunzione aNumero, TAny* aOggetto) { ((void (*)(TAny*))F(aNumero))(aOggetto); }
	TInt Con(TFunzione aNumero, TAny* aOggetto, TInt aValore) { return ((TInt (*)(TAny*, TInt))F(aNumero))(aOggetto, aValore); }
	TInt Leggi(TFunzione aNumero, TAny* aOggetto, TInt& aValore) { return ((TInt (*)(TAny*, TInt*))F(aNumero))(aOggetto, &aValore); }
	void ChiediSintonizzatore();
	TBool Richiesta();
	void Esegui();
	void Concludi(TInt aEsito);
	void Scrivi();
private: // MRadioFmTunerObserver
	void MrftoRequestTunerControlComplete(TInt aError);
	void MrftoSetFrequencyRangeComplete(TInt) {}
	void MrftoSetFrequencyComplete(TInt aError);
	void MrftoStationSeekComplete(TInt aError, TInt aFrequency);
	void MrftoFmTransmitterStatusChange(TBool) {}
	void MrftoAntennaStatusChange(TBool aAttached) { iAntenna = aAttached ? 1 : 0; }
	void MrftoOfflineModeStatusChange(TBool) {}
	void MrftoFrequencyRangeChange(TFmRadioFrequencyRange) {}
	void MrftoFrequencyChange(TInt) {}
	void MrftoForcedMonoChange(TBool) {}
	void MrftoSquelchChange(TBool) {}
private: // MRadioPlayerObserver
	void MrpoStateChange(TPlayerState aState, TInt) { iSuona = aState == ERadioPlayerPlaying ? 1 : 0; }
	void MrpoVolumeChange(TInt) {}
	void MrpoMuteChange(TBool) {}
	void MrpoBalanceChange(TInt, TInt) {}
private: // MRadioRdsObserver: il nome si legge a ogni giro, gli avvisi non servono.
	void MrroStationSeekByPTYComplete(TInt, TInt) {}
	void MrroStationSeekByTAComplete(TInt, TInt) {}
	void MrroStationSeekByTPComplete(TInt, TInt) {}
	void MrroGetFreqByPTYComplete(TInt, RArray<TInt>&) {}
	void MrroGetFreqByTAComplete(TInt, RArray<TInt>&) {}
	void MrroGetPSByPTYComplete(TInt, RArray<TRdsPSName>&) {}
	void MrroGetPSByTAComplete(TInt, RArray<TRdsPSName>&) {}
	void MrroRdsDataPI(TInt) {}
	void MrroRdsDataPTY(TRdsProgrammeType) {}
	void MrroRdsDataPS(TRdsPSName&) {}
	void MrroRdsDataRT(TRdsRadioText&) {}
	void MrroRdsDataCT(TDateTime&) {}
	void MrroRdsDataTA(TBool) {}
	void MrroRdsDataRTplus(TRdsRTplusClass, TRdsRadioText&) {}
	void MrroRdsSearchBeginAF() {}
	void MrroRdsSearchEndAF(TInt, TInt) {}
	void MrroRdsStationChangeTA(TInt) {}
	void MrroRdsEventAutomaticSwitchingChange(TBool) {}
	void MrroRdsEventAutomaticTrafficAnnouncement(TBool) {}
	void MrroRdsEventSignalChange(TBool) {}
private:
	RFs& iFs;
	TFileName iRisposta, iFileRichiesta;
	RLibrary iLibreria;
	TAny* iUtility;
	TAny* iTuner;
	TAny* iPlayer;
	TAny* iRds;
	TInt iStato, iAntenna, iNumero, iVisto, iComando, iValore, iFatto, iEsito, iFrequenza, iMinima, iMassima;
	TInt iSegnaleMassimo, iVolumeMassimo, iSuona, iEta;
	TBool iPronta, iChiesta;
	};

TInt TRadio::Prepara()
	{
	if (!Cartella(iFs, iRisposta))
		return KErrPathNotFound;
	iFileRichiesta = iRisposta;
	iRisposta.Append(KRispostaRadio);
	iFileRichiesta.Append(KRichiestaRadio);
	return KErrNone;
	}

// Le funzioni con la L finale possono fallire interrompendo il processo: Java se ne accorge perche' radio.txt si ferma.
void TRadio::Apri()
	{
	Scrivi();
	iStato = iLibreria.Load(KLibreria);
	if (iStato != KErrNone)
		return;
	// Controlla che la libreria abbia davvero tutte le funzioni richieste.
	if (!F(EGetMaxSignalStrength) || !F(ENewL))
		{
		iStato = KErrNotSupported;
		return;
		}
	iUtility = ((TAny* (*)(TBool))F(ENewL))(ETrue);
	MRadioFmTunerObserver* o = this;
	iTuner = ((TAny* (*)(TAny*, MRadioFmTunerObserver*))F(ETunerUtilityL))(iUtility, o);
	MRadioPlayerObserver* p = this;
	iPlayer = ((TAny* (*)(TAny*, MRadioPlayerObserver*))F(EPlayerUtilityL))(iUtility, p);
	ChiediSintonizzatore();
	}

void TRadio::ChiediSintonizzatore()
	{
	iChiesta = ETrue;
	Semplice(ERequestTunerControl, iTuner);
	}

void TRadio::MrftoRequestTunerControlComplete(TInt aError)
	{
	iChiesta = EFalse;
	iStato = aError;
	if (aError != KErrNone)
		return;
	TFmRadioFrequencyRange banda = EFmRangeEuroAmerica;
	((TInt (*)(TAny*, TFmRadioFrequencyRange*, TInt*, TInt*))F(EGetFrequencyRange))(iTuner, &banda, &iMinima, &iMassima);
	Leggi(EGetMaxSignalStrength, iTuner, iSegnaleMassimo);
	Leggi(EGetMaxVolume, iPlayer, iVolumeMassimo);
	// Silenzio durante la ricerca, invece del fruscio.
	Con(ESetSquelch, iTuner, ETrue);
	TFmTunerCapabilities c;
	c.iTunerFunctions = 0;
	if (((TInt (*)(TAny*, TFmTunerCapabilities*))F(EGetCapabilities))(iTuner, &c) == KErrNone
		&& (c.iTunerFunctions & TFmTunerCapabilities::ETunerRdsSupport))
		{
		MRadioRdsObserver* r = this;
		iRds = ((TAny* (*)(TAny*, MRadioRdsObserver*))F(ERdsUtilityL))(iUtility, r);
		}
	iPronta = ETrue;
	iStato = 1;
	}

// Legge un numero e il punto e virgola che lo chiude.
static TInt Numero(const TDesC8& aTesto, TInt& aPosto)
	{
	TInt v = 0;
	while (aPosto < aTesto.Length())
		{
		const TInt c = aTesto[aPosto++];
		if (c < '0' || c > '9')
			return c == ';' ? v : -1;
		v = v * 10 + c - '0';
		}
	return -1;
	}

// EFalse quando Java ha tolto la richiesta. Una lettura a meta' si scarta: il numero in fondo non torna.
TBool TRadio::Richiesta()
	{
	RFile f;
	TInt e = f.Open(iFs, iFileRichiesta, EFileRead | EFileShareAny);
	if (e == KErrNotFound || e == KErrPathNotFound)
		return EFalse;
	if (e != KErrNone)
		return ETrue;
	TBuf8<64> t;
	e = f.Read(0, t);
	f.Close();
	if (e != KErrNone)
		return ETrue;
	TInt i = 0;
	const TInt n = Numero(t, i), c = Numero(t, i), v = Numero(t, i);
	if (n <= 0 || c < 0 || v < 0 || Numero(t, i) != n || n == iVisto)
		return ETrue;
	iVisto = n;
	iComando = c;
	iValore = v;
	iEta = 0;
	return ETrue;
	}

void TRadio::Concludi(TInt aEsito)
	{
	iComando = 0;
	iFatto = iVisto;
	iEsito = aEsito;
	if (iPronta)
		iStato = 1;
	}

void TRadio::Esegui()
	{
	if (iComando == 1 || iComando == 2)
		{
		iStato = 2;
		iFrequenza = 0;
		Con(ESetFrequency, iTuner, Max(iMinima, Min(iMassima, iValore)));
		}
	else if (iComando == 3)
		Concludi(Con(ESetVolume, iPlayer, iVolumeMassimo * Min(100, iValore) / 100));
	else
		Concludi(KErrNone);
	}

void TRadio::MrftoSetFrequencyComplete(TInt aError)
	{
	if (iStato != 2)
		return;
	if (aError != KErrNone)
		Concludi(aError);
	else if (iComando == 1)
		Con(EStationSeek, iTuner, ETrue);
	else
		{
		iFrequenza = iValore;
		Semplice(EPlay, iPlayer);
		Concludi(KErrNone);
		}
	}

void TRadio::MrftoStationSeekComplete(TInt aError, TInt aFrequency)
	{
	if (iStato != 2)
		return;
	if (aError == KErrNone)
		{
		iFrequenza = aFrequency;
		Semplice(EPlay, iPlayer);
		}
	Concludi(aError);
	}

// Il processore non ha la divisione tra numeri variabili: si contano i punti.
static TInt Percento(TInt aParte, TInt aTutto)
	{
	TInt p = 0;
	while (p < 100 && (p + 1) * aTutto <= aParte * 100)
		p++;
	return p;
	}

void TRadio::Scrivi()
	{
	TBuf8<KRigaRadio> r(KTestaRadio);
	TInt segnale = -1;
	TRdsPSName nome;
	if (iPronta && iStato == 1 && iFrequenza > 0)
		{
		TInt s = 0;
		if (iSegnaleMassimo > 0 && Leggi(EGetSignalStrength, iTuner, s) == KErrNone)
			segnale = Percento(s, iSegnaleMassimo);
		if (iRds && ((TInt (*)(TAny*, TRdsPSName*))F(EGetProgrammeService))(iRds, &nome) != KErrNone)
			nome.Zero();
		}
	iNumero++;
	const TInt v[] = { iNumero, iStato, iAntenna, iFatto, iEsito, iFrequenza, segnale, iMinima, iMassima, iSuona };
	for (TUint i = 0; i < sizeof(v) / sizeof(v[0]); i++)
		{
		r.AppendNum(v[i]);
		r.Append(';');
		}
	for (TInt i = 0; i < nome.Length(); i++)
		{
		const TInt c = nome[i];
		r.Append(c > 32 && c < 127 && c != ';' ? c : ' ');
		}
	r.Append(';');
	r.AppendNum(iNumero);
	r.AppendFill(' ', KRigaRadio - r.Length());
	Riscrivi(iFs, iRisposta, r);
	}

void TRadio::Giro()
	{
	if (!Richiesta() || ++iEta > KScadenzaRadio)
		{
		CActiveScheduler::Stop();
		return;
		}
	if (iPronta && iStato == 1 && iVisto != iFatto)
		Esegui();
	else if (iTuner && !iPronta && !iChiesta && iNumero % KRiprova == 0)
		ChiediSintonizzatore();
	Scrivi();
	}

static TInt Batti(TAny* aRadio)
	{
	((TRadio*)aRadio)->Giro();
	return ETrue;
	}

void LavoraRadio(RFs& aFs)
	{
	// Le funzioni della libreria pretendono una pila di pulizia aperta.
	User::MarkCleanupStack();
	CActiveScheduler* s = new CActiveScheduler;
	CPeriodic* battito = CPeriodic::New(CActive::EPriorityStandard);
	static TInt64 spazio[(sizeof(TRadio) + 7) / 8];
	TRadio* radio = new (spazio) TRadio(aFs);
	if (!s || !battito || radio->Prepara() != KErrNone)
		return;
	CActiveScheduler::Install(s);
	battito->Start(KGiro, KGiro, TCallBack(Batti, radio));
	radio->Apri();
	CActiveScheduler::Start();
	// Niente da liberare: alla chiusura del processo il sistema chiude la sessione e il server spegne la radio.
	}
