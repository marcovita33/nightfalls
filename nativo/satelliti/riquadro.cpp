// Il riquadro dei satelliti nella schermata iniziale: «nightfallsgps.exe riquadro».
// La schermata iniziale di questo Symbian non accetta riquadri di altri, quindi questa e' una finestra piccola che sta
// sopra e si mostra solo quando davanti c'e' la schermata iniziale. Non prende mai il fuoco e, a GPS spento, aspetta e basta.
// Un tocco accende il GPS, un altro lo spegne; trascinandola si sposta.
#include "comune.h"
#include <w32std.h>
#include <fbs.h>
#include <apgtask.h>
#include <apgcli.h>
#include <apacmdln.h>

const TInt KLargo = 344, KAlto = 84, KPuntiMax = KLargo * KAlto;
#include "../menu/disegno.h"

// La schermata iniziale: quella attuale di S60 e quella delle versioni prima.
const TUint32 KUidCasa = 0x102750F0, KUidCasaVecchia = 0x101FD64C;
// Dopo un quarto d'ora il GPS si spegne da solo: dimenticato acceso scarica la batteria.
const TInt KAcceso = 15 * 60 * KSecondo;
const TInt KTremito = 14;
_LIT(KUnico, "Nightfalls riquadro");
_LIT(KPosto, "riquadro.txt");

static TConRiserva<RWsSession> gWs;
static TConRiserva<RWindowGroup> gGruppo;
static TConRiserva<RWindow> gFinestra;
static TConRiserva<CWsScreenDevice> gSchermo;
static TConRiserva<TWsEvent> gEvento;
static TConRiserva<TWsRedrawEvent> gRidisegno;
static TConRiserva<TAntenna> gAntenna;
static CWindowGc* gGc;
static CFbsBitmap* gFoglio;
static TInt gX, gY, gVoluta = -1;		// gVoluta: altezza scelta da chi usa il telefono, col telefono dritto
static TInt gSchermoW, gSchermoH;
static TBool gInVista, gPremuto;
static TTime gInizio;

// Il diario: sulla memory card resta scritto che cosa e' successo, perche' qui il telefono vero non si puo' guardare.
// Tiene solo identificatori di programmi e codici d'errore, e quando e' pieno smette.
_LIT(KDiario, "riquadro-diario.txt");
_LIT(KElenco, "app.txt");
static TConRiserva<TBuf8<3000> > gDiario;
static TConRiserva<TFileName> gFileDiario;
static TConRiserva<RApaLsSession> gElenco;
static TConRiserva<TApaAppInfo> gScheda;
static RFs* gFs;		// 0: niente memory card, niente diario
static TInt gPasso;		// a che punto e' arrivata l'apertura della finestra
static TUint32 gDavanti;

static void Annota(const TDesC8& aCosa, TInt aNumero, TUint aUid = 0)
	{
	TDes8& d = *reinterpret_cast<TBuf8<3000>*>(gDiario.iSpazio);
	if (!gFs || d.Length() + aCosa.Length() + 40 > d.MaxLength())
		return;
	d.AppendNum(TInt(User::TickCount() >> 6));		// secondi dall'accensione, circa
	d.Append(' ');
	d.Append(aCosa);
	d.Append(' ');
	d.AppendNum(aNumero);
	if (aUid)
		{
		d.Append(' ');
		d.AppendNum(aUid, EHex);
		}
	d.Append('\r');
	d.Append('\n');
	Riscrivi(*gFs, *reinterpret_cast<TFileName*>(gFileDiario.iSpazio), d);
	}

static void ApriDiario(RFs& aFs, const TDesC& aCartella)
	{
	TFileName& n = *gFileDiario.Crea();
	n = aCartella;
	n.Append(KDiario);
	TBuf8<3000>& d = *gDiario.Crea();
	RFile f;
	if (f.Open(aFs, n, EFileRead | EFileShareAny) == KErrNone)
		{
		// Si continua quello di prima, finche' c'e' posto per un'altra volta intera.
		if (f.Read(d) != KErrNone || d.Length() > 1500)
			d.SetLength(0);
		f.Close();
		if (!d.Length())
			aFs.Delete(n);
		}
	gFs = &aFs;
	_LIT8(KInizio, "inizio versione");
	Annota(KInizio, 121);
	}

// Identificatore e nome di ogni programma installato: il tema puo' cambiare un'icona solo se ne conosce l'identificatore.
static void ScriviElenco(RFs& aFs, const TDesC& aCartella)
	{
	_LIT8(KApp, "elenco app");
	RApaLsSession& ls = *gElenco.Crea();
	TInt e = ls.Connect();
	if (e != KErrNone)
		{
		Annota(KApp, e);
		return;
		}
	e = ls.GetAllApps();
	TFileName n(aCartella);
	n.Append(KElenco);
	RFile f;
	if (e == KErrNone)
		{
		aFs.Delete(n);
		e = f.Create(aFs, n, EFileWrite | EFileShareAny);
		}
	if (e == KErrNone)
		{
		TApaAppInfo& a = *gScheda.Crea();
		TInt quante = 0, posto = 0;
		while (ls.GetNextApp(a) == KErrNone)
			{
			TBuf8<80> r;
			r.AppendNum(TUint(a.iUid.iUid), EHex);
			r.Append(' ');
			const TInt c = Min(a.iCaption.Length(), 60);
			for (TInt i = 0; i < c; i++)
				r.Append(a.iCaption[i] < 256 ? a.iCaption[i] : '?');
			r.Append('\r');
			r.Append('\n');
			f.Write(posto, r);
			posto += r.Length();
			quante++;
			}
		f.Close();
		e = quante;
		}
	Annota(KApp, e);
	ls.Close();
	}

static RWsSession& Ws() { return *reinterpret_cast<RWsSession*>(gWs.iSpazio); }
static RWindowGroup& Gruppo() { return *reinterpret_cast<RWindowGroup*>(gGruppo.iSpazio); }
static RWindow& Finestra() { return *reinterpret_cast<RWindow*>(gFinestra.iSpazio); }
static CWsScreenDevice& Schermo() { return *reinterpret_cast<CWsScreenDevice*>(gSchermo.iSpazio); }

static void Disegna(TAntenna& a)
	{
	const TBool acceso = a.iAperto, trovata = a.iStato == ETrovata;
	gSu = 0;
	gGiu = gH;
	Rett(0, 0, gW, gH, KNero);
	Tasto(0, 0, gW, gH, acceso ? KLime : KBordo, gPremuto ? KPremuto : KFondo);
	Glifo(KPiccoli[KS_satellite], 12, (gH - 34) / 2, acceso ? KLime : KGrigio);

	TBuf<32> su, giu;
	TInt visti = 0, usati = 0;
	const TInt x0 = gW - 12 - 12 * 8;
	if (acceso)
		{
		// Una colonna per satellite, alta quanto il segnale; piena se serve alla posizione.
		const TInt n = Min(a.iDati.NumSatellitesInView(), TInt(KPositionMaxSatellitesInView));
		for (TInt i = 0; i < n; i++)
			{
			TSatelliteData s;
			if (a.iDati.GetSatelliteData(i, s) != KErrNone)
				continue;
			if (s.IsUsed())
				usati++;
			if (visti < 12)
				{
				const TInt h = 4 + Max(0, Min(50, s.SignalStrength()));
				Rett(x0 + visti * 8, gH - 14 - h, 6, h, s.IsUsed() ? KLime : KGrigio);
				}
			visti++;
			}
		if (!visti)
			Rett(x0, gH - 16, 12 * 8 - 2, 2, KBordo);
		}
	if (trovata)
		{
		_LIT(KTrovata, "Posizione trovata");
		su = KTrovata;
		}
	else if (acceso)
		{
		_LIT(KCerco, "Cerco");
		_LIT(KDa, ", ");
		_LIT(KMin, " min");
		su = KCerco;
		TTime ora;
		ora.HomeTime();
		TTimeIntervalMinutes minuti;
		if (ora.MinutesFrom(gInizio, minuti) == KErrNone && minuti.Int() > 0 && minuti.Int() < 100)
			{
			su.Append(KDa);
			su.AppendNum(minuti.Int());
			su.Append(KMin);
			}
		else
			{
			_LIT(KPunti, "...");
			su.Append(KPunti);
			}
		}
	else
		{
		_LIT(KSatelliti, "Satelliti");
		su = KSatelliti;
		}
	if (acceso)
		{
		_LIT(KVisti, " visti, ");
		_LIT(KUsati, " usati");
		giu.AppendNum(visti);
		giu.Append(KVisti);
		giu.AppendNum(usati);
		giu.Append(KUsati);
		}
	else if (a.iStato < 0)
		{
		_LIT(KErrore, "Il GPS non risponde: riprova");
		giu = KErrore;
		}
	else
		{
		_LIT(KTocca, "Tocca per cercarli");
		giu = KTocca;
		}
	const TInt largo = (acceso ? x0 : gW - 12) - 62;
	Testo(trovata ? 0 : 1, su, 58, trovata ? 14 : 10, largo, KBianco);
	Testo(0, giu, 58, 44, largo, acceso ? KLime : KGrigio);
	}

static void Mostra(TAntenna& a, TBool aRidisegna)
	{
	if (!gInVista)
		return;
	if (aRidisegna)
		{
		Disegna(a);
		gFoglio->LockHeap();
		TUint8* d = reinterpret_cast<TUint8*>(gFoglio->DataAddress());
		const TInt riga = CFbsBitmap::ScanLineLength(KLargo, EColor64K);
		for (TInt y = 0; y < gH; y++)
			Mem::Copy(d + y * riga, gPunti + y * gW, gW * 2);
		gFoglio->UnlockHeap();
		}
	RWindow& f = Finestra();
	f.Invalidate();
	f.BeginRedraw();
	gGc->CWindowGc::Activate(f);
	gGc->CWindowGc::BitBlt(TPoint(0, 0), gFoglio);
	gGc->CWindowGc::Deactivate();
	f.EndRedraw();
	Ws().Flush();
	}

static void Colloca()
	{
	const TSize s = Schermo().CWsScreenDevice::SizeInPixels();
	gSchermoW = s.iWidth;
	gSchermoH = s.iHeight;
	gX = (gSchermoW - gW) / 2;
	// Di suo sta sotto la meta': in alto ci sono ora e collegamenti, in fondo i tasti.
	gY = gSchermoH > gSchermoW && gVoluta >= 0 ? gVoluta : gSchermoH * 6 / 10;
	gY = Max(0, Min(gSchermoH - gH, gY));
	Finestra().SetExtent(TPoint(gX, gY), TSize(gW, gH));
	}

// Davanti c'e' la schermata iniziale? Il nome di ogni gruppo di finestre comincia con stato e identificatore del programma.
static TBool DavantiCasa()
	{
	const TInt g = Ws().GetFocusWindowGroup();
	TBuf<256> n;
	const TInt e = Ws().GetWindowGroupNameFromIdentifier(g, n);
	if (e != KErrNone)
		{
		_LIT8(KSenzaNome, "davanti senza nome");
		if (gDavanti)
			Annota(KSenzaNome, e);
		gDavanti = 0;
		return EFalse;
		}
	const TUint16* p = n.Ptr();
	const TUint16* const fine = p + n.Length();
	while (p < fine && *p)
		p++;
	TUint32 uid = 0;
	for (p++; p < fine && *p; p++)
		uid = uid << 4 | (*p <= '9' ? *p - '0' : (*p | 32) - 'a' + 10);
	const TBool casa = uid == KUidCasa || uid == KUidCasaVecchia;
	if (uid != gDavanti)
		{
		_LIT8(KDavanti, "davanti");
		gDavanti = uid;
		Annota(KDavanti, casa, uid);
		}
	return casa;
	}

static void Aggiorna(TAntenna& a)
	{
	const TBool v = DavantiCasa();
	if (v)
		// Priorita' 1: sopra la schermata iniziale, e fuori dall'elenco dei programmi aperti.
		Gruppo().SetOrdinalPosition(0, 1);
	if (v == gInVista)
		{
		Ws().Flush();
		return;
		}
	gInVista = v;
	gPremuto = EFalse;
	Finestra().SetVisible(v);
	Ws().Flush();
	Mostra(a, ETrue);
	}

static TInt ApriFinestra()
	{
	TInt e = RFbsSession::Connect();
	if (e != KErrNone)
		return e;
	gPasso++;
	RWsSession& ws = *new (gWs.iSpazio) RWsSession;
	e = ws.Connect();
	if (e != KErrNone)
		return e;
	gPasso++;
	CWsScreenDevice* s = new (gSchermo.iSpazio) CWsScreenDevice(ws);
	e = s->CWsScreenDevice::Construct();
	if (e != KErrNone)
		return e;
	gPasso++;
	CGraphicsContext* c;
	e = s->CWsScreenDevice::CreateContext(c);
	if (e != KErrNone)
		return e;
	gPasso++;
	gGc = static_cast<CWindowGc*>(c);
	RWindowGroup& g = *new (gGruppo.iSpazio) RWindowGroup(ws);
	e = g.Construct(1, EFalse);
	if (e != KErrNone)
		return e;
	gPasso++;
	g.EnableScreenChangeEvents();
	e = g.EnableFocusChangeEvents();
	if (e != KErrNone)
		return e;
	gPasso++;
	// Nascosto (0x20) e con un identificatore suo: con quello di Nightfalls GPS il telefono, toccando
	// quell'icona, porterebbe davanti il riquadro invece di aprire Nightfalls.
	TBuf<48> n;
	_LIT(KStato, "20");
	_LIT(KIdentita, "e4f19a2a");
	_LIT(KNome, "Riquadro satelliti");
	n = KStato;
	n.Append(TChar(0));
	n.Append(KIdentita);
	n.Append(TChar(0));
	n.Append(KNome);
	n.Append(TChar(0));
	g.SetName(n);
	RWindow& f = *new (gFinestra.iSpazio) RWindow(ws);
	e = f.Construct(g, 2);
	if (e != KErrNone)
		return e;
	gPasso++;
	f.SetBackgroundColor(TRgb(0, 0, 0));
	f.PointerFilter(EPointerFilterDrag, 0);
	// Il dito che esce dal riquadro mentre lo sposta resta suo fino a quando si alza.
	f.SetPointerGrab(ETrue);
	gFoglio = new CFbsBitmap;
	if (!gFoglio)
		return KErrNoMemory;
	e = gFoglio->Create(TSize(KLargo, KAlto), EColor64K);
	if (e != KErrNone)
		return e;
	gPasso++;
	gW = KLargo;
	gH = KAlto;
	Colloca();
	f.SetVisible(EFalse);
	f.Activate();
	ws.Flush();
	return KErrNone;
	}

static void LeggiPosto(RFs& aFs, const TDesC& aFile)
	{
	RFile f;
	if (f.Open(aFs, aFile, EFileRead | EFileShareAny) != KErrNone)
		return;
	TBuf8<4> t;
	if (f.Read(t) == KErrNone && t.Length() == 4)
		{
		TInt y = 0;
		for (TInt i = 0; i < 4; i++)
			{
			const TInt c = t[i] - '0';
			if (c < 0 || c > 9)
				{
				y = -1;
				break;
				}
			y = y * 10 + c;
			}
		gVoluta = y;
		}
	f.Close();
	}

static void Accendi(TAntenna& a, RTimer& aSpegni, TRequestStatus& aFine, TBool& aConta)
	{
	if (a.iAperto)
		{
		a.Spegni();
		if (aConta)
			{
			aSpegni.Cancel();
			User::WaitForRequest(aFine);
			aConta = EFalse;
			}
		return;
		}
	gInizio.HomeTime();
	const TInt e = a.Accendi();
	_LIT8(KGps, "gps acceso, esito");
	Annota(KGps, e);
	if (e != KErrNone)
		{
		a.iStato = e;
		return;
		}
	aSpegni.After(aFine, KAcceso);
	aConta = ETrue;
	}

static void Lavora(RFs& aFs)
	{
	TAntenna& a = *gAntenna.Crea();
	TFileName posto;
	const TBool scrivibile = Cartella(aFs, posto);
	const TFileName cartella(posto);
	if (scrivibile)
		ApriDiario(aFs, cartella);
	posto.Append(KPosto);
	if (scrivibile)
		LeggiPosto(aFs, posto);
	RTimer spegni;
	if (spegni.CreateLocal() != KErrNone)
		return;
	const TInt aperta = ApriFinestra();
	_LIT8(KPassi, "finestra, passi fatti");
	_LIT8(KEsito, "finestra, esito");
	Annota(KPassi, gPasso);
	Annota(KEsito, aperta);
	if (aperta != KErrNone)
		return;
	RWsSession& ws = Ws();
	TWsEvent& ev = *gEvento.Crea();
	TWsRedrawEvent& rd = *gRidisegno.Crea();
	TRequestStatus evento, ridisegno, fine;
	TBool conta = EFalse, giu = EFalse, trascina = EFalse;
	TInt ditoY = 0, partenzaY = 0;
	ws.EventReady(&evento);
	ws.RedrawReady(&ridisegno);
	Aggiorna(a);
	if (scrivibile)
		ScriviElenco(aFs, cartella);
	for (;;)
		{
		User::WaitForAnyRequest();
		if (evento != KRequestPending)
			{
			ws.GetEvent(ev);
			ws.EventReady(&evento);
			switch (ev.Type())
				{
				case EEventPointer:
					{
					const TPointerEvent& p = *ev.Pointer();
					// Rispetto allo schermo: la finestra si muove insieme al dito.
					const TInt y = p.iParentPosition.iY;
					if (p.iType == TPointerEvent::EButton1Down)
						{
						giu = gPremuto = ETrue;
						trascina = EFalse;
						ditoY = y;
						partenzaY = gY;
						Mostra(a, ETrue);
						}
					else if (p.iType == TPointerEvent::EDrag && giu)
						{
						if (!trascina && Abs(y - ditoY) <= KTremito)
							break;
						trascina = ETrue;
						gY = Max(0, Min(gSchermoH - gH, partenzaY + y - ditoY));
						Finestra().SetPosition(TPoint(gX, gY));
						ws.Flush();
						}
					else if (p.iType == TPointerEvent::EButton1Up && giu)
						{
						giu = gPremuto = EFalse;
						if (!trascina)
							Accendi(a, spegni, fine, conta);
						else if (gSchermoH > gSchermoW)
							{
							gVoluta = gY;
							if (scrivibile)
								{
								TBuf8<4> t;
								t.AppendNumFixedWidth(gY, EDecimal, 4);
								Riscrivi(aFs, posto, t);
								}
							}
						Mostra(a, ETrue);
						}
					break;
					}
				case EEventFocusGroupChanged:
					giu = EFalse;
					Aggiorna(a);
					break;
				case EEventScreenDeviceChanged:
					giu = EFalse;
					Colloca();
					Aggiorna(a);
					Mostra(a, ETrue);
					break;
				case EEventUser:
					if (*reinterpret_cast<const TInt*>(ev.EventData()) == EApaSystemEventShutdown)
						{
						_LIT8(KChiuso, "chiuso dal telefono");
						Annota(KChiuso, 0);
						a.Spegni();
						return;
						}
					break;
				default:
					break;
				}
			}
		if (ridisegno != KRequestPending)
			{
			ws.GetRedraw(rd);
			ws.RedrawReady(&ridisegno);
			Mostra(a, EFalse);
			}
		if (a.iInCorso && a.iAttesa != KRequestPending)
			{
			a.Arrivata();
			if (a.iStato < 0)
				{
				// Spegni() riporta a riposo: l'errore va tenuto, per dirlo.
				const TInt e = a.iStato;
				Accendi(a, spegni, fine, conta);
				a.iStato = e;
				}
			else
				a.Chiedi();
			Mostra(a, ETrue);
			}
		if (conta && fine != KRequestPending)
			{
			conta = EFalse;
			a.Spegni();
			Mostra(a, ETrue);
			}
		}
	}

void MostraRiquadro()
	{
	RMutex unico;
	if (unico.CreateGlobal(KUnico) != KErrNone)
		return;
	RFs fs;
	if (fs.Connect() == KErrNone)
		{
		Lavora(fs);
		fs.Close();
		}
	unico.Close();
	}
