#!/bin/bash
# Usage: build.sh stock-libbluetooth_jni.so out-dir
set -euo pipefail
src=$(realpath "$1")
mkdir -p "$2"
out=$(realpath "$2")
cd "$(dirname "$0")"
echo "2d68e5b0baeed136073836d0f241957fa10280f73990319090ec6e33d841af2c  $src" | sha256sum -c -
aarch64-linux-gnu-as storage.S -o "$out/storage.o"
# PLT addresses are from the GOT relocations, not objdump's inferred names.
aarch64-linux-gnu-ld -Ttext=0x7ac344 -e storage --no-relax \
    --defsym=open2_plt=0xe606a8 --defsym=read_plt=0xe60738 --defsym=close_plt=0xe60600 \
    --defsym=source_page=0x2c000 --defsym=loaded=0x7ac4fc --defsym=unavailable=0x7ac4bc \
    "$out/storage.o" -o "$out/storage.elf"
aarch64-linux-gnu-objcopy -O binary -j .text "$out/storage.elf" "$out/bt-bonds.patch"
(( $(stat -c %s "$out/bt-bonds.patch") <= 0x7ac4bc - 0x7ac344 ))
cp "$src" "$out/patched.so"
dd if="$out/bt-bonds.patch" of="$out/patched.so" bs=1 seek=$((0x7ac344)) conv=notrunc status=none
sha256sum "$out/patched.so"
echo "1145fa72b8fc09b238da116f92f6eb4eb7034c79928b816f502dbd15f3467c3b  $out/patched.so" | sha256sum -c -
