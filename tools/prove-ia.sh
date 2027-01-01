#!/bin/sh
# Prove su PC dopo tools/build.sh. Lascia passare anche gli argomenti per le prove interattive.
set -eu
if [ "$#" -eq 0 ]; then
    echo "Uso: tools/prove-ia.sh manuali|emergenze-a|wiki|chiedi [cartella Nightfalls della microSD | -] [v]" >&2
    exit 2
fi
cd "$(dirname "$0")/.."
B=build/prove-ia
CP=build/nightfalls/classi:lib/cldc.jar:lib/midp.jar:lib/jsr75.jar
mkdir -p "$B"
find app/prove/ia -name '*.java' > "$B/sorgenti.txt"
javac -nowarn -encoding UTF-8 -cp "$B:$CP" -d "$B" "@$B/sorgenti.txt"

prova=$1
shift
sd=${1:--}
if [ "$#" -gt 0 ]; then shift; fi
if [ "$sd" != - ]; then sd=$(cd "$sd" && pwd); fi
exec java -Dstdout.encoding=UTF-8 -Dfile.encoding=UTF-8 \
    -cp "$B:$CP:build/nightfalls/fuse" ProvaIa train/ia/dati "$prova" "$sd" "$@"
