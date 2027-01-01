#!/bin/bash
# Prepara sorgenti e risorse sia per Nightfalls OS sia per le schermate su PC.
# Dalla radice del progetto usare due cartelle vuote, una per tipo.
set -euo pipefail
destinazione=$1
dati=$2
mkdir -p "$destinazione" "$dati"

# Le classi Java ME sono tutte nel package predefinito. Il simulatore
# rileva l'assenza dei driver Symbian come farebbe un telefono senza quelle API.
find app/src app/ia/src -name '*.java' ! -path 'app/src/symbian/*' -print |
while IFS= read -r file; do
    nome=${file##*/}
    if [[ -e "$destinazione/$nome" ]]; then
        echo "Sorgente duplicato nel simulatore: $nome" >&2
        exit 1
    fi
    cp "$file" "$destinazione/"
done

# Nel simulatore le risorse sono file sul disco.
jar=build/nightfalls/Nightfalls.jar
if [[ ! -f "$jar" ]]; then jar=dist/Nightfalls.jar; fi
unzip -qo "$jar" -d "$dati" -x '*.class' 'META-INF/*'
sed -i -E 's/(new \w+\(\)\.|\b\w+\.)?getClass\(\)\.getResourceAsStream\(/javax.microedition.sistema.Risorse.apri(/g' "$destinazione"/*.java
