#!/bin/bash
# Ricompone le anteprime per GitHub dai PNG 360x640. Richiede ImageMagick 7.
set -euo pipefail
cd "$(dirname "$0")/../.."
src=docs/schermate
out=docs/immagini
modelli=tools/schermate/modelli
nokia=$modelli/nokia-5230.png

tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
mkdir -p "$out"

# Nella cornice da 484x1028 il primo pixel del display è (62, 180).
# Mantieni i pixel originali in tutte le coppie della galleria.
telefono() {
    local file="$src/$1.png"
    if [[ $(magick identify -format '%wx%h' "$file") != 360x640 ]]; then
        echo "Schermata non valida per il Nokia 5230 ($file)" >&2
        exit 1
    fi
    magick "$nokia" "$file" -geometry +62+180 -composite "$tmp/$1.miff"
}

coppia() {
    telefono "$2"
    telefono "$3"
    magick -size 1100x1100 xc:none \
        "$tmp/$2.miff" -geometry +36+36 -composite \
        "$tmp/$3.miff" -geometry +580+36 -composite \
        -strip -depth 8 -define png:compression-level=9 -define png:compression-filter=0 "$tmp/$1.png"
}

coppia orientarsi-1 mappa gps
coppia orientarsi-2 posti cammino
coppia emergenze-1 sos guidami
coppia emergenze-2 guida scheda
coppia sapere-1 chiedi chiedi-wiki
coppia sapere-2 wikipedia manuali
coppia creare-1 crea livello
coppia creare-2 gioco labirinto

# Inclina la cornice insieme alla schermata solo per la copertina.
telefono inizio
magick "$tmp/inizio.miff" -background none -resize x905 -rotate 8 \
    \( +clone -background '#010603' -shadow 84x35-18+37 \) +swap \
    -background none -layers merge +repage "$tmp/copertina.miff"
magick "$modelli/copertina.png" "$tmp/copertina.miff" \
    -gravity center -geometry +482+37 -composite -depth 8 +dither -colors 256 \
    -strip -define png:compression-level=9 "$tmp/copertina.png"

# Sostituisci le anteprime solo dopo aver preparato tutte le immagini.
cp "$tmp"/*.png "$out/"
