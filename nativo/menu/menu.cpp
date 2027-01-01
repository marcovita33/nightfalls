// «Menu Nightfalls»: tutte le applicazioni del telefono in un posto solo, a gruppi, con tasti grandi.
// Programma nativo per Symbian 9.4 (Nokia 5230), senza Avkon: una finestra, un'immagine disegnata qui, il tocco.
// Non chiede permessi, non scrive file e non cambia il menu del telefono.
#include <e32base.h>
#include <e32std.h>
#include <u32std.h>
#include <w32std.h>
#include <fbs.h>
#include <apgcli.h>
#include <apgtask.h>
#include <apacmdln.h>
#include <viewcli.h>

const TInt KLatoMax = 640, KPuntiMax = KLatoMax * 360;
#include "disegno.h"

const TUint32 KUidMenu = 0xE4F19A29, KUidGps = 0xE4F19A27, KUidTelefono = 0x100058B3;
_LIT(KNome, "Menu Nightfalls");
_LIT(KNightfalls, "Nightfalls");

// Gli oggetti di sistema stanno qui, con una coda di riserva: le librerie del telefono possono
// usarli un poco piu' grandi di quelle pubblicate.
template <class T> struct TConRiserva
	{
	T& operator()() { return *reinterpret_cast<T*>(iSpazio); }
	TInt64 iSpazio[(sizeof(T) + 512 + 7) / 8];
	};
static TConRiserva<RWsSession> gWs;
static TConRiserva<RWindowGroup> gGruppo;
static TConRiserva<RWindow> gFinestra;
static TConRiserva<CWsScreenDevice> gSchermo;
static TConRiserva<TWsEvent> gEvento;
static TConRiserva<TWsRedrawEvent> gRidisegno;
static TConRiserva<TApaAppInfo> gScheda;
static TConRiserva<RApaLsSession> gElenco;
static CWindowGc* gGc;
static CFbsBitmap* gFoglio;

// ---- Applicazioni.
enum TPagina { ECasa = -1, EAltre = 6, ETutte = 7 };
const TInt KMaxApp = 250;
struct TApp
	{
	TUint32 iUid;
	TUint8 iSegno, iGruppo;
	TBuf<48> iNome;
	};
static TApp gApp[KMaxApp];
static TInt gQuante;
static TInt gMostra[KMaxApp];	// applicazioni della pagina aperta, in ordine
static TInt gMostrate;

static TInt Minuscola(TInt c)
	{
	return (c >= 'A' && c <= 'Z') || (c >= 0xc0 && c <= 0xde && c != 0xd7) ? c + 32 : c;
	}

static TInt Confronta(const TDesC& a, const TDesC& b)
	{
	const TUint16 *p = a.Ptr(), *q = b.Ptr();
	const TInt n = Min(a.Length(), b.Length());
	for (TInt i = 0; i < n; i++)
		{
		const TInt d = Minuscola(p[i]) - Minuscola(q[i]);
		if (d)
			return d;
		}
	return a.Length() - b.Length();
	}

static TBool Contiene(const TDesC& aNome, const char* aParola)
	{
	const TUint16* p = aNome.Ptr();
	for (TInt i = 0; i < aNome.Length(); i++)
		{
		TInt k = 0;
		while (aParola[k] && i + k < aNome.Length() && Minuscola(p[i + k]) == aParola[k])
			k++;
		if (!aParola[k])
			return ETrue;
		}
	return EFalse;
	}

static void Classifica(TApp& a)
	{
	a.iSegno = KS_app;
	a.iGruppo = EAltre;
	for (TInt i = 0; i < KQuanteNote; i++)
		if (KNote[i].iUid == a.iUid)
			{
			a.iSegno = KNote[i].iSegno;
			a.iGruppo = KNote[i].iGruppo;
			return;
			}
	for (TInt i = 0; i < KQuanteParole; i++)
		if (Contiene(a.iNome, KParole[i].iTesto))
			{
			a.iSegno = KParole[i].iSegno;
			a.iGruppo = KParole[i].iGruppo;
			return;
			}
	}

static void LeggiApp()
	{
	RApaLsSession& ls = gElenco();
	TInt e = ls.GetAllApps();
	// Appena acceso il telefono l'elenco puo' non essere ancora pronto.
	for (TInt i = 0; e != KErrNone && i < 10; i++)
		{
		User::After(500000);
		e = ls.GetAllApps();
		}
	if (e != KErrNone)
		return;
	TApaAppInfo& s = gScheda();
	TBuf8<256> doti;
	gQuante = 0;
	while (gQuante < KMaxApp && ls.GetNextApp(s) == KErrNone)
		{
		doti.FillZ(doti.MaxLength());
		doti.Zero();
		// Le applicazioni di servizio si dichiarano nascoste: il telefono non le mostra e noi neppure.
		if (ls.GetAppCapability(doti, s.iUid) == KErrNone
				&& reinterpret_cast<const TApaAppCapability*>(doti.Ptr())->iAppIsHidden)
			continue;
		TApp a;
		a.iUid = s.iUid.iUid;
		a.iNome = s.iCaption.Left(a.iNome.MaxLength());
		if (a.iUid == KUidMenu || a.iNome.Length() == 0)
			continue;
		Classifica(a);
		TInt i = gQuante++;
		for (; i > 0 && Confronta(gApp[i - 1].iNome, a.iNome) > 0; i--)
			gApp[i] = gApp[i - 1];
		gApp[i] = a;
		}
	}

static const TApp* PerUid(TUint32 aUid)
	{
	for (TInt i = 0; i < gQuante; i++)
		if (gApp[i].iUid == aUid)
			return &gApp[i];
	return NULL;
	}

static TBool Apri(TUint32 aUid)
	{
	TUid uid;
	uid.iUid = aUid;
	// «Nightfalls GPS» non ha finestre: va sempre riavviata, e' lei che riapre Nightfalls.
	if (aUid != KUidGps)
		{
		TApaTaskList l(gWs());
		TApaTask t = l.FindApp(uid);
		if (t.Exists())
			{
			t.BringToForeground();
			return ETrue;
			}
		}
	TApaAppInfo& s = gScheda();
	if (gElenco().GetAppInfo(s, uid) != KErrNone)
		return EFalse;
	// Queste funzioni pretendono una pila di pulizia aperta. Falliscono solo a memoria esaurita.
	TTrapHandler* p = User::MarkCleanupStack();
	CApaCommandLine* c = CApaCommandLine::NewL();
	c->SetExecutableNameL(s.iFullName);
	c->SetCommandL(EApaCommandRun);
	User::UnMarkCleanupStack(p);
	const TInt e = gElenco().StartApp(*c);
	delete c;
	return e == KErrNone;
	}

// Il tastierino per chiamare e' una vista dell'applicazione Telefono, che e' sempre accesa.
static TBool ApriTelefono()
	{
	static CVwsSessionWrapper* viste;
	if (!viste)
		{
		TTrapHandler* p = User::MarkCleanupStack();
		viste = CVwsSessionWrapper::NewL();
		User::UnMarkCleanupStack(p);
		}
	TUid app, vista;
	app.iUid = KUidTelefono;
	vista.iUid = 0x10282D81;
	const TInt e = viste->CreateActivateViewEvent(TVwsViewId(app, vista), vista, KNullDesC8());
	return e == KErrNone || Apri(KUidTelefono);
	}

static TBool ApriNightfalls()
	{
	if (PerUid(KUidGps))
		return Apri(KUidGps);
	for (TInt i = 0; i < gQuante; i++)
		if (gApp[i].iNome.Compare(KNightfalls) == 0)
			return Apri(gApp[i].iUid);
	return EFalse;
	}

static TBool ApriPrima(TUint32 aUno, TUint32 aDue, const char* aNome)
	{
	if (PerUid(aUno))
		return Apri(aUno);
	if (PerUid(aDue))
		return Apri(aDue);
	for (TInt i = 0; i < gQuante; i++)
		if (Contiene(gApp[i].iNome, aNome))
			return Apri(gApp[i].iUid);
	return Apri(aUno);
	}

// ---- Pagine.
_LIT(KTelefono, "Telefono");
_LIT(KMessaggi, "Messaggi");
_LIT(KContatti, "Contatti");
_LIT(KFotocamera, "Fotocamera");
_LIT(KComunica, "Comunica");
_LIT(KMedia, "Foto, musica");
_LIT(KInternet, "Internet");
_LIT(KOrienta, "Orientarsi");
_LIT(KStrumenti, "Strumenti");
_LIT(KImposta, "Impostazioni");
_LIT(KAltre, "Altre app");
_LIT(KTutte, "Tutte, A-Z");
_LIT(KIndietro, "Indietro");
_LIT(KVuoto, "Nessuna applicazione");
_LIT(KNonSiApre, "Questa app non si apre da qui.");

static const TDesC& NomePagina(TInt i)
	{
	switch (i)
		{
		case 0: return KComunica();
		case 1: return KMedia();
		case 2: return KInternet();
		case 3: return KOrienta();
		case 4: return KStrumenti();
		case 5: return KImposta();
		case EAltre: return KAltre();
		default: return KTutte();
		}
	}
static const TUint8 KSegnoPagina[] = { KS_chat, KS_galleria, KS_internet, KS_bussola, KS_chiave, KS_impostazioni, KS_altro, KS_app };

const TInt KTesta = 48, KPiede = 68, KRiga = 72, KMargine = 8;
const TInt KTastiCasa = 13, KTastoIndietro = 1000, KNessuno = -1;

static TInt gPagina = ECasa, gPremuto = KNessuno, gScorri, gScorriMax;
static TBool gErrore;
static TInt gMinuto = -1;

// Posto dei tasti della prima pagina: 0 Nightfalls, 1-4 ogni giorno, 5-12 gruppi.
static TRect PostoCasa(TInt i)
	{
	const TInt s = KMargine;
	if (gW > gH)
		{
		// Telefono girato: Nightfalls e le quattro di ogni giorno in alto, i gruppi in due file.
		const TInt alto = (gH - KTesta - 3 * s) / 3, w5 = (gW - 6 * s) / 5, w4 = (gW - 5 * s) / 4;
		if (i < 5)
			return TRect(TPoint(s + i * (w5 + s), KTesta), TSize(w5, alto));
		i -= 5;
		return TRect(TPoint(s + (i & 3) * (w4 + s), KTesta + (1 + (i >> 2)) * (alto + s)), TSize(w4, alto));
		}
	const TInt w = (gW - 3 * s) / 2, g = 84;
	if (i == 0)
		return TRect(TPoint(s, KTesta), TSize(gW - 2 * s, g));
	if (i < 5)
		return TRect(TPoint(s + ((i - 1) & 1) * (w + s), KTesta + (1 + ((i - 1) >> 1)) * (g + s)), TSize(w, g));
	const TInt y0 = KTesta + 3 * (g + s) + s, h = (gH - y0 - 4 * s) / 4;
	i -= 5;
	return TRect(TPoint(s + (i & 1) * (w + s), y0 + (i >> 1) * (h + s)), TSize(w, h));
	}

static void DisegnaTesta(const TDesC& aTitolo)
	{
	TTime t;
	t.HomeTime();
	const TDateTime d = t.DateTime();
	gMinuto = d.Minute();
	TBuf<8> ora;
	ora.AppendNumFixedWidth(d.Hour(), EDecimal, 2);
	ora.Append(':');
	ora.AppendNumFixedWidth(d.Minute(), EDecimal, 2);
	const TInt w = Larghezza(1, ora);
	Testo(1, aTitolo, KMargine + 4, 10, gW - w - 40, KLime);
	Testo(1, ora, gW - w - KMargine - 4, 10, w, KBianco);
	}

static void DisegnaCasa()
	{
	static const char* const mesi[] = { "gennaio", "febbraio", "marzo", "aprile", "maggio", "giugno", "luglio",
		"agosto", "settembre", "ottobre", "novembre", "dicembre" };
	TTime t;
	t.HomeTime();
	const TDateTime d = t.DateTime();
	TBuf<16> oggi;
	oggi.AppendNumFixedWidth(d.Day() + 1, EDecimal, d.Day() + 1 < 10 ? 1 : 2);
	oggi.Append(TChar(' '));
	for (const char* m = mesi[d.Month()]; *m; m++)
		oggi.Append(TChar(*m));
	DisegnaTesta(oggi);
	for (TInt i = 0; i < KTastiCasa; i++)
		{
		const TRect r = PostoCasa(i);
		const TInt x = r.iTl.iX, y = r.iTl.iY, w = r.iBr.iX - x, h = r.iBr.iY - y;
		const TBool giu = gPremuto == i;
		if (i < 5)
			{
			static const TUint8 segni[] = { KS_lampione, KS_telefono, KS_messaggi, KS_contatti, KS_fotocamera };
			const TDesC& nome = i == 0 ? KNightfalls() : i == 1 ? KTelefono() : i == 2 ? KMessaggi() : i == 3 ? KContatti() : KFotocamera();
			const TUint16 testo = i == 0 && !giu ? KNero : KBianco;
			Tasto(x, y, w, h, KLime, giu ? KPremuto : i == 0 ? KLime : KFondo);
			const TUint16 segno = i == 0 && !giu ? KNero : KLime;
			if (w > 250)
				{
				Glifo(KGrandi[segni[i]], x + 20, y + (h - 46) / 2, segno);
				Testo(2, nome, x + 84, y + (h - 38) / 2, w - 96, testo);
				}
			else if (gW > gH || w < 150)
				{
				Glifo(KGrandi[segni[i]], x + (w - 46) / 2, y + 6, segno);
				const TInt l = Min(w - 8, Larghezza(0, nome));
				Testo(0, nome, x + (w - l) / 2, y + h - 30, l, testo);
				}
			else
				{
				Glifo(KPiccoli[segni[i]], x + 9, y + (h - 34) / 2, segno);
				Testo(0, nome, x + 49, y + (h - 24) / 2, w - 54, testo);
				}
			}
		else
			{
			Tasto(x, y, w, h, giu ? KLime : KBordo, giu ? KPremuto : KNero);
			const TDesC& nome = NomePagina(i - 5);
			if (gW > gH)
				{
				Glifo(KPiccoli[KSegnoPagina[i - 5]], x + (w - 34) / 2, y + 14, KLime);
				const TInt l = Min(w - 8, Larghezza(0, nome));
				Testo(0, nome, x + (w - l) / 2, y + h - 32, l, KBianco);
				}
			else
				{
				Glifo(KPiccoli[KSegnoPagina[i - 5]], x + 8, y + (h - 34) / 2, KLime);
				Testo(0, nome, x + 47, y + (h - 24) / 2, w - 50, KBianco);
				}
			}
		}
	}

static void DisegnaElenco()
	{
	gSu = KTesta;
	gGiu = gH - KPiede;
	for (TInt i = 0; i < gMostrate; i++)
		{
		const TInt y = KTesta + i * KRiga - gScorri;
		if (y + KRiga <= gSu || y >= gGiu)
			continue;
		const TApp& a = gApp[gMostra[i]];
		if (gPremuto == i)
			Taglio(KMargine, y + 2, gW - 2 * KMargine - 8, KRiga - 4, 12, KPremuto);
		Glifo(KPiccoli[a.iSegno], 22, y + (KRiga - 34) / 2, KLime);
		Testo(1, a.iNome, 72, y + (KRiga - 29) / 2, gW - 72 - 26, KBianco);
		Rett(72, y + KRiga - 1, gW - 72 - 26, 1, KBordo);
		}
	if (!gMostrate)
		Testo(1, KVuoto, 22, KTesta + 24, gW - 44, KGrigio);
	if (gScorriMax > 0)
		{
		const TInt vista = gGiu - gSu, tutto = vista + gScorriMax, h = Max(40, vista * vista / tutto);
		Rett(gW - 8, gSu, 4, vista, KFondo);
		Rett(gW - 8, gSu + (vista - h) * gScorri / gScorriMax, 4, h, KLime);
		}
	gSu = 0;
	gGiu = gH;
	DisegnaTesta(NomePagina(gPagina));
	const TBool giu = gPremuto == KTastoIndietro;
	Tasto(KMargine, gH - KPiede + 6, gW - 2 * KMargine, KPiede - 12, KLime, giu ? KPremuto : KFondo);
	Glifo(KPiccoli[KS_indietro], KMargine + 14, gH - KPiede + 17, KLime);
	Testo(1, KIndietro, KMargine + 60, gH - KPiede + 20, gW - 100, KBianco);
	}

static void Disegna()
	{
	gSu = 0;
	gGiu = gH;
	Rett(0, 0, gW, gH, KNero);
	if (gPagina == ECasa)
		DisegnaCasa();
	else
		DisegnaElenco();
	if (gErrore)
		{
		Tasto(KMargine, gH / 2 - 40, gW - 2 * KMargine, 80, KLime, KFondo);
		const TInt w = Min(gW - 40, Larghezza(0, KNonSiApre));
		Testo(0, KNonSiApre, (gW - w) / 2, gH / 2 - 12, w, KBianco);
		}
	}

static void Copia()
	{
	gFoglio->LockHeap();
	TUint8* d = reinterpret_cast<TUint8*>(gFoglio->DataAddress());
	const TInt riga = CFbsBitmap::ScanLineLength(gW, EColor64K);
	for (TInt y = 0; y < gH; y++)
		Mem::Copy(d + y * riga, gPunti + y * gW, gW * 2);
	gFoglio->UnlockHeap();
	}

static void Mostra(TBool aRidisegna)
	{
	if (!gFoglio)
		return;
	if (aRidisegna)
		{
		Disegna();
		Copia();
		}
	RWindow& f = gFinestra();
	f.Invalidate();
	f.BeginRedraw();
	gGc->CWindowGc::Activate(f);
	gGc->CWindowGc::BitBlt(TPoint(0, 0), gFoglio);
	gGc->CWindowGc::Deactivate();
	f.EndRedraw();
	gWs().Flush();
	}

static TInt Misura()
	{
	const TSize s = gSchermo().CWsScreenDevice::SizeInPixels();
	if (gFoglio && s.iWidth == gW && s.iHeight == gH)
		return KErrNone;
	if (s.iWidth < 240 || s.iHeight < 240 || s.iWidth * s.iHeight > KLatoMax * 360)
		return KErrNotSupported;
	CFbsBitmap* b = new CFbsBitmap;
	if (!b)
		return KErrNoMemory;
	const TInt e = b->Create(s, EColor64K);
	if (e != KErrNone)
		{
		delete b;
		return e;
		}
	delete gFoglio;
	gFoglio = b;
	gW = s.iWidth;
	gH = s.iHeight;
	gFinestra().SetExtent(TPoint(0, 0), s);
	return KErrNone;
	}

static void VaiA(TInt aPagina)
	{
	gPagina = aPagina;
	gPremuto = KNessuno;
	gScorri = 0;
	gMostrate = 0;
	if (aPagina != ECasa)
		for (TInt i = 0; i < gQuante; i++)
			if (aPagina == ETutte || gApp[i].iGruppo == aPagina)
				gMostra[gMostrate++] = i;
	gScorriMax = Max(0, gMostrate * KRiga - (gH - KTesta - KPiede));
	}

static TInt Sotto(const TPoint& p)
	{
	if (gPagina == ECasa)
		{
		for (TInt i = 0; i < KTastiCasa; i++)
			if (PostoCasa(i).Contains(p))
				return i;
		return KNessuno;
		}
	if (p.iY >= gH - KPiede)
		return KTastoIndietro;
	if (p.iY < KTesta)
		return KNessuno;
	const TInt i = (p.iY - KTesta + gScorri) / KRiga;
	return i < gMostrate ? i : KNessuno;
	}

static void Scelta(TInt i)
	{
	TBool ok = ETrue;
	if (i == KTastoIndietro)
		VaiA(ECasa);
	else if (gPagina != ECasa)
		ok = Apri(gApp[gMostra[i]].iUid);
	else if (i >= 5)
		VaiA(i - 5);
	else if (i == 0)
		ok = ApriNightfalls();
	else if (i == 1)
		ok = ApriTelefono();
	else if (i == 2)
		ok = ApriPrima(0x100058C5, 0x100058C5, "messagg");
	else if (i == 3)
		ok = ApriPrima(0x101F4CCE, 0x101F4CCE, "rubrica");
	else
		ok = ApriPrima(0x101F857A, 0x101FFA86, "fotocamera");
	gErrore = !ok;
	}

// Un dito che si sposta piu' di cosi' sta scorrendo, non premendo.
const TInt KTremito = 14;
static TPoint gInizio;
static TInt gScorriInizio;
static TBool gGiuDito, gTrascina;

static void Tocco(const TPointerEvent& e)
	{
	if (e.iType == TPointerEvent::EButton1Down)
		{
		gGiuDito = ETrue;
		gTrascina = EFalse;
		gInizio = e.iPosition;
		gScorriInizio = gScorri;
		if (gErrore)
			{
			// Il primo tocco chiude l'avviso e basta.
			gErrore = EFalse;
			gGiuDito = EFalse;
			}
		else
			gPremuto = Sotto(e.iPosition);
		Mostra(ETrue);
		}
	else if (e.iType == TPointerEvent::EDrag && gGiuDito)
		{
		const TInt d = gInizio.iY - e.iPosition.iY;
		if (!gTrascina && Abs(d) <= KTremito && Abs(gInizio.iX - e.iPosition.iX) <= KTremito)
			return;
		gTrascina = ETrue;
		gPremuto = KNessuno;
		if (gPagina != ECasa)
			gScorri = Max(0, Min(gScorriMax, gScorriInizio + d));
		Mostra(ETrue);
		}
	else if (e.iType == TPointerEvent::EButton1Up && gGiuDito)
		{
		const TInt i = gPremuto;
		gGiuDito = EFalse;
		gPremuto = KNessuno;
		if (i != KNessuno && Sotto(e.iPosition) == i)
			Scelta(i);
		Mostra(ETrue);
		}
	}

static TInt ApriFinestra()
	{
	TInt e = RFbsSession::Connect();
	if (e != KErrNone)
		return e;
	RWsSession& ws = *new (gWs.iSpazio) RWsSession;
	e = ws.Connect();
	if (e != KErrNone)
		return e;
	CWsScreenDevice* s = new (gSchermo.iSpazio) CWsScreenDevice(ws);
	e = s->CWsScreenDevice::Construct();
	if (e != KErrNone)
		return e;
	CGraphicsContext* c;
	e = s->CWsScreenDevice::CreateContext(c);
	if (e != KErrNone)
		return e;
	gGc = static_cast<CWindowGc*>(c);
	RWindowGroup& g = *new (gGruppo.iSpazio) RWindowGroup(ws);
	e = g.Construct(1, ETrue);
	if (e != KErrNone)
		return e;
	g.EnableScreenChangeEvents();
	// Nome nel formato di CApaWindowGroupName: stato, identificatore, titolo, documento, divisi da zeri.
	// Cosi' il telefono riconosce il programma gia' aperto e lo riporta davanti invece di aprirne un altro.
	TBuf<48> n;
	_LIT(KStato, "00");
	n = KStato;
	n.Append(TChar(0));
	n.AppendNum(KUidMenu, EHex);
	n.Append(TChar(0));
	n.Append(KNome);
	n.Append(TChar(0));
	g.SetName(n);
	RWindow& f = *new (gFinestra.iSpazio) RWindow(ws);
	e = f.Construct(g, 2);
	if (e != KErrNone)
		return e;
	f.SetBackgroundColor(TRgb(0, 0, 0));
	// Il trascinamento serve per scorrere: di suo la finestra non lo riceve.
	f.PointerFilter(EPointerFilterDrag, 0);
	e = Misura();
	if (e == KErrNone)
		f.Activate();
	return e;
	}

// Il riquadro dei satelliti sta in «Nightfalls GPS» (../satelliti/riquadro.cpp). Il telefono non puo' avviarlo da solo
// all'accensione, quindi lo fa chi si apre per primo. Se e' gia' acceso, o se il programma manca, non succede nulla.
static void AccendiRiquadro()
	{
	_LIT(KProgramma, "nightfallsgps.exe");
	_LIT(KModo, "riquadro");
	RProcess p;
	if (p.Create(KProgramma, KModo) == KErrNone)
		{
		p.Resume();
		p.Close();
		}
	}

static void Lavora()
	{
	if (ApriFinestra() != KErrNone)
		return;
	Mostra(ETrue);
	AccendiRiquadro();
	new (gScheda.iSpazio) TApaAppInfo;
	// Senza le librerie del kit nessuno prepara gli oggetti globali: lo si fa qui.
	for (TInt i = 0; i < KMaxApp; i++)
		new (&gApp[i]) TApp;
	if ((new (gElenco.iSpazio) RApaLsSession)->Connect() != KErrNone)
		return;
	LeggiApp();
	RWsSession& ws = gWs();
	TWsEvent& ev = *new (gEvento.iSpazio) TWsEvent;
	TWsRedrawEvent& rd = *new (gRidisegno.iSpazio) TWsRedrawEvent;
	RTimer orologio;
	if (orologio.CreateLocal() != KErrNone)
		return;
	TRequestStatus evento, ridisegno, tic;
	TBool davanti = ETrue, conta = EFalse;
	ws.EventReady(&evento);
	ws.RedrawReady(&ridisegno);
	for (;;)
		{
		// L'ora si controlla solo quando il menu e' in vista: dietro alle altre applicazioni non consuma nulla.
		if (davanti && !conta)
			{
			orologio.After(tic, 5000000);
			conta = ETrue;
			}
		User::WaitForAnyRequest();
		if (evento != KRequestPending)
			{
			ws.GetEvent(ev);
			ws.EventReady(&evento);
			switch (ev.Type())
				{
				case EEventPointer:
					Tocco(*ev.Pointer());
					break;
				case EEventFocusLost:
					davanti = EFalse;
					gGiuDito = EFalse;
					gPremuto = KNessuno;
					break;
				case EEventFocusGained:
					{
					davanti = ETrue;
					// Le applicazioni possono essere cambiate mentre il menu stava dietro.
					LeggiApp();
					const TInt s = gScorri;
					VaiA(gPagina);
					gScorri = Min(s, gScorriMax);
					Mostra(ETrue);
					break;
					}
				case EEventScreenDeviceChanged:
					Misura();
					VaiA(gPagina);
					Mostra(ETrue);
					break;
				case EEventUser:
					{
					const TInt x = *reinterpret_cast<const TInt*>(ev.EventData());
					// Il telefono chiede di chiudere, per esempio quando la memoria sta finendo.
					if (x == EApaSystemEventShutdown)
						return;
					if (x == EApaSystemEventBroughtToForeground)
						{
						gErrore = EFalse;
						VaiA(ECasa);
						Mostra(ETrue);
						}
					break;
					}
				default:
					break;
				}
			}
		if (ridisegno != KRequestPending)
			{
			ws.GetRedraw(rd);
			ws.RedrawReady(&ridisegno);
			Mostra(EFalse);
			}
		if (conta && tic != KRequestPending)
			{
			conta = EFalse;
			TTime t;
			t.HomeTime();
			if (davanti && t.DateTime().Minute() != gMinuto)
				Mostra(ETrue);
			}
		}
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
		e = KErrNoMemory;
		if (CTrapCleanup::New())
			{
			RProcess::Rendezvous(KErrNone);
			Lavora();
			e = KErrNone;
			}
		}
	User::Exit(e);
	}
