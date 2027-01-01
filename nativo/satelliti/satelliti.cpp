// «Nightfalls GPS»: programma nativo per Symbian 9.4 (Nokia 5230).
// Java non riceve i satelliti prima della prima posizione; un programma nativo si', con SetAcceptPartialUpdates.
// Avviato dalla sua icona apre Nightfalls e resta in attesa. Quando l'app crea satelliti.chiedi accende la
// ricerca e riscrive satelliti.txt ogni secondo; quando il file sparisce la spegne.
// Allo stesso modo, quando l'app crea radio.chiedi, avvia una seconda copia di se' stesso che comanda la radio (radio.cpp).
// Il formato di satelliti.txt e' descritto in app/src/navigazione/Antenna.java.
#include "comune.h"
#include <u32std.h>
#include <apgcli.h>
#include <apacmdln.h>

_LIT(KNome, "Nightfalls GPS");
_LIT(KApp, "Nightfalls");
_LIT(KEseguibile, "nightfallsgps.exe");
_LIT(KRisposta, "satelliti.txt");
_LIT(KRichiesta, "satelliti.chiedi");
_LIT8(KTesta, "NF1;");

const TInt KRiga = 768;
// Una richiesta non rinnovata scade: l'app potrebbe essersi chiusa male e il GPS consuma molto.
const TInt KScadenza = 25 * 60;
// Senza richieste per sei ore il programma si chiude.
const TInt KRiposo = 6 * 3600;

// Il GPS interno che lavora da solo; in mancanza, quello interno assistito; altrimenti quello predefinito.
static TPositionModuleId Modulo(RPositionServer& aServer)
	{
	TPositionModuleId scelto = KNullUid;
	TInt voto = 0;
	TUint n = 0;
	if (aServer.GetNumModules(n) != KErrNone)
		return scelto;
	for (TUint i = 0; i < n; i++)
		{
		TPositionModuleInfo m;
		if (aServer.GetModuleInfoByIndex(i, m) != KErrNone || !m.IsAvailable())
			continue;
		if (!(m.Capabilities() & TPositionModuleInfo::ECapabilitySatellite))
			continue;
		TInt v = 1;
		if (m.DeviceLocation() & TPositionModuleInfo::EDeviceInternal)
			v += 2;
		if (m.TechnologyType() == TPositionModuleInfo::ETechnologyTerminal)
			v += 1;
		if (v > voto)
			{
			voto = v;
			scelto = m.ModuleId();
			}
		}
	return scelto;
	}

TInt TAntenna::Accendi()
	{
	TInt e = iServer.Connect();
	if (e != KErrNone)
		return e;
	const TPositionModuleId modulo = Modulo(iServer);
	e = modulo == KNullUid ? iGps.Open(iServer) : iGps.Open(iServer, modulo);
	if (e != KErrNone)
		{
		iServer.Close();
		return e;
		}
	iAperto = ETrue;
	e = iGps.SetRequestor(CRequestor::ERequestorService, CRequestor::EFormatApplication, KNome);
	if (e == KErrNone)
		{
		// Letture parziali: e' cio' che porta i satelliti prima della posizione.
		TPositionUpdateOptions o(TTimeIntervalMicroSeconds(KSecondo), TTimeIntervalMicroSeconds(0),
			TTimeIntervalMicroSeconds(0), ETrue);
		e = iGps.SetUpdateOptions(o);
		}
	if (e != KErrNone)
		{
		Spegni();
		return e;
		}
	iDati.ClearSatellitesInView();
	iStato = ERicerca;
	Chiedi();
	return KErrNone;
	}

void TAntenna::Spegni()
	{
	if (iInCorso)
		{
		iGps.CancelRequest(EPositionerNotifyPositionUpdate);
		User::WaitForRequest(iAttesa);
		iInCorso = EFalse;
		}
	if (iAperto)
		{
		iGps.Close();
		iServer.Close();
		iAperto = EFalse;
		}
	iStato = ERiposo;
	}

void TAntenna::Chiedi()
	{
	iGps.NotifyPositionUpdate(iDati, iAttesa);
	iInCorso = ETrue;
	}

void TAntenna::Arrivata()
	{
	const TInt e = iAttesa.Int();
	iInCorso = EFalse;
	if (e == KErrNone || e == KPositionQualityLoss)
		iStato = ETrovata;
	else if (e == KPositionPartialUpdate || e == KErrTimedOut)
		iStato = ERicerca;
	else
		iStato = e;
	}

// Parte intera letta dai bit, perche' il processore non ha i numeri con la virgola.
// NaN e valori fuori da 0-360 diventano -1, cioe' «non si sa».
static TInt Intero(TReal32 aValore)
	{
	union { TReal32 iReale; TUint32 iBit; } u;
	u.iReale = aValore;
	if ((u.iBit << 1) == 0)
		return 0;
	const TInt esponente = TInt(u.iBit >> 23) - 127; // col segno meno supera 8
	if (esponente > 8)
		return -1;
	if (esponente < 0)
		return 0;
	const TInt v = TInt(((u.iBit & 0x7fffff) | 0x800000) >> (23 - esponente));
	return v <= 360 ? v : -1;
	}

void TAntenna::Scrivi(RFs& aFs, const TDesC& aFile)
	{
	TBuf8<KRiga> r(KTesta);
	iNumero++;
	r.AppendNum(iNumero);
	r.Append(';');
	r.AppendNum(iStato);
	r.Append(';');
	const TBool acceso = iStato == ERicerca || iStato == ETrovata;
	r.AppendNum(acceso ? iDati.NumSatellitesUsed() : 0);
	r.Append(';');
	const TInt n = acceso ? iDati.NumSatellitesInView() : 0;
	for (TInt i = 0; i < n && i < TInt(KPositionMaxSatellitesInView); i++)
		{
		TSatelliteData s;
		if (iDati.GetSatelliteData(i, s) != KErrNone)
			continue;
		r.AppendNum(s.SatelliteId());
		r.Append(',');
		r.AppendNum(Intero(s.Elevation()));
		r.Append(',');
		r.AppendNum(Intero(s.Azimuth()));
		r.Append(',');
		r.AppendNum(Max(-1, Min(99, s.SignalStrength())));
		r.Append(';');
		}
	r.AppendNum(iNumero);
	// Lunghezza fissa: il file non si accorcia mai e chi legge non lo trova vuoto.
	r.AppendFill(' ', KRiga - r.Length());
	Riscrivi(aFs, aFile, r);
	}

void Riscrivi(RFs& aFs, const TDesC& aFile, const TDesC8& aTesto)
	{
	RFile f;
	TInt e = f.Open(aFs, aFile, EFileWrite | EFileShareAny);
	if (e == KErrNotFound)
		e = f.Create(aFs, aFile, EFileWrite | EFileShareAny);
	if (e != KErrNone)
		return;
	f.Write(0, aTesto);
	f.Close();
	}

static TConRiserva<TApaAppInfo> gScheda;
static TConRiserva<RApaLsSession> gElenco;
static TConRiserva<TAntenna> gAntenna;

// Apre Nightfalls, cercandola per nome tra le applicazioni installate.
static void ApriApp()
	{
	RApaLsSession& ls = *gElenco.Crea();
	if (ls.Connect() != KErrNone)
		return;
	TInt e = ls.GetAllApps();
	// Appena acceso il telefono l'elenco puo' non essere ancora pronto.
	for (TInt i = 0; e != KErrNone && i < 20; i++)
		{
		User::After(KSecondo);
		e = ls.GetAllApps();
		}
	TApaAppInfo& a = *gScheda.Crea();
	while (e == KErrNone && ls.GetNextApp(a) == KErrNone)
		{
		if (a.iCaption.Compare(KApp) != 0)
			continue;
		// Queste funzioni pretendono una pila di pulizia aperta. Falliscono solo a memoria esaurita.
		TTrapHandler* t = User::MarkCleanupStack();
		CApaCommandLine* c = CApaCommandLine::NewL();
		c->SetExecutableNameL(a.iFullName);
		c->SetCommandL(EApaCommandRun);
		User::UnMarkCleanupStack(t);
		ls.StartApp(*c);
		break;
		}
	ls.Close();
	}

TBool Cartella(RFs& aFs, TDes& aCartella)
	{
	_LIT(KE, "E:\\Nightfalls\\");
	_LIT(KF, "F:\\Nightfalls\\");
	TUint x;
	aCartella = KE;
	if (aFs.Att(aCartella, x) == KErrNone)
		return ETrue;
	aCartella = KF;
	if (aFs.Att(aCartella, x) == KErrNone)
		return ETrue;
	aCartella = KE;
	return aFs.MkDirAll(aCartella) == KErrNone;
	}

// Avvia il processo della radio quando Java lo chiede. Se si chiude per un errore non si riprova
// con la stessa richiesta.
class TAvvioRadio
	{
public:
	TAvvioRadio(RFs& aFs, const TDesC& aCartella) : iFs(aFs), iAvviato(EFalse), iVista(0)
		{
		iFile = aCartella;
		iFile.Append(KRichiestaRadio);
		// Avanzo di una volta precedente: la radio non deve accendersi da sola.
		iFs.Delete(iFile);
		}
	TBool Giro();
private:
	RFs& iFs;
	TFileName iFile;
	RProcess iRadio;
	TBool iAvviato;
	TTime iVista;
	};

// ETrue finche' la radio e' in uso.
TBool TAvvioRadio::Giro()
	{
	TEntry f;
	const TBool c = iFs.Entry(iFile, f) == KErrNone;
	if (iAvviato)
		{
		if (iRadio.ExitType() == EExitPending)
			return ETrue;
		iRadio.Close();
		iAvviato = EFalse;
		}
	if (!c)
		iVista = 0;
	if (!c || f.iModified == iVista)
		return EFalse;
	iVista = f.iModified;
	if (iRadio.Create(KEseguibile, KModoRadio) != KErrNone)
		return EFalse;
	iAvviato = ETrue;
	iRadio.Resume();
	return ETrue;
	}
static TConRiserva<TAvvioRadio> gRadio;

static void Lavora(RFs& aFs)
	{
	TFileName risposta, richiesta;
	while (!Cartella(aFs, risposta))
		User::After(5 * KSecondo);
	TAvvioRadio& radio = *new (gRadio.iSpazio) TAvvioRadio(aFs, risposta);
	richiesta = risposta;
	risposta.Append(KRisposta);
	richiesta.Append(KRichiesta);

	TAntenna& a = *gAntenna.Crea();
	RTimer orologio;
	if (orologio.CreateLocal() != KErrNone)
		return;
	a.Scrivi(aFs, risposta);
	TTime vista(0);
	TInt eta = 0, riposo = 0;
	while (riposo < KRiposo)
		{
		TRequestStatus giro;
		orologio.After(giro, KSecondo);
		if (!a.iInCorso)
			User::WaitForRequest(giro);
		else
			{
			User::WaitForRequest(giro, a.iAttesa);
			const TBool scaduto = giro != KRequestPending;
			if (a.iAttesa != KRequestPending)
				{
				a.Arrivata();
				// Finite tutte e due: resta da ritirare il secondo segnale.
				if (scaduto)
					User::WaitForAnyRequest();
				else
					User::WaitForRequest(giro);
				}
			}
		if (radio.Giro())
			riposo = 0;
		TEntry f;
		const TBool c = aFs.Entry(richiesta, f) == KErrNone;
		if (c && f.iModified != vista)
			{
			vista = f.iModified;
			eta = 0;
			}
		else
			eta++;
		if (c && eta < KScadenza)
			{
			riposo = 0;
			if (!a.iAperto)
				{
				const TInt e = a.Accendi();
				if (e != KErrNone)
					a.iStato = e;
				}
			else if (!a.iInCorso)
				a.Chiedi();
			a.Scrivi(aFs, risposta);
			}
		else
			{
			riposo++;
			if (a.iAperto || a.iStato != ERiposo)
				{
				a.Spegni();
				a.Scrivi(aFs, risposta);
				}
			}
		}
	a.Spegni();
	orologio.Close();
	}

static TInt Programma()
	{
	if (!CTrapCleanup::New())
		return KErrNoMemory;
	RProcess::Rendezvous(KErrNone);
	TBuf<8> modo;
	if (User::CommandLineLength() <= modo.MaxLength())
		User::CommandLine(modo);
	if (modo == KModoRiquadro)
		{
		MostraRiquadro();
		return KErrNone;
		}
	if (modo == KModoRadio)
		{
		RFs disco;
		if (disco.Connect() == KErrNone)
			LavoraRadio(disco);
		return KErrNone;
		}
	RProcess riquadro;
	if (riquadro.Create(KEseguibile, KModoRiquadro) == KErrNone)
		{
		riquadro.Resume();
		riquadro.Close();
		}
	ApriApp();
	// Se un'altra copia e' gia' in funzione basta aver riaperto l'app.
	RMutex unica;
	if (unica.CreateGlobal(KNome) != KErrNone)
		return KErrNone;
	RFs fs;
	if (fs.Connect() == KErrNone)
		{
		Lavora(fs);
		fs.Close();
		}
	unica.Close();
	return KErrNone;
	}

// Chiamata da avvio.S. Prepara la memoria del thread come fa eexe.lib del kit Symbian.
extern "C" void Avvia(TBool aAltroThread, SStdEpocThreadCreateInfo& aDati)
	{
	TInt e = UserHeap::SetupThreadHeap(aAltroThread, aDati);
	if (e == KErrNone && aAltroThread)
		e = (*aDati.iFunction)(aDati.iPtr);
	else if (e == KErrNone)
		{
		User::InitProcess();
		e = Programma();
		}
	User::Exit(e);
	}
