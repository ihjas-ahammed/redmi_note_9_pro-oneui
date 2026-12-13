#!/bin/bash
# usage: build.sh [make targets...]   (defaults: Image.gz dtbs)
set -e
export PATH=/home/ihjas/miatoll-work/toolchain/clang-r522817/bin:$PATH
cd /home/ihjas/miatoll-work/kernel-src/src16
MK="make -j4 O=../out ARCH=arm64 CC=clang LD=ld.lld AR=llvm-ar NM=llvm-nm OBJCOPY=llvm-objcopy OBJDUMP=llvm-objdump STRIP=llvm-strip CLANG_TRIPLE=aarch64-linux-gnu- CROSS_COMPILE=aarch64-linux-gnu- CROSS_COMPILE_ARM32=arm-linux-gnueabi-"
$MK "$@"
