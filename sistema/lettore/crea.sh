#!/bin/bash
# Crea build/lettore/Nightfalls-Lettore.sis. Servono clang, Rust e le stesse copie locali di nativo/satelliti/crea.sh.
# Uso: SYMBIAN=... SYMDEV=... CHIAVI=... crea.sh versione aaaa.m.g
set -euo pipefail
Q=$(cd "$(dirname "$0")" && pwd); G=$Q/../../nativo/satelliti; L=$Q/../../build/lettore; V=$1; DATA=$2
K=$SYMBIAN/oss.fcl.sf.os.kernelhwsrv; P=$SYMBIAN/oss.api_ref.public_api/epoc32/include
mkdir -p "$L"/{inc,lib,pacco,symdev,attrezzi/src}; L=$(cd "$L" && pwd)
nome() { sed "s/nightfallsgps/nightfallslettore/g;s/Nightfalls GPS/Nightfalls Lettore/g;s/0xE4F19A27/0xE4F19A28/;s/0xe4f1_9a27/0xe4f1_9a28/;s/&\[\"Location\".to_string()\]/\&[]/;s/NFGP/NFLE/" "$1"; }

# Le correzioni a symdev sono spiegate in nativo/satelliti/crea.sh.
cp -r "$SYMDEV"/{Cargo.toml,Cargo.lock,crates,symbian-rs} "$L/symdev/"
sed -i 's/0x1027_52ae/0x1028_315f/' "$L/symdev/crates/symdev-sis/src/package/spec.rs"
sed "s|@SYMDEV@|$L/symdev|" "$G/attrezzi/Cargo.toml.in" > "$L/attrezzi/Cargo.toml"
cp "$G/attrezzi/Cargo.lock" "$L/attrezzi/"; nome "$G/attrezzi/src/main.rs" > "$L/attrezzi/src/main.rs"
export CARGO_TARGET_DIR=$L/target
(cd "$L/attrezzi" && cargo build -q --release --ignore-rust-version)
(cd "$L/symdev" && cargo build -q --release --ignore-rust-version -p symdev-elf2e32 -p symdev-rcomp)
T=$L/target/release

for d in "$P" "$K/userlibandfileserver/fileserver/inc" "$K/halservices/hal/inc" "$K/kernel/eka/include"; do
  for f in "$d"/*.*; do n=$(basename "$f"); ln -sfn "$f" "$L/inc/${n,,}"; done
done
dso() { "$T/attrezzi" dso "$1" "$2{000a0000}[$3].dll" "$L/lib/$2{000a0000}.dso"; }
dso "$K/kernel/eka/eabi/euseru.def" euser 100039e5
dso "$K/userlibandfileserver/fileserver/eabi/efsrvu.def" efsrv 100039e4
dso "$K/halservices/hal/eabi/halu.def" hal 100039e8

M="--target=armv5te-none-eabi -mfloat-abi=soft -marm"
clang $M -c "$G/avvio.S" -o "$L/avvio.o"
clang++ $M -std=gnu++98 -Os -fdeclspec -fshort-wchar -fno-short-enums -fno-exceptions -fno-rtti \
  -fno-threadsafe-statics -ffreestanding -fno-unwind-tables -mno-unaligned-access -w \
  -D__SYMBIAN32__ -D__EPOC32__ -D__MARM__ -D__EABI__ -D__MARM_ARMV5__ -D__GCCE__ -D__EXE__ -D_UNICODE \
  -D__SUPPORT_CPP_EXCEPTIONS__ -I"$L/inc" -I"$K/kernel/eka/compsupp/symcpp" \
  -include "$K/kernel/eka/compsupp/gcce/gcce.h" -c "$Q/lettore.cpp" -o "$L/lettore.o"
LLD=$(ls "$(rustc --print sysroot)"/lib/rustlib/*/bin/rust-lld)
collega() { "$LLD" -flavor gnu -shared --no-undefined --entry _E32Startup -u _E32Startup -Ttext 0x8000 -Tdata 0x400000 \
  -z notext --target2=abs -Bsymbolic -T "$SYMDEV/symbian-rs/targets/symbian-lld.ld" --hash-style=sysv \
  -o "$1" "$L/avvio.o" "$L/lettore.o" "$L"/lib/*.dso "${@:2}"; }
collega "$L/primo.elf"
W=$("$T/attrezzi" rimandi "$L/primo.elf" "$L/rimandi.o" | sed 's/^/--wrap=/')
collega "$L/finale.elf" "$L/rimandi.o" $W
# Nessun permesso richiesto.
"$T/elf2e32" --uncompressed --uid1=0x1000007a --uid3=0xe4f19a28 --fpu=softvfp --targettype=EXE \
  --output="$L/pacco/nightfallslettore.exe" --elfinput="$L/finale.elf" \
  --linkas='nightfallslettore{000a0000}[e4f19a28].exe' --libpath="$L/lib"

for r in nightfallsgps nightfallsgps_reg; do
  n=${r/nightfallsgps/nightfallslettore}; nome "$G/$r.rss" > "$L/$n.rss"
  clang -E -P -undef -nostdinc -x c -I"$L" -I"$P" "$L/$n.rss" -o "$L/$n.pp"
  "$T/rcomp" -u -o"$L/pacco/$n.rsc" -h"$L/$n.rsg" -s"$L/$n.pp" -i"$L/$n.rss"
done
"$T/attrezzi" icona "$G/icona.svg" "$L/pacco/nightfallslettore_aif.mif"
"$T/attrezzi" sis "$L/pacco" "$V" "$DATA" "$CHIAVI/chiave.pem" "$CHIAVI/certificato.pem" "$L/Nightfalls-Lettore.sis"
ls -l "$L/pacco" "$L/Nightfalls-Lettore.sis"
