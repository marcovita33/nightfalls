#!/bin/bash
# Accende Nightfalls OS in un telefono simulato: ARM1136, 128 MB, schermo 360x640, tocco, microSD, GPS sulla seconda seriale.
# Uso: sistema/simulatore.sh scheda.img [altre opzioni di qemu]; al posto della scheda, "-" per farne a meno. Senza opzioni apre una finestra. Il GPS si alimenta con sistema/gps.py.
cd "$(dirname "$0")/.."; B=build/sistema; SD=$1; shift
[ "$SD" = - ] || set -- -drive if=sd,format=raw,file="$SD" "$@"
exec qemu-system-arm -M versatilepb -cpu arm1136-r2 -m 128 -kernel $B/zImage -dtb $B/versatile-pb.dtb -initrd $B/disco.gz \
  -append "console=ttyAMA0 quiet loglevel=4 panic=5 rdinit=/init" \
  -vga none -device virtio-gpu-pci,id=schermo,xres=360,yres=640 -device virtio-tablet-pci -device virtio-keyboard-pci \
  -rtc base=localtime,clock=vm "$@"
