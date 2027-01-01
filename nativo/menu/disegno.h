// Disegno a mano su un'immagine a 16 bit: lo usano Menu Nightfalls e il riquadro dei satelliti (../satelliti/riquadro.cpp).
// Chi lo include definisce prima KPuntiMax, cioe' quanti punti ha al massimo la sua immagine.
#ifndef DISEGNO_H
#define DISEGNO_H

struct TGlifo { TInt32 iDove; TInt16 iLargo, iAlto, iX, iY, iPasso; };
struct TNota { TUint32 iUid; TUint8 iSegno, iGruppo; };
struct TParola { const char* iTesto; TUint8 iSegno, iGruppo; };
#include "disegni.h"

// ---- Disegno: una copia dello schermo a 16 bit per punto.
static TUint16 gPunti[KPuntiMax];
static TInt gW, gH;
static TInt gSu, gGiu;		// fascia verticale in cui si puo' disegnare

#define RGB565(r, g, b) TUint16((((r) & 0xf8) << 8) | (((g) & 0xfc) << 3) | ((b) >> 3))
const TUint16 KNero = RGB565(0, 0, 0), KLime = RGB565(0xb9, 0xff, 0x00), KBianco = RGB565(0xf2, 0xf4, 0xe8),
	KFondo = RGB565(0x12, 0x17, 0x0a), KBordo = RGB565(0x3f, 0x4c, 0x12), KPremuto = RGB565(0x4c, 0x66, 0x06),
	KGrigio = RGB565(0xa8, 0xb0, 0x90);

static void Rett(TInt x, TInt y, TInt w, TInt h, TUint16 c)
	{
	const TInt x1 = Min(gW, x + w), y1 = Min(gGiu, y + h);
	for (TInt j = Max(gSu, y); j < y1; j++)
		{
		TUint16* p = gPunti + j * gW;
		for (TInt i = Max(0, x); i < x1; i++)
			p[i] = c;
		}
	}

// Rettangolo con gli angoli tagliati, il segno di Nightfalls.
static void Taglio(TInt x, TInt y, TInt w, TInt h, TInt t, TUint16 c)
	{
	for (TInt j = 0; j < h; j++)
		{
		const TInt d = Max(0, Max(t - j, t - (h - 1 - j)));
		Rett(x + d, y + j, w - 2 * d, 1, c);
		}
	}

static void Tasto(TInt x, TInt y, TInt w, TInt h, TUint16 aBordo, TUint16 aFondo)
	{
	Taglio(x, y, w, h, 12, aBordo);
	Taglio(x + 2, y + 2, w - 4, h - 4, 11, aFondo);
	}

static void Glifo(const TGlifo& g, TInt x, TInt y, TUint16 c)
	{
	const TUint8* a = KAlfa + g.iDove;
	x += g.iX;
	y += g.iY;
	const TInt r = c >> 11, v = (c >> 5) & 63, b = c & 31;
	for (TInt j = 0; j < g.iAlto; j++, a += g.iLargo)
		{
		if (y + j < gSu || y + j >= gGiu)
			continue;
		TUint16* p = gPunti + (y + j) * gW + x;
		for (TInt i = 0; i < g.iLargo; i++)
			{
			const TInt k = a[i];
			if (!k || x + i < 0 || x + i >= gW)
				continue;
			const TInt q = p[i], n = 255 - k;
			const TInt rr = (r * k + (q >> 11) * n + 127) >> 8, vv = (v * k + ((q >> 5) & 63) * n + 127) >> 8,
				bb = (b * k + (q & 31) * n + 127) >> 8;
			p[i] = k == 255 ? c : TUint16(rr << 11 | vv << 5 | bb);
			}
		}
	}

static const TGlifo& Lettera(TInt aFont, TInt aCodice)
	{
	const TGlifo* f = aFont == 0 ? KFont0 : aFont == 1 ? KFont1 : KFont2;
	for (TInt i = 0; i < KCaratteri; i++)
		if (KCodici[i] == aCodice)
			return f[i];
	return f['?' - ' '];
	}

static TInt Larghezza(TInt aFont, const TDesC& aTesto)
	{
	TInt w = 0;
	const TUint16* p = aTesto.Ptr();
	for (TInt i = aTesto.Length() - 1; i >= 0; i--)
		w += Lettera(aFont, p[i]).iPasso;
	return w;
	}

// Scrive entro aLargo punti; se non basta finisce con i puntini.
static void Testo(TInt aFont, const TDesC& aTesto, TInt x, TInt y, TInt aLargo, TUint16 c)
	{
	const TBool intero = Larghezza(aFont, aTesto) <= aLargo;
	const TGlifo& punti = Lettera(aFont, 0x2026);
	const TInt fine = x + aLargo - (intero ? 0 : punti.iPasso);
	const TUint16* p = aTesto.Ptr();
	for (TInt i = 0; i < aTesto.Length(); i++)
		{
		const TGlifo& g = Lettera(aFont, p[i]);
		if (x + g.iPasso > fine)
			break;
		Glifo(g, x, y, c);
		x += g.iPasso;
		}
	if (!intero)
		Glifo(punti, x, y, c);
	}

// Divisione tra interi, che il compilatore chiama quando il divisore non e' costante.
extern "C" TUint32 __aeabi_uidiv(TUint32 n, TUint32 d)
	{
	TUint32 q = 0, b = 1;
	while (d < n && !(d >> 31))
		{
		d <<= 1;
		b <<= 1;
		}
	for (; b; b >>= 1, d >>= 1)
		if (n >= d)
			{
			n -= d;
			q |= b;
			}
	return q;
	}
extern "C" TInt32 __aeabi_idiv(TInt32 n, TInt32 d)
	{
	const TUint32 q = __aeabi_uidiv(n < 0 ? -n : n, d < 0 ? -d : d);
	return (n < 0) != (d < 0) ? -TInt32(q) : q;
	}
#endif
