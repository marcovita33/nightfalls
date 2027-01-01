#!/bin/bash
# Crea dist/sperimentali/Nightfalls-GPS-riquadro.sis. Servono clang, Rust e copie locali di questi repository:
#   SYMBIAN  cartella con SymbianSource/{oss.FCL.sf.os.kernelhwsrv, oss.FCL.sf.os.lbs,
#            oss.FCL.sf.mw.appsupport, oss.FCL.sf.mw.mmmw, oss.FCL.sf.os.graphics, oss.API_REF.Public_API}, nomi in minuscolo
#   SYMDEV   github.com/4akloon/symdev
#   FONT     cartella con Barlow-SemiBold.ttf (google/fonts, SIL Open Font License)
#   CHIAVI   cartella con chiave.pem e certificato.pem, fuori da git: gli aggiornamenti
#            si installano sopra la versione precedente solo se la firma e' la stessa
# Uso: SYMBIAN=... SYMDEV=... FONT=... CHIAVI=... crea.sh versione aaaa.m.g
set -euo pipefail
Q=$(cd "$(dirname "$0")" && pwd); L=${LAVORO:-/tmp/satelliti}; V=$1; DATA=$2
K=$SYMBIAN/oss.fcl.sf.os.kernelhwsrv; B=$SYMBIAN/oss.fcl.sf.os.lbs/locationmgmt/locationcore/LbsClient/LbsApi
G=$SYMBIAN/oss.fcl.sf.os.graphics; R=$SYMBIAN/oss.fcl.sf.mw.mmmw/mmmw_plat
A=$SYMBIAN/oss.fcl.sf.mw.appsupport/appfw/apparchitecture; P=$SYMBIAN/oss.api_ref.public_api/epoc32/include
. "$Q/strumenti.sh"

ln -sfn . "$L/inc/lbs"
finestre
includi "$B/../../inc" "$B/inc" "$A/inc" "$K/userlibandfileserver/fileserver/inc" "$K/kernel/eka/include" \
    "$R/radio_utilities_api/inc"

for f in "$R"/radio_utilities_api/inc/*.h; do ln -sfn "$f" "$L/inc/"; done
# Questo include non e' tra quelli pubblicati. La sua classe serve solo per dichiarare il lettore, che qui si usa per indirizzo.
rm -f "$L/inc/MCustomInterface.h"
echo 'class MCustomInterface { public: virtual TAny* CustomInterface(TUid aInterfaceId) = 0; };' > "$L/inc/MCustomInterface.h"

dso "$K/kernel/eka/eabi/euseru.def" euser 100039e5
dso "$K/userlibandfileserver/fileserver/eabi/efsrvu.def" efsrv 100039e4
dso "$B/EABI/LbsU.DEF" lbs 101f97b1
dso "$A/eabi/APPARCU.DEF" apparc 10003a3d
dso "$A/eabi/apgrfxu.def" apgrfx 10003a3c

python3 "$Q/../menu/disegni.py" "$FONT" "$L/inc/disegni.h" riquadro
compila "$Q/satelliti.cpp" "$Q/radio.cpp" "$Q/riquadro.cpp"
programma nightfallsgps e4f19a27 --capability=Location

for r in nightfallsgps nightfallsgps_reg; do
  risorsa "$Q/$r.rss"
done
"$T/attrezzi" icona "$Q/icona.svg" "$L/pacco/nightfallsgps_aif.mif"
[ -f "$CHIAVI/chiave.pem" ] || { echo "manca $CHIAVI/chiave.pem: creala con $T/attrezzi chiavi chiave certificato"; exit 1; }
[ -n "${SOLO_PROVA:-}" ] && exit
USCITA="$Q/../../dist/sperimentali/Nightfalls-GPS-riquadro.sis"
mkdir -p "$(dirname "$USCITA")"
"$T/attrezzi" sis "$L/pacco" "$V" "$DATA" "$CHIAVI/chiave.pem" "$CHIAVI/certificato.pem" "$USCITA"
ls -l "$L/pacco" "$USCITA"
