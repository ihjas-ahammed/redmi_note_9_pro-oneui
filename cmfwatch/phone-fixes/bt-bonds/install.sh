#!/bin/bash
# Install for next boot. No changes to the running Bluetooth process.
set -euo pipefail
umask 077
cd "$(dirname "$0")"
adb_cmd=(adb -s "${PHONE:-192.168.31.2:5555}")
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
"${adb_cmd[@]}" shell '
    set -e
    [ "$(id -u)" = 0 ]
    [ "$(getprop ro.product.device)" = curtana ]
    [ "$(getprop ro.build.version.incremental)" = S911USQU8GZIF ]
    [ "$(cat /sys/block/dm-4/dm/name)" = odmfix ]
    grep -q "^/dev/block/dm-4 /vendor/odm ext4 ro," /proc/mounts
    [ "$(blockdev --getro /dev/block/dm-4)" = 1 ]
    [ "$(blockdev --getsize64 /dev/block/dm-4)" = 8388608 ]
    [ ! -e /vendor/odm/etc/init/bt-bonds.rc ]
'
"${adb_cmd[@]}" pull /apex/com.android.bt/lib64/libbluetooth_jni.so "$out/original.so"
bash build.sh "$out/original.so" "$out"
backup=$(mktemp -d "${BACKUP_DIR:-../../../backups}/bt-bonds-$(date +%Y%m%d-%H%M%S)-XXXXXX")
echo "Private backup in $(realpath "$backup")"
"${adb_cmd[@]}" exec-out cat /dev/block/dm-4 > "$backup/odmfix.img"
[ "$(stat -c %s "$backup/odmfix.img")" = 8388608 ]
digest=$("${adb_cmd[@]}" shell sha256sum /dev/block/dm-4 | cut -d' ' -f1)
echo "$digest  $backup/odmfix.img" | sha256sum -c -
stage=$("${adb_cmd[@]}" shell mktemp -d /data/local/tmp/bt-bonds.XXXXXXXX)
[[ $stage =~ ^/data/local/tmp/bt-bonds\.[A-Za-z0-9]+$ ]]
cp bt-bonds.sh bt-bonds.rc "$out/"
(cd "$out" && sha256sum bt-bonds.{sh,rc,patch} > manifest)
"${adb_cmd[@]}" push "$out"/bt-bonds.{sh,rc,patch} "$out/manifest" "$stage/"
"${adb_cmd[@]}" shell "cd '$stage' && sh -s" <<'ANDROID'
set -eu
sha256sum -c manifest
dest=/vendor/odm/etc
protect_odm() {
    sync
    mount -o remount,ro /vendor/odm
    blockdev --setro /dev/block/dm-4
}
trap protect_odm EXIT
blockdev --setrw /dev/block/dm-4
mount -o remount,rw /vendor/odm
for f in bt-bonds.patch bt-bonds.sh init/bt-bonds.rc; do
    src=${f##*/}
    cp "$src" "$dest/$f.new"
    chown 0:0 "$dest/$f.new"
    chmod 0644 "$dest/$f.new"
    cmp "$src" "$dest/$f.new"
    mv "$dest/$f.new" "$dest/$f"
done
protect_odm
trap - EXIT
grep -q '^/dev/block/dm-4 /vendor/odm ext4 ro,' /proc/mounts
[ "$(blockdev --getro /dev/block/dm-4)" = 1 ]
ls -l "$dest"/bt-bonds.* "$dest/init/bt-bonds.rc"
ANDROID
"${adb_cmd[@]}" shell "rm -r '$stage'"
