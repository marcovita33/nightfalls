#!/bin/bash
# Rifa' le schermate di docs/schermate eseguendo Nightfalls su un PC, con un GPS finto al Colosseo.
# Prima serve tools/build.sh nightfalls Nightfalls. Uso: tools/schermate/fai.sh CARTELLA_MICROSD [uscita]
# CARTELLA_MICROSD contiene Nightfalls/mappe e Nightfalls/ia.
set -euo pipefail
SD=$(realpath "$1"); cd "$(dirname "$0")/../.."; B=build/schermate; U=${2:-docs/schermate}
rm -rf $B; mkdir -p $B/{sorgenti,classi,telefono/{dati,sd/Nightfalls,memoria}}
sistema/prepara-java.sh "$B/sorgenti"
cp -r sistema/api $B/sorgenti/; rm $B/sorgenti/api/javax/microedition/sistema/Nativo.java
cp -r tools/schermate/finto tools/schermate/Schermate.java $B/sorgenti/
javac -nowarn -encoding UTF-8 --release 11 -d $B/classi $(find $B/sorgenti -name '*.java')
unzip -qo dist/Nightfalls.jar -d $B/telefono/dati -x '*.class' 'META-INF/*'
ln -s "$SD"/Nightfalls/* $B/telefono/sd/Nightfalls/
python3 -c "
import sys;sys.path.insert(0,'sistema');import gps
gps.SATELLITI+=[(1,55,330,39),(32,9,20,14)]
sys.stdout.buffer.write(gps.frasi(41.8902,12.4922,quota=52,quando=0).encode())" > $B/nmea.txt
TZ=Europe/Rome java -Djava.awt.headless=true -Dfile.encoding=UTF-8 -cp $B/classi Schermate $B/telefono "$U" $B/nmea.txt laterale
