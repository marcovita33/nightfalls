#!/bin/bash
# Crea dist/sperimentali/Tema-Nightfalls.sis. Servono g++, clang, Rust, Python (svgelements) e copie locali di:
#   UIRES   SymbianSource/oss.FCL.sf.mw.uiresources (Eclipse Public License 1.0): il compilatore dei temi e il tema Haze
#   SYMDEV  github.com/4akloon/symdev
#   CHIAVI  cartella con chiave.pem e certificato.pem, le stesse di ../satelliti, fuori da git
# Uso: UIRES=... SYMDEV=... CHIAVI=... crea.sh versione aaaa.m.g
set -euo pipefail
Q=$(cd "$(dirname "$0")" && pwd); LAVORO=${LAVORO:-/tmp/tema-lavoro}
. "$Q/../satelliti/strumenti.sh"
F=$L/tema; SK=$UIRES/skins/AknSkins
rm -rf "$F" "$L/haze"; mkdir -p "$F" "$L/haze" "$L/sdc"
python3 -m zipfile -e "$UIRES/skins/AknSkinContent/srcdata/haze/haze.zip" "$L/haze"

if [ ! -x "$L/sdc/sdc" ]; then
  # Il compilatore dei temi di Nokia, senza modifiche ma per Linux.
  ln -sfn "$UIRES/uiresources_pub/skins_api/inc/AknsConstants.hrh" "$L/sdc/aknsconstants.hrh"
  for f in "$SK"/sdcsrc/SDC*.cpp; do
    g++ -w -std=gnu++98 -fpermissive -include cstring -include ctime -include cstdlib -include cstdio -include cwchar \
      -D__SERIES60_50__ -DRD_ENHANCED_SKINNING -DRD_SCALABLE_UI -I"$L/sdc" -I"$SK/sdcinc" -I"$SK/sdcsrc" -I"$SK/inc" \
      -c "$f" -o "$L/sdc/$(basename "$f" .cpp).o" &
  done
  wait
  g++ "$L"/sdc/*.o -o "$L/sdc/sdc"
fi

# Il tema di fabbrica pubblicato: serve solo a sapere quali voci il telefono ha gia'.
mkdir -p "$L/nokia"
python3 - "$UIRES/skins/AknSkinContent/srcdata/scalableseries60skin/scalableseries60skin.txt" "$L/nokia/nokia.txt" <<'PY'
import sys
b = open(sys.argv[1], 'rb').read(); t = b.decode('utf-16' if b[:2] in (b'\xff\xfe', b'\xfe\xff') else 'latin1')
open(sys.argv[2], 'w', encoding='ascii', errors='replace').write(t.lstrip('\ufeff').replace('\r', ''))
PY
(cd "$L/nokia" && "$L/sdc/sdc" -m. -t. nokia.txt nokia > "$L/nokia.log") && grep -q "Completed successfully" "$L/nokia.log"
python3 "$Q/crea.py" "$L/haze" "$F" "$L/nokia/nokia.skn" "$UIRES/uiresources_pub/skins_api/inc/AknsConstants.hrh"
(cd "$F" && "$L/sdc/sdc" -m. -t. nightfalls.txt nightfalls > "$L/sdc.log") && grep -q "Completed successfully" "$L/sdc.log"
(cd "$F" && "$T/attrezzi" mif nightfalls_MIFList.txt nightfalls.mif)
"$T/attrezzi" mbm "$F/nightfalls.mbm"
python3 "$Q/prova.py" "$F" "$L/haze/haze.skn" "$L/nokia/nokia.skn"
[ -n "${SOLO_PROVA:-}" ] && exit
"$T/attrezzi" pacco "Tema Nightfalls" e4f19a28 "$1" "$2" "$CHIAVI/chiave.pem" "$CHIAVI/certificato.pem" "$Q/../../dist/sperimentali/Tema-Nightfalls.sis" \
  "$F/nightfalls.mbm=!:\\resource\\skins\\e4f19a28\\nightfalls.mbm" "$F/nightfalls.mif=!:\\resource\\skins\\e4f19a28\\nightfalls.mif" \
  "$Q/LICENZA-HAZE.txt=!:\\resource\\skins\\e4f19a28\\licenza.txt" "$F/nightfalls.skn=!:\\private\\10207114\\import\\e4f19a28\\nightfalls.skn"
ls -l "$Q/../../dist/sperimentali/Tema-Nightfalls.sis"
