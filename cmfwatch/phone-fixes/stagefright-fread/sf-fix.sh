#!/system/bin/sh
# Samsung ACodec::reconfigEncoder4OtherApps calls fread(buf,1,512,fp) on a
# 255-byte buffer, then writes buf[n] = 0. Limit n to 254 on both ABIs.
# Independent checks allow the 32-bit fix to run over an existing 64-bit fix.
[ "$(getprop ro.product.device)" = curtana ] || exit 0
[ "$(getprop ro.build.version.incremental)" = S911USQU8GZIF ] || exit 0

digest() { sha256sum "$1" | cut -d' ' -f1; }
patch_lib() (
    set -eu
    src=$1 out=$2 offset=$3 bytes=$4 original=$5 patched=$6
    got=$(digest "$src")
    [ "$got" != "$patched" ] || exit 0
    if [ "$got" != "$original" ]; then
        log -t sf-fix "skip: unexpected $src $got"
        exit 0
    fi
    tmp=$(mktemp /dev/libsf.XXXXXXXX)
    trap 'rm -f "$tmp"' EXIT
    cp "$src" "$tmp"
    printf '%b' "$bytes" | dd of="$tmp" bs=1 seek="$offset" conv=notrunc 2>/dev/null
    [ "$(digest "$tmp")" = "$patched" ]
    chmod 0644 "$tmp"
    chcon u:object_r:system_lib_file:s0 "$tmp"
    mv "$tmp" "$out"
    mount -o bind "$out" "$src"
    log -t sf-fix "applied $src"
)

# ARM64: mov w2,#0xfe at 0xf2344
patch_lib /system/lib64/libstagefright.so /dev/libsf64p.so 992068 '\0302\0037\0200R' \
    b87b3a4fe5b146b8eff036b60a303f78fe6c4b4e45904b84d48e173c28bde567 \
    d104300e49e18599ff9c362f4b6f0e52423066e0768d1ad2aeb472c2f0b0c968
# Thumb-2: mov.w r2,#0xfe at 0xa5590 (virtual address 0xa6590)
patch_lib /system/lib/libstagefright.so /dev/libsf32p.so 677264 '\0117\0360\0376\0002' \
    663ec7cf2a099a04ef3fbb4993bd22447a272d5de6232a655a35a5307a8d4684 \
    9f8e4cb3697bcf02834a9b076b5066c423c509bf8fb0373efd10880fb62e87b5
