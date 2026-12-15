#!/system/bin/sh
# Mount only an exact, known Bluetooth build. Never modify the signed APEX.
set -eu
umask 077
src=/apex/com.android.bt/lib64/libbluetooth_jni.so
out=/dev/bt-bonds.so
dir=/data/misc/bt-bonds
orig=2d68e5b0baeed136073836d0f241957fa10280f73990319090ec6e33d841af2c
patched=1145fa72b8fc09b238da116f92f6eb4eb7034c79928b816f502dbd15f3467c3b
stage=source
trap 'log -t bt-bonds "skipped at $stage"' EXIT
file_digest() { sha256sum "$1" | cut -d' ' -f1; }
[ "$(file_digest "$src")" = "$orig" ]
stage=copy
cp "$src" "$out"
dd if=/vendor/odm/etc/bt-bonds.patch of="$out" bs=1 seek=8045380 conv=notrunc
[ "$(file_digest "$out")" = "$patched" ]
chmod 0444 "$out"
chcon u:object_r:system_lib_file:s0 "$out"

# Only root can replace the file. The Bluetooth group can traverse the
# directory and read the key. Never regenerate over missing/damaged state.
stage=storage
if [ ! -e "$dir" ]; then
    tmp=$(mktemp -d /data/misc/bt-bonds.XXXXXXXX)
    dd if=/dev/urandom of="$tmp/storage" bs=32 count=1
    [ "$(stat -c %s "$tmp/storage")" = 32 ]
    chown 0:1002 "$tmp" "$tmp/storage"
    chmod 0710 "$tmp"
    chmod 0440 "$tmp/storage"
    chcon u:object_r:bluetooth_data_file:s0 "$tmp" "$tmp/storage"
    mv "$tmp" "$dir"
    sync
fi
[ ! -L "$dir" ] && [ ! -L "$dir/storage" ] || exit 1
[ -f "$dir/storage" ]
[ "$(stat -c %u:%g:%a "$dir")" = 0:1002:710 ]
[ "$(stat -c %u:%g:%a:%s "$dir/storage")" = 0:1002:440:32 ]
stage=mount
mount -o bind "$out" "$src"
trap - EXIT
log -t bt-bonds "mounted Bluetooth storage fix"
