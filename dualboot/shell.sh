#!/bin/bash
# shell.sh BUILD: our own cheip-shell, Cheip OS' interface with files/shell.patch, for more.sh. BUILD has img/ and apk/ (see README.md). Needs rust, clang,
# lld and about 9 GB of memory; 15 minutes the first time. Source: github.com/cheipstudio-cmyk/cheip-os, GPL-3.0, at the commit below.
set -e
AT=4a2dca99aad1bf1012f54ab6e7fddde51415305d
B=$(cd "$1" && pwd); F=$(cd "$(dirname "$0")" && pwd)/files; T=aarch64-unknown-linux-musl; X=aarch64-alpine-linux-musl; M=$B/sys/m; mkdir -p "$B"/sys/{up,wk,m} "$B/shell"
rustup -q target add $T
mountpoint -q "$M" || mount -t overlay overlay -o "lowerdir=$B/img,upperdir=$B/sys/up,workdir=$B/sys/wk" "$M"
"$B/apk/sbin/apk.static" --root "$M" --arch aarch64 --cache-dir "$B/apkcache" --no-interactive --no-scripts --repositories-file "$M/etc/apk/repositories" \
  add musl-dev gcc libgcc eudev-dev libinput-dev libdrm-dev mesa-dev libxkbcommon-dev fontconfig-dev libseat-dev gstreamer-dev gst-plugins-base-dev | tail -n 1
[ -d "$B/cheip-src" ] || { git clone -q https://github.com/cheipstudio-cmyk/cheip-os.git "$B/cheip-src"; git -C "$B/cheip-src" checkout -q $AT; git -C "$B/cheip-src" apply "$F/shell.patch"; }
export PKG_CONFIG_SYSROOT_DIR=$M PKG_CONFIG_LIBDIR=$M/usr/lib/pkgconfig:$M/usr/share/pkgconfig PKG_CONFIG_ALLOW_CROSS=1
export CC_aarch64_unknown_linux_musl=clang CXX_aarch64_unknown_linux_musl=clang++ AR_aarch64_unknown_linux_musl=llvm-ar
export CFLAGS_aarch64_unknown_linux_musl="--target=$X --sysroot=$M" CXXFLAGS_aarch64_unknown_linux_musl="--target=$X --sysroot=$M"
export CARGO_TARGET_AARCH64_UNKNOWN_LINUX_MUSL_LINKER=clang
export CARGO_TARGET_AARCH64_UNKNOWN_LINUX_MUSL_RUSTFLAGS="-C target-feature=-crt-static -C target-cpu=cortex-a76 -C link-arg=--target=$X -C link-arg=--sysroot=$M -C link-arg=-fuse-ld=lld"
(cd "$B/cheip-src/shell" && cargo build --release --locked --target $T --no-default-features --features device --bin cheip-shell)
cp "$B/cheip-src/shell/target/$T/release/cheip-shell" "$B/cheip-src/system/cheip-helper" "$B/shell/"
clang --target=$X --sysroot="$M" -fuse-ld=lld -shared -fPIC -Os -o "$B/shell/more-libc.so" "$F/more-libc.c"
ls -l "$B/shell"
