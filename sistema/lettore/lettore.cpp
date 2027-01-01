// «Nightfalls Lettore»: copia sulla microSD la ROM del Nokia 5230 e l'elenco dei suoi pezzi.
// Serve a capire come Symbian comanda schermo, tocco, GPS e scheda, per scrivere i comandi di Nightfalls OS.
// Legge soltanto. La ROM e' leggibile da ogni programma, quindi non chiede permessi e non serve sbloccare il telefono.
// Non tocca registri, memoria interna o dati personali: scrive due file in E:\Nightfalls\chip\ e si chiude.
#include <e32base.h>
#include <e32std.h>
#include <e32svr.h>
#include <e32rom.h>
#include <u32std.h>
#include <f32file.h>
#include <hal.h>

_LIT(KDove, "?:\\Nightfalls\\chip\\");
_LIT(KRom, "rom.bin");
_LIT(KRapporto, "rapporto.txt");
_LIT(KTitolo, "Nightfalls Lettore");

const TInt KPagina = 4096;
const TInt KPagine = 16;
const TInt KBlocco = KPagina * KPagine;
const TUint32 KMinima = 0x100000;
const TUint32 KMassima = 0x8000000;
// Troppi buchi vogliono dire che l'indirizzo e' sbagliato: meglio fermarsi.
const TInt KBuchi = 1024;
const TInt KAttributi = 128;

static TUint32 gBlocco[KBlocco / 4];
static TUint32 gDa;
static TInt gInizio, gFine;
static volatile TInt gPagina;

// Un secondo thread legge: se una pagina non c'e' il nucleo ferma lui e non il programma.
static TInt Copia(TAny*)
	{
	for (TInt p = gInizio; p < gFine; p++)
		{
		gPagina = p;
		const volatile TUint32* da = reinterpret_cast<const TUint32*>(gDa) + p * (KPagina / 4);
		TUint32* a = gBlocco + p * (KPagina / 4);
		for (TInt i = 0; i < KPagina / 4; i++)
			a[i] = da[i];
		}
	gPagina = gFine;
	return KErrNone;
	}

// Legge aQuante pagine da aDa. Quelle che mancano restano a zero. Ritorna i buchi, o un errore negativo.
static TInt Leggi(TUint32 aDa, TInt aQuante)
	{
	Mem::FillZ(gBlocco, KBlocco);
	gDa = aDa;
	gInizio = 0;
	gFine = aQuante;
	TInt buchi = 0;
	while (gInizio < aQuante)
		{
		gPagina = gInizio;
		RThread t;
		const TInt e = t.Create(KNullDesC, Copia, 0x1000, NULL, NULL);
		if (e != KErrNone)
			return e;
		TRequestStatus s;
		t.Logon(s);
		t.Resume();
		User::WaitForRequest(s);
		const TBool bene = t.ExitType() == EExitKill && gPagina == aQuante;
		t.Close();
		if (bene)
			break;
		const TInt p = gPagina;
		Mem::FillZ(gBlocco + p * (KPagina / 4), KPagina);
		buchi++;
		gInizio = p + 1;
		}
	return buchi;
	}

class TRapporto
	{
public:
	TInt Apri(RFs& aFs, const TDesC& aNome) { return iFile.Replace(aFs, aNome, EFileWrite); }
	void Numero(const TDesC8& aNome, TUint32 aValore)
		{
		TBuf8<80> r(aNome);
		r.Append(' ');
		r.AppendNum(aValore, EHex);
		Riga(r);
		}
	void Nome(const TDesC8& aCosa, const TDesC& aNome)
		{
		// I nomi degli oggetti sono in ASCII; quello che non lo e' diventa un punto interrogativo.
		TBuf8<300> r(aCosa);
		r.Append(' ');
		for (TInt i = 0; i < aNome.Length() && r.Length() < 296; i++)
			r.Append(aNome[i] < 0x20 || aNome[i] > 0x7e ? '?' : aNome[i]);
		Riga(r);
		}
	void Riga(TDes8& aRiga) { aRiga.Append('\n'); iFile.Write(aRiga); }
	void Chiudi() { iFile.Flush(); iFile.Close(); }
private:
	RFile iFile;
	};

template <class T> static void Elenca(TRapporto& aR, const TDesC8& aCosa)
	{
	T cerca;
	TFullName n;
	while (cerca.Next(n) == KErrNone)
		aR.Nome(aCosa, n);
	}

static void Notizie(TRapporto& aR, const TRomHeader& aH)
	{
	aR.Numero(_L8("rom.base"), aH.iRomBase);
	aR.Numero(_L8("rom.lunga"), aH.iRomSize);
	aR.Numero(_L8("rom.non_compressa"), aH.iUncompressedSize);
	aR.Numero(_L8("rom.radice"), aH.iRomRootDirectoryList);
	aR.Numero(_L8("rom.primario"), aH.iPrimaryFile);
	aR.Numero(_L8("rom.dati_nucleo"), aH.iKernDataAddress);
	for (TInt i = 0; i < KAttributi; i++)
		{
		// Il numero di serie identifica questo telefono: qui non serve.
		if (i == HALData::ESerialNumber)
			continue;
		TInt v = 0;
		if (HAL::Get(HALData::TAttribute(i), v) != KErrNone)
			continue;
		TBuf8<16> n(_L8("hal."));
		n.AppendNum(i);
		aR.Numero(n, v);
		}
	Elenca<TFindLogicalDevice>(aR, _L8("ldd"));
	Elenca<TFindPhysicalDevice>(aR, _L8("pdd"));
	Elenca<TFindLibrary>(aR, _L8("dll"));
	Elenca<TFindChunk>(aR, _L8("chunk"));
	}

static TInt CopiaRom(RFs& aFs, const TDesC& aNome, TUint32 aBase, TUint32 aLunga, TRapporto& aR)
	{
	RFile f;
	TInt e = f.Replace(aFs, aNome, EFileWrite);
	if (e != KErrNone)
		return e;
	TUint32 somma = 0;
	TInt buchi = 0;
	for (TUint32 o = 0; e == KErrNone && o < aLunga; o += KBlocco)
		{
		const TInt n = TInt(Min(aLunga - o, TUint32(KBlocco)));
		const TInt b = Leggi(aBase + o, (n + KPagina - 1) / KPagina);
		if (b < 0)
			{
			e = b;
			break;
			}
		buchi += b;
		if (buchi > KBuchi)
			{
			e = KErrCorrupt;
			break;
			}
		if (b > 0)
			aR.Numero(_L8("buco"), aBase + o);
		const TPtrC8 dati(reinterpret_cast<const TUint8*>(gBlocco), n);
		Mem::Crc32(somma, dati.Ptr(), n);
		e = f.Write(dati);
		}
	if (e == KErrNone)
		e = f.Flush();
	f.Close();
	aR.Numero(_L8("rom.buchi"), buchi);
	aR.Numero(_L8("rom.crc32"), somma);
	return e;
	}

static TInt Lavora()
	{
	RFs fs;
	TInt e = fs.Connect();
	if (e != KErrNone)
		return e;
	const TRomHeader& h = *reinterpret_cast<const TRomHeader*>(UserSvr::RomHeaderAddress());
	const TUint32 base = h.iRomBase, lunga = h.iRomSize;
	if (base != UserSvr::RomHeaderAddress() || lunga < KMinima || lunga > KMassima)
		e = KErrNotSupported;
	// Solo la microSD: la memoria del telefono non si scrive.
	TFileName dove(KDove);
	TInt disco = -1;
	const TInt prova[] = { EDriveE, EDriveF };
	for (TInt i = 0; e == KErrNone && disco < 0 && i < 2; i++)
		{
		TDriveInfo d;
		if (fs.Drive(d, prova[i]) == KErrNone && (d.iDriveAtt & KDriveAttRemovable) && d.iType != EMediaNotPresent)
			disco = prova[i];
		}
	if (e == KErrNone && disco < 0)
		e = KErrNotReady;
	if (e == KErrNone)
		{
		TVolumeInfo v;
		e = fs.Volume(v, disco);
		if (e == KErrNone && v.iFree < TInt64(lunga) + 0x100000)
			e = KErrDiskFull;
		}
	if (e == KErrNone)
		{
		dove[0] = TText('A' + disco);
		e = fs.MkDirAll(dove);
		if (e == KErrAlreadyExists)
			e = KErrNone;
		}
	if (e == KErrNone)
		{
		TFileName n(dove);
		n.Append(KRapporto);
		TRapporto r;
		e = r.Apri(fs, n);
		if (e == KErrNone)
			{
			Notizie(r, h);
			n = dove;
			n.Append(KRom);
			e = CopiaRom(fs, n, base, lunga, r);
			// L'ultima riga dice che il lavoro e' arrivato in fondo.
			r.Numero(_L8("fine"), TUint32(e));
			r.Chiudi();
			}
		}
	fs.Close();
	return e;
	}

static void Avvisa(const TDesC& aTesto)
	{
	RNotifier n;
	if (n.Connect() != KErrNone)
		return;
	TInt tasto;
	TRequestStatus s;
	n.Notify(KTitolo, aTesto, _L("Ok"), KNullDesC, tasto, s);
	User::WaitForRequest(s);
	n.Close();
	}

static TInt Programma()
	{
	User::SetJustInTime(EFalse);
	RMutex unica;
	if (unica.CreateGlobal(_L("NightfallsLettore")) != KErrNone)
		return KErrNone;
	RNotifier n;
	if (n.Connect() == KErrNone)
		{
		n.InfoPrint(_L("Leggo il chip: un paio di minuti"));
		n.Close();
		}
	const TInt e = Lavora();
	TBuf<80> t;
	if (e == KErrNone)
		t = _L("Finito. Puoi togliere l'app.");
	else if (e == KErrNotReady)
		t = _L("Manca la microSD.");
	else if (e == KErrDiskFull)
		t = _L("Sulla microSD non c'\x00e8 spazio.");
	else
		{
		t = _L("Non riuscito, errore ");
		t.AppendNum(e);
		}
	Avvisa(t);
	unica.Close();
	return e;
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
