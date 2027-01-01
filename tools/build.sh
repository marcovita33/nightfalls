#!/bin/sh
# Senza nome di uscita compila solo in build/. Con un nome copia anche in dist/.
# Uso: tools/build.sh [nightfalls|prova [NOME]]
set -eu
cd "$(dirname "$0")/.."

uso() {
    echo "Uso: tools/build.sh [nightfalls|prova [NOME]]" >&2
    exit 2
}

[ "$#" -le 2 ] || uso
case ${1:-nightfalls} in
    nightfalls) V=app; B=build/nightfalls; NOME=Nightfalls ;;
    prova) V=storia/prova; B=build/prova; NOME=Nightfalls-Prova ;;
    *) uso ;;
esac
if [ "$#" -eq 2 ]; then
    case $2 in ''|*/*) uso ;; esac
fi

rm -rf "$B"
mkdir -p lib "$B/stub" "$B/classi" "$B/fuse"

# Le dipendenze del telefono restano in lib/ fra una compilazione e l'altra.
prendi() {
    if [ ! -s "lib/$2" ]; then
        curl -fsSL -o "lib/$2.tmp" "https://repo1.maven.org/maven2/$1"
        mv "lib/$2.tmp" "lib/$2"
    fi
}
prendi org/microemu/cldcapi11/2.0.4/cldcapi11-2.0.4.jar cldc.jar
prendi org/microemu/midpapi20/2.0.4/midpapi20-2.0.4.jar midp.jar
prendi org/microemu/microemu-jsr-75/2.0.4/microemu-jsr-75-2.0.4.jar jsr75.jar
prendi net/sf/proguard/proguard-base/6.2.2/proguard-base-6.2.2.jar proguard.jar

# Compilare contro le sole API del telefono rende visibile ogni uso di API mancanti.
API=lib/cldc.jar:lib/midp.jar:lib/jsr75.jar
compila() {
    javac -nowarn -encoding UTF-8 -source 8 -target 8 -XDstringConcat=inline \
        -bootclasspath "$API" "$@"
}
preverifica() {
    java -cp lib/proguard.jar proguard.ProGuard \
        -libraryjars lib/cldc.jar -libraryjars lib/midp.jar -libraryjars lib/jsr75.jar \
        -libraryjars "$B/stub" -microedition -target 1.1 -dontoptimize -dontobfuscate -dontnote "$@"
}

find tools/jar/stub -name '*.java' > "$B/stub.txt"
compila -d "$B/stub" "@$B/stub.txt"
API=$API:$B/stub
find "$V/src" -name '*.java' > "$B/sorgenti.txt"
if [ -d "$V/ia/src" ]; then
    find "$V/ia/src" -name '*.java' >> "$B/sorgenti.txt"
elif [ -d "$V/ia-minima" ]; then
    find "$V/ia-minima" -name '*.java' >> "$B/sorgenti.txt"
fi
compila -d "$B/classi" "@$B/sorgenti.txt"
preverifica -injars "$B/classi" -outjars "$B/fuse" -dontshrink

if [ "$V" = app ]; then
    # Le cartelle raggruppano le risorse solo nel repository. Il telefono
    # cerca i file alla radice del JAR, tranne le illustrazioni in fig/.
    for dir in app/res/grafica app/res/mappe app/res/indice; do
        cp -R "$dir/." "$B/fuse/"
    done
    if [ -d app/ia/res ]; then
        cp -R app/ia/res/rete/. app/ia/res/wikipedia/. "$B/fuse/"
    fi

    python3 tools/jar/guide.py app/contenuti/guide.json "$B/fuse" "$B/fuse/guide.dat"
    python3 tools/jar/manuali.py app/contenuti/manuali "$B/fuse/manuali.dat"
    python3 tools/jar/crea.py app/contenuti/crea "$B/fuse"

    # Le app esportate sul telefono riusano solo una parte di Nightfalls.
    mkdir -p "$B/mini"
    compila -d "$B/mini" @app/miniapp/sorgenti.txt
    preverifica -injars "$B/mini" -outjars "$B/minifuse" \
        -keep 'public class MiaApp{public *;protected *;}' -keep 'class LuciNokia{*;}'
    python3 tools/jar/mini.py "$B/minifuse" "$B/fuse" "$B/fuse/mini.dat"
else
    cp -R "$V/res/." "$B/fuse/"
fi

jar cfm "$B/$NOME.jar" "$V/MANIFEST.MF" -C "$B/fuse" .
echo "Creato $B/$NOME.jar"
if [ "$#" -eq 2 ]; then
    mkdir -p dist
    cp "$B/$NOME.jar" "dist/$2.jar"
    echo "Copiato in dist/$2.jar"
fi
