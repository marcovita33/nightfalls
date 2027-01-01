#!/bin/bash
# Crea dist/sperimentali/Menu-Nightfalls.sis. Servono clang, Rust, Python (pillow, svgelements) e copie locali di questi repository:
#   SYMBIAN  cartella con SymbianSource/{oss.FCL.sf.os.kernelhwsrv, oss.FCL.sf.os.graphics,
#            oss.FCL.sf.mw.appsupport, oss.API_REF.Public_API}, nomi in minuscolo
#   SYMDEV   github.com/4akloon/symdev
#   FONT     cartella con Barlow-SemiBold.ttf (google/fonts, SIL Open Font License)
#   CHIAVI   cartella con chiave.pem e certificato.pem, le stesse di ../satelliti, fuori da git
# Uso: SYMBIAN=... SYMDEV=... FONT=... CHIAVI=... crea.sh versione aaaa.m.g
set -euo pipefail
Q=$(cd "$(dirname "$0")" && pwd); LAVORO=${LAVORO:-/tmp/menu}
K=$SYMBIAN/oss.fcl.sf.os.kernelhwsrv; G=$SYMBIAN/oss.fcl.sf.os.graphics; P=$SYMBIAN/oss.api_ref.public_api/epoc32/include
A=$SYMBIAN/oss.fcl.sf.mw.appsupport/appfw/apparchitecture; W=$SYMBIAN/oss.fcl.sf.mw.appsupport/appfw/viewserver
. "$Q/../satelliti/strumenti.sh"

finestre
includi "$A/inc" "$W/inc" "$K/userlibandfileserver/fileserver/inc" "$K/kernel/eka/include"
dso "$K/kernel/eka/eabi/euseru.def" euser 100039e5
dso "$A/eabi/APPARCU.DEF" apparc 10003a3d
dso "$A/eabi/apgrfxu.def" apgrfx 10003a3c
dso "$W/eabi/VIEWCLIU.DEF" viewcli 10003f33
python3 "$Q/disegni.py" "$FONT" "$L/inc/disegni.h"
compila "$Q/menu.cpp"
programma menunightfalls e4f19a29
for r in menunightfalls menunightfalls_reg; do risorsa "$Q/$r.rss"; done
"$T/attrezzi" icona "$Q/icona.svg" "$L/pacco/menunightfalls_aif.mif"
[ -n "${SOLO_PROVA:-}" ] && exit
D='!:\resource\apps'
"$T/attrezzi" pacco "Menu Nightfalls" e4f19a29 "$1" "$2" "$CHIAVI/chiave.pem" "$CHIAVI/certificato.pem" "$Q/../../dist/sperimentali/Menu-Nightfalls.sis" \
  "$L/pacco/menunightfalls.exe=!:\\sys\\bin\\menunightfalls.exe" "$L/pacco/menunightfalls.rsc=$D\\menunightfalls.rsc" \
  "$L/pacco/menunightfalls_aif.mif=$D\\menunightfalls_aif.mif" \
  "$L/pacco/menunightfalls_reg.rsc=!:\\private\\10003a3f\\import\\apps\\menunightfalls_reg.rsc"
ls -l "$L/pacco" "$Q/../../dist/sperimentali/Menu-Nightfalls.sis"
