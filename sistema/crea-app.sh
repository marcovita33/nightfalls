#!/bin/bash
# Traduce Nightfalls (gli stessi sorgenti del JAR) in C, per poi farne un programma ARM. Uso: sistema/crea-app.sh
# Servono: JDK 17 o successivo, Maven, dist/Nightfalls.jar gia' creato.
set -euo pipefail
cd "$(dirname "$0")/.."; S=sistema; B=build/sistema; V=app; TV=0.12.3
rm -rf build/sistema/sorgenti build/sistema/classi build/sistema/c build/sistema/disco
mkdir -p $B/{teavm,sorgenti,classi,c,disco/dati} lib/teavm
[ -f lib/teavm/teavm-cli-$TV.jar ] || {
  echo "<project xmlns='http://maven.apache.org/POM/4.0.0'><modelVersion>4.0.0</modelVersion><groupId>x</groupId><artifactId>x</artifactId><version>1</version><dependencies><dependency><groupId>org.teavm</groupId><artifactId>teavm-cli</artifactId><version>$TV</version></dependency><dependency><groupId>org.teavm</groupId><artifactId>teavm-classlib</artifactId><version>$TV</version></dependency></dependencies></project>" > $B/pom.xml
  mvn -q -B -f $B/pom.xml dependency:copy-dependencies -DoutputDirectory="$PWD/lib/teavm"; }
cp $V/src/*.java $V/ia/src/*.java $B/sorgenti/
# Restano fuori le parti che parlano con fotocamera, Bluetooth, SMS e radio di Symbian: l'app se ne accorge e lo dice.
(cd $B/sorgenti; rm -f Fotocamera.java Dente.java Sms.java RadioFm.java LuciNokia.java)
sed -i -E 's/(new \w+\(\)\.|\b\w+\.)?getClass\(\)\.getResourceAsStream\(/javax.microedition.sistema.Risorse.apri(/g' $B/sorgenti/*.java
# In C non si possono cercare le classi per nome.
sed -i -E 's/Class\.forName\(([^)]*)\)\.newInstance\(\)/Moduli.nuovo(\1)/g;s/Class\.forName\(/Moduli.cerca(/g' $B/sorgenti/*.java
# La tastiera di Symbian non c'e': il tasto «Nokia» sparisce e lascia posto allo spazio.
sed -i 's/{0,52,118,190,222,290,W}:new int\[\]{0,60,128,230,270,270,W}/{0,60,60,170,215,290,W}:new int[]{0,70,70,220,270,270,W}/' $B/sorgenti/Tastiera.java
grep -q '{0,60,60,170' $B/sorgenti/Tastiera.java
# Frasi vere su Symbian e false qui: i satelliti arrivano subito e non c'e' una radio del Nokia a cui passare.
sed -i 's/"Il Nokia passa i satelliti alle app solo dopo la prima posizione\. Intanto cerco: puoi usare il resto, ti avviso io\."/"Aspetto il ricevitore GPS. Puoi usare il resto, ti avviso io."/;s/g\.conAiuto?"Per le coordinate/true?"Per le coordinate/' $B/sorgenti/Posizione.java
sed -i 's/"Usa la radio del Nokia","Cerca da sola tutte le stazioni: leggi come"/"Radio non ancora disponibile","Manca il comando: intanto segna le stazioni"/' $B/sorgenti/Radio.java
grep -q 'Aspetto il ricevitore' $B/sorgenti/Posizione.java; grep -q 'true?"Per le' $B/sorgenti/Posizione.java; grep -q 'non ancora disponibile' $B/sorgenti/Radio.java
# Prima che il GPS parta il conto dei secondi comincerebbe dal 1970.
sed -i 's/int secondi(){return (int)/int secondi(){return inizio==0?0:(int)/' $B/sorgenti/Gps.java; grep -q 'inizio==0' $B/sorgenti/Gps.java
cp -r $S/api $S/src $B/sorgenti/; python3 $S/blocchi.py $(find $B/sorgenti -name '*.java')
javac -nowarn -encoding UTF-8 --release 11 -cp "lib/teavm/*" -d $B/classi $(find $B/sorgenti -name '*.java')
javac -nowarn -cp "lib/teavm/*" -d $B/teavm $(find $S/teavm -name '*.java')
java -cp "$B/teavm:lib/teavm/*" org.teavm.cli.TeaVMRunner -t c -O 3 --min-heap 8 --max-heap 56 -d $B/c -p $B/classi -p $B/teavm -p lib/teavm/teavm-classlib-$TV.jar -p lib/teavm/teavm-core-$TV.jar -p lib/teavm/teavm-interop-$TV.jar -p lib/teavm/teavm-platform-$TV.jar -- Avvio
unzip -qo dist/Nightfalls.jar -d $B/disco/dati -x '*.class' 'META-INF/*'
sed -n 's/^MIDlet-Version: *//p' $V/MANIFEST.MF | tr -d '\r' > $B/disco/dati/versione.txt; cp $S/versione.txt $B/disco/dati/sistema.txt
sistema/compila.sh
