#!/bin/bash
# Copia i sorgenti condivisi da Nightfalls OS e dalle schermate su PC.
# Entrambi partono dalla radice del progetto e usano una cartella vuota.
set -euo pipefail
destinazione=$1
mkdir -p "$destinazione"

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
sed -i -E 's/(new \w+\(\)\.|\b\w+\.)?getClass\(\)\.getResourceAsStream\(/javax.microedition.sistema.Risorse.apri(/g' "$destinazione"/*.java
