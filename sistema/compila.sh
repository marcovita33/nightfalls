#!/bin/bash
# Compila il C prodotto da crea-app.sh per ARM11 e prepara il disco iniziale. Servono gcc-arm-linux-gnueabi e cpio.
set -euo pipefail
cd "$(dirname "$0")/.."; S=sistema; B=build/sistema
F="-std=gnu11 -D_GNU_SOURCE -O2 -march=armv6 -mtune=arm1136jf-s -marm -mfpu=vfp -mfloat-abi=softfp -fno-strict-aliasing -fwrapv -ffunction-sections -fdata-sections -w -MMD -iquote $B/c -iquote $S/nativo -Dputwchar=nf_lettera"  # nel programma statico la putwchar di glibc salta a un indirizzo nullo
mkdir -p $B/o; export F B
(cd $B/c; grep '\.c$' all.txt | sort -u) | xargs -P "$(nproc)" -I{} bash -c 'o=$B/o/$(echo "{}"|tr / _).o; [ "$o" -nt "$B/c/{}" ] || arm-linux-gnueabi-gcc $F -c "$B/c/{}" -o "$o"'
arm-linux-gnueabi-gcc $F -Wall -c $S/nativo/nativo.c -o $B/nativo.o
grep '\.c$' $B/c/all.txt | sort -u | tr / _ | sed "s|^|$B/o/|;s|$|.o|" > $B/pezzi.txt
arm-linux-gnueabi-gcc -static -Wl,--gc-sections -o $B/disco/init @$B/pezzi.txt $B/nativo.o -lm -lrt
arm-linux-gnueabi-strip -o $B/init-leggero $B/disco/init; cp $B/disco/init $B/init-simboli; mv $B/init-leggero $B/disco/init
mkdir -p $B/disco/dev $B/disco/etc; echo 'root:x:0:0::/memoria:/init' > $B/disco/etc/passwd  # TeaVM ci cerca la cartella dell'utente
[ -e $B/disco/dev/console ] || mknod $B/disco/dev/console c 5 1
(cd $B/disco; find . | sort | cpio -o -H newc -R 0:0 --quiet | gzip -6) > $B/disco.gz
ls -l $B/disco/init $B/disco.gz
