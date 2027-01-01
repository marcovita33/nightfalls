#!/bin/bash
# Compila il nucleo Linux 6.8 per il telefono simulato. Servono linux-source-6.8.0, gcc-arm-linux-gnueabi, bc, bison e flex.
# Uso: sistema/nucleo/crea.sh cartella-di-lavoro
set -euo pipefail
Q=$(cd "$(dirname "$0")" && pwd); B=$Q/../../build/sistema; mkdir -p "$1" "$B"; cd "$1"
if [ ! -d linux-source-6.8.0 ]; then
  tar xjf /usr/src/linux-source-6.8.0.tar.bz2
  patch -d linux-source-6.8.0 -p1 < "$Q/simulatore.patch"
fi
cd linux-source-6.8.0; export ARCH=arm CROSS_COMPILE=arm-linux-gnueabi-
make allnoconfig KCONFIG_ALLCONFIG="$Q/nightfalls.config"
make -j"$(nproc)" zImage dtbs
cp arch/arm/boot/zImage arch/arm/boot/dts/arm/versatile-pb.dtb "$B/"
