#!/bin/sh
# Prove su PC delle parti senza schermo. Prima serve tools/build.sh.
set -e
cd "$(dirname "$0")/.."
mkdir -p build/prove
CP=build/nightfalls/classi:lib/cldc.jar:lib/midp.jar:lib/jsr75.jar:build/nightfalls/stub:build/nightfalls/fuse
javac -nowarn -encoding UTF-8 -cp "$CP" -d build/prove app/prove/*.java
java -cp "build/prove:$CP" Prove
