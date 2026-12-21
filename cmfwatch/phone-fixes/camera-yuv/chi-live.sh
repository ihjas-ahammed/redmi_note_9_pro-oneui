#!/system/bin/sh
# Use the realtime path for a preview paired with a 1920-wide YUV reader.
set -eu
[ "$(getprop ro.product.device)" = curtana ]
[ "$(getprop ro.build.version.incremental)" = S911USQU8GZIF ]
src=/vendor/lib64/hw/com.qti.chi.override.so
out=/dev/chi-live.so
stock=6fb492598c112ca466d4c00030a0fc42c8c263d8df8a568761330e92448a4735
patched=a0d2562b512506f4cabbe7385f2033db3225fda7e8a50869b952012481171c81
digest() { sha256sum "$1" | cut -d' ' -f1; }
got=$(digest "$src")
[ "$got" != "$patched" ] || exit 0
[ "$got" = "$stock" ] || { log -t chi-live "skip: unexpected CHI $got"; exit 0; }
tmp=$(mktemp /dev/chi-live.XXXXXXXX)
trap 'rm -f "$tmp"' EXIT
cp "$src" "$tmp"
# IsPreviewZSLStreamConfig, 0x10791c. See choose.s for the instructions.
echo 0b0d40b97f8d00710b01899a6b0540b97f011e7180f4ff54f6ffff17 |
    xxd -r -p | dd of="$tmp" bs=1 seek=1079580 conv=notrunc 2>/dev/null
[ "$(digest "$tmp")" = "$patched" ]
chmod 0644 "$tmp"
chcon u:object_r:vendor_file:s0 "$tmp"
mv "$tmp" "$out"
mount -o bind "$out" "$src"
log -t chi-live "applied $src"
