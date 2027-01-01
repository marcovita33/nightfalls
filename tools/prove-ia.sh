#!/bin/sh
# Prove dell'AI su PC. Prima serve tools/build.sh nightfalls Nightfalls. Uso: tools/prove-ia.sh manuali|emergenze-a|wiki|chiedi [cartella Nightfalls della microSD | -] [v]
set -e
cd "$(dirname "$0")/.."
B=build/prove-ia; P=app/prove/ia; CP=build/nightfalls/classi:lib/cldc.jar:lib/midp.jar:lib/jsr75.jar
mkdir -p $B; javac -nowarn -encoding UTF-8 -cp "$B:$CP" -d $B $(find $P -name '*.java') 2>/dev/null
D=${2:--}; [ "$D" = - ] || D=$(cd "$D" && pwd)
java -Dstdout.encoding=UTF-8 -Dfile.encoding=UTF-8 -cp "$B:$CP:build/nightfalls/fuse" ProvaIa train/ia "$1" "$D" $3 $4 2>&1 | grep -v "^Picked up"
