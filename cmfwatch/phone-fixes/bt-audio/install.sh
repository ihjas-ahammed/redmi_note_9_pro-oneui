#!/bin/bash
# Install only for the next boot. Optional argument is the bt-bonds output for a live trial.
set -euo pipefail
umask 077
input=${1:+$(realpath "$1")}
cd "$(dirname "$0")"
phone=(adb -s "${PHONE:-192.168.31.2:5555}")
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
"${phone[@]}" shell '
    set -e
    [ "$(id -u)" = 0 ]
    [ "$(getprop ro.product.device)" = curtana ]
    [ "$(getprop ro.build.version.incremental)" = S911USQU8GZIF ]
    [ "$(cat /sys/block/dm-4/dm/name)" = odmfix ]
    grep -q "^/dev/block/dm-4 /vendor/odm ext4 ro," /proc/mounts
    [ "$(blockdev --getro /dev/block/dm-4)" = 1 ]
    [ "$(blockdev --getsize64 /dev/block/dm-4)" = 8388608 ]
    cd /vendor/odm/etc
    for f in bt-audio.xml bt-audio.patch bt-audio.sh init/bt-software-audio.rc; do
        [ ! -e "$f" ] && [ ! -e "$f.new" ] || exit 1
    done
    case $(sha256sum /apex/com.android.bt/lib64/libbluetooth_jni.so | cut -d" " -f1) in
        1145fa72b8fc09b238da116f92f6eb4eb7034c79928b816f502dbd15f3467c3b|0e73bc68db8727530f6c8b7add9007754fd3911e9b1e7d9736a8399a5e39ebe4) ;;
        *) exit 1 ;;
    esac
'
for f in init/bt-bonds.rc init/muse-audio.rc bt-bonds.sh; do
    src=../bt-bonds/${f##*/}
    if [[ $f == init/muse-audio.rc ]]; then src=../../muse-bridge/audio/muse-audio.rc; fi
    cmp "$src" <("${phone[@]}" exec-out cat "/vendor/odm/etc/$f")
done
if [[ -z $input ]]; then
    input=$out/bonded.so
    "${phone[@]}" pull /apex/com.android.bt/lib64/libbluetooth_jni.so "$input"
fi
python3 build.py "$input" "$out"
python3 policy.py "$out/bt-audio.xml"
for f in bt-audio.patch bt-audio.xml bt-audio.so; do
    grep -q "$(sha256sum "$out/$f" | cut -d' ' -f1)" bt-audio.sh
done
cp bt-audio.sh bt-software-audio.rc "$out/"
(cd "$out" && sha256sum bt-audio.{xml,patch,sh} bt-software-audio.rc > manifest)
backup=$(mktemp -d "${BACKUP_DIR:-../../../backups}/bt-audio-$(date +%Y%m%d-%H%M%S)-XXXXXX")
echo "Private backup in $(realpath "$backup")"
"${phone[@]}" exec-out cat /dev/block/dm-4 > "$backup/odmfix.img"
[ "$(stat -c %s "$backup/odmfix.img")" = 8388608 ]
digest=$("${phone[@]}" shell sha256sum /dev/block/dm-4 | cut -d' ' -f1)
echo "$digest  $backup/odmfix.img" | sha256sum -c -
stage=$("${phone[@]}" shell mktemp -d /data/local/tmp/bt-audio.XXXXXXXX)
[[ $stage =~ ^/data/local/tmp/bt-audio\.[A-Za-z0-9]+$ ]]
"${phone[@]}" push "$out"/bt-audio.{xml,patch,sh} "$out"/{bt-software-audio.rc,manifest} "$stage/"
"${phone[@]}" shell "cd '$stage' && sh -s" <<'ANDROID'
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
for f in bt-audio.xml bt-audio.patch bt-audio.sh init/bt-software-audio.rc; do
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
ls -lZ "$dest"/bt-audio.* "$dest/init/bt-software-audio.rc"
ANDROID
"${phone[@]}" shell "rm -r '$stage'"
