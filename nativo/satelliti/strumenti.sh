# Prepara gli strumenti di symdev in $L e mette in $T dove stanno. Lo usano crea.sh, ../tema e ../menu.
# Servono SYMDEV e, se si vuole, LAVORO.
ST=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd); L=${LAVORO:-/tmp/satelliti}
mkdir -p "$L"/{inc,lib,pacco,symdev,attrezzi/src}

# symdev scrive nel pacchetto l'identificatore di S60 3rd FP2; il 5230 e' S60 5th Edition.
rm -rf "$L/symdev"; mkdir -p "$L/symdev"
cp -r "$SYMDEV"/{Cargo.toml,Cargo.lock,crates,symbian-rs} "$L/symdev/"
sed -i 's/0x1027_52ae/0x1028_315f/' "$L/symdev/crates/symdev-sis/src/package/spec.rs"
# Certificato valido dal 2009 al 2048: vale anche se l'orologio del telefono e' rimasto indietro.
sed -i -E 's/(const EXPDAYS: u64 = )[0-9_]+/\114600/' "$L/symdev/crates/symdev-makekeys/src/"*.rs
# Senza programma (il tema) il pacchetto contiene solo gli altri file.
python3 - "$L/symdev/crates/symdev-sis/src/package/spec.rs" <<'PY'
import sys
f = sys.argv[1]; s = open(f).read()
a = "        let mut files = vec![exe_file];\n        let mut blobs = vec![exe_blob];\n"
assert a in s and s.count("idx as u32 + 1") == 1
s = s.replace(a, "        let primo = u32::from(!self.exe.is_empty());\n        let (mut files, mut blobs) = if primo == 1 { (vec![exe_file], vec![exe_blob]) } else { (vec![], vec![]) };\n")
open(f, "w").write(s.replace("idx as u32 + 1", "idx as u32 + primo"))
PY
sed "s|@SYMDEV@|$L/symdev|" "$ST/attrezzi/Cargo.toml.in" > "$L/attrezzi/Cargo.toml"
cp "$ST/attrezzi/Cargo.lock" "$L/attrezzi/" 2>/dev/null || true
cp "$ST/attrezzi/src/main.rs" "$L/attrezzi/src/"
export CARGO_TARGET_DIR=$L/target
(cd "$L/attrezzi" && cargo build -q --release --ignore-rust-version)
(cd "$L/symdev" && cargo build -q --release --ignore-rust-version -p symdev-elf2e32 -p symdev-rcomp)
T=$L/target/release


# ---- Compilare un programma nativo. Servono K (kernelhwsrv) e P (epoc32/include).
# Gli include di Symbian mescolano maiuscole e minuscole: qui tutti in minuscolo.
includi() { local d f n; for d in "$@"; do for f in "$d"/*.*; do n=$(basename "$f"); ln -sfn "$f" "$L/inc/${n,,}"; done; done; }
dso() { "$T/attrezzi" dso "$1" "$2{000a0000}[$3].dll" "$L/lib/$2{000a0000}.dso"; }
risorsa() {
  local r; r=$(basename "$1" .rss)
  clang -E -P -undef -nostdinc -x c -I"$L" -I"$P" "$1" -o "$L/$r.pp"
  "$T/rcomp" -u -o"$L/pacco/$r.rsc" -h"$L/$r.rsg" -s"$L/$r.pp" -i"$1"
}
compila() {
  local M="--target=armv5te-none-eabi -mfloat-abi=soft -marm" f o
  clang $M -c "$ST/avvio.S" -o "$L/avvio.o"; OGGETTI=("$L/avvio.o")
  for f in "$@"; do
    o=$L/$(basename "$f" .cpp).o; OGGETTI+=("$o")
    clang++ $M -std=gnu++98 -Os -fdeclspec -fshort-wchar -fno-short-enums -fno-exceptions -fno-rtti \
      -fno-threadsafe-statics -ffreestanding -fno-unwind-tables -mno-unaligned-access -w \
      -D__SYMBIAN32__ -D__EPOC32__ -D__MARM__ -D__EABI__ -D__MARM_ARMV5__ -D__GCCE__ -D__EXE__ -D_UNICODE \
      -D__SUPPORT_CPP_EXCEPTIONS__ -I"$L/inc" -I"$K/kernel/eka/compsupp/symcpp" \
      -include "$K/kernel/eka/compsupp/gcce/gcce.h" -c "$f" -o "$o"
  done
}
# symdev riconosce solo la versione di lld che arriva con Rust.
collega() { "$(ls "$(rustc --print sysroot)"/lib/rustlib/*/bin/rust-lld)" -flavor gnu -shared --no-undefined --entry _E32Startup \
  -u _E32Startup -Ttext 0x8000 -Tdata 0x400000 -z notext --target2=abs -Bsymbolic -T "$SYMDEV/symbian-rs/targets/symbian-lld.ld" \
  --hash-style=sysv -o "$1" "${OGGETTI[@]}" "$L"/lib/*.dso "${@:2}"; }
# programma NOME UID3 [altro per elf2e32]. Due passaggi: il primo dice quali funzioni importate servono,
# il secondo le collega con i loro rimandi.
programma() {
  local W
  collega "$L/primo.elf"
  W=$("$T/attrezzi" rimandi "$L/primo.elf" "$L/rimandi.o" | sed 's/^/--wrap=/')
  collega "$L/finale.elf" "$L/rimandi.o" $W
  "$T/elf2e32" --uncompressed --uid1=0x1000007a --uid3="0x$2" "${@:3}" --fpu=softvfp --targettype=EXE \
    --output="$L/pacco/$1.exe" --elfinput="$L/finale.elf" --linkas="$1{000a0000}[$2].exe" --libpath="$L/lib"
}
# Quello che serve a chi disegna in una finestra. Serve G (oss.fcl.sf.os.graphics).
finestre() {
  includi "$G/graphicsdeviceinterface/gdi/inc" "$G/fbs/fontandbitmapserver/inc" "$G/windowing/windowserver/inc" \
    "$G/windowing/windowserver/inc/Graphics" "$P"
  local d; for d in graphics gdi fbs; do ln -sfn . "$L/inc/$d"; done
  # I caratteri del telefono qui non si usano e parte dei loro include non e' pubblicata: bastano i nomi.
  rm -f "$L"/inc/{openfont,fntstore,bitstd}.h; : > "$L/inc/openfont.h"
  printf '%s\n' '#pragma once' 'class CFbsBitGcBitmap; class CFbsBitGc { public: enum TGraphicsOrientation { EGraphicsOrientationNormal,' \
    'EGraphicsOrientationRotated90, EGraphicsOrientationRotated180, EGraphicsOrientationRotated270 }; };' > "$L/inc/bitstd.h"
  printf 'class %s;\n' TOpenFontMetrics TOpenFontCharMetrics TOpenFontFaceAttrib TOpenFontGlyphData CFontStore CBitmapFont COpenFont \
    TCharacterMetrics TFontShapeFunctionParameters TFontShapeDeleteFunctionParameters TAlgStyle CLinkedTypefaceSpecification > "$L/inc/fntstore.h"
  dso "$G/windowing/windowserver/eabi/WS322U.DEF" ws32 10003b21
  dso "$G/fbs/fontandbitmapserver/eabi/FBSCLI2U.DEF" fbscli 10003a15
}
