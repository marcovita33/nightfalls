#!/bin/sh
# Rifa' l'elenco alfabetico dell'enciclopedia dopo ogni cambio dei pacchi. Prima serve tools/build.sh. Uso: tools/titoli/fai.sh CARTELLA_NIGHTFALLS
set -e
cd "$(dirname "$0")/../.."
B=build/nightfalls;I=build/prove-ia;T=build/titoli;P=app/prove/ia
CP=$I:$B/classi:lib/cldc.jar:lib/midp.jar:lib/jsr75.jar:$B/fuse:$B/stub
mkdir -p $T $I;javac -nowarn -encoding UTF-8 -cp $CP -d $I $(find $P -name "*.java") 2>/dev/null
javac -nowarn -encoding UTF-8 -cp $CP -d $T tools/titoli/FaiTitoli.java
java -cp $T:$CP FaiTitoli "$1" app/res tools/titoli/argomenti.txt
