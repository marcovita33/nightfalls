#!/bin/sh
# Crea un JAR per il Nokia. Uso: tools/build.sh prova Nightfalls-Prova
# Serve un JDK da 8 a 21. Le librerie si scaricano da Maven Central in lib/, che resta fuori da git.
set -e
cd "$(dirname "$0")/.."
case $1 in nightfalls) V=app;; prova) V=storia/prova;; *) echo "Uso: tools/build.sh nightfalls|prova NOME"; exit 1;; esac; NOME=$2; L=lib; B=build/$1; M=https://repo1.maven.org/maven2
mkdir -p $L dist; rm -rf "$B"; mkdir -p "$B/stub" "$B/classi" "$B/fuse"
prendi(){ [ -s "$L/$2" ] || { curl -fsSL -o "$L/$2.tmp" "$M/$1" && mv "$L/$2.tmp" "$L/$2"; }; }
prendi org/microemu/cldcapi11/2.0.4/cldcapi11-2.0.4.jar cldc.jar
prendi org/microemu/midpapi20/2.0.4/midpapi20-2.0.4.jar midp.jar
prendi org/microemu/microemu-jsr-75/2.0.4/microemu-jsr-75-2.0.4.jar jsr75.jar
prendi net/sf/proguard/proguard-base/6.2.2/proguard-base-6.2.2.jar proguard.jar
API=$L/cldc.jar:$L/midp.jar:$L/jsr75.jar
J="-nowarn -encoding UTF-8 -source 8 -target 8 -XDstringConcat=inline"
javac $J -bootclasspath $API -d "$B/stub" $(find tools/stub -name '*.java')
# Compilando contro le sole API del telefono, ciò che il Nokia non ha diventa un errore.
IA=""; if [ -d $V/ia/src ]; then IA=$V/ia/src/*.java; elif [ -d $V/ia-minima ]; then IA=$V/ia-minima/*.java; fi
javac $J -bootclasspath "$API:$B/stub" -d "$B/classi" $V/src/*.java $IA
java -cp $L/proguard.jar proguard.ProGuard -injars "$B/classi" -outjars "$B/fuse" \
  -libraryjars $L/cldc.jar -libraryjars $L/midp.jar -libraryjars $L/jsr75.jar -libraryjars "$B/stub" \
  -microedition -target 1.1 -dontshrink -dontoptimize -dontobfuscate -dontnote
cp -r $V/res/. "$B/fuse/"
[ ! -d $V/ia/res ] || cp -r $V/ia/res/. "$B/fuse/"
[ ! -f $V/guide.json ] || python3 tools/guide.py $V/guide.json $V/res "$B/fuse/guide.dat"
[ ! -d $V/manuali ] || python3 tools/manuali.py $V/manuali "$B/fuse/manuali.dat"
if [ -d $V/crea ]; then
  python3 tools/crea.py $V/crea "$B/fuse"
  # Programma comune delle app create sul telefono: stessi sorgenti, con uno schermo ridotto.
  mkdir -p "$B/mini"; S=$V/src
  javac $J -bootclasspath "$API:$B/stub" -d "$B/mini" app/miniapp/src/*.java $S/Telaio.java $S/T.java $S/Liste.java $S/Tastiera.java $S/Numero.java $S/Disco.java $S/Memoria.java \
    $S/Scorta.java $S/Calc.java $S/Mate.java $S/App.java $S/Raccolta.java $S/Registro.java $S/Figure.java $S/Gioco.java $S/Mondo.java $S/Partita.java $S/LuciNokia.java
  java -cp $L/proguard.jar proguard.ProGuard -injars "$B/mini" -outjars "$B/minifuse" \
    -libraryjars $L/cldc.jar -libraryjars $L/midp.jar -libraryjars $L/jsr75.jar -libraryjars "$B/stub" \
    -microedition -target 1.1 -dontoptimize -dontobfuscate -dontnote -keep 'public class MiaApp{public *;protected *;}' -keep 'class LuciNokia{*;}'
  python3 tools/mini.py "$B/minifuse" $V/res "$B/fuse/mini.dat"
fi
jar cfm "dist/$NOME.jar" $V/MANIFEST.MF -C "$B/fuse" .
echo "Creato dist/$NOME.jar"
