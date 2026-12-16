#!/bin/bash
# Rehearse the installed overlays in a private mount namespace on the running Redmi.
# No restarts. Only use a separate tmpfs for /dev so even the generated files are isolated.
set -euo pipefail
phone=(adb -s "${PHONE:-192.168.31.2:5555}")
scratch=$("${phone[@]}" shell mktemp -d /data/local/tmp/audio-check.XXXXXXXX)
[[ $scratch =~ ^/data/local/tmp/audio-check\.[A-Za-z0-9]+$ ]]
trap '"${phone[@]}" shell "rmdir $scratch"' EXIT
"${phone[@]}" shell "unshare -m /system/bin/sh -s -- '$scratch'" <<'ANDROID'
set -eu
[ "$(readlink /proc/self/ns/mnt)" != "$(readlink /proc/1/ns/mnt)" ]
mount -o rprivate none /
if grep -q ' shared:' /proc/self/mountinfo; then exit 1; fi
[ "$(getprop ro.product.device)" = curtana ]
[ "$(getprop ro.build.version.incremental)" = S911USQU8GZIF ]
dir=/vendor/odm/etc
lib=/apex/com.android.bt/lib64/libbluetooth_jni.so
xml=/vendor/etc/audio_policy_configuration_sec.xml
digest() { sha256sum "$1" | cut -d' ' -f1; }
[ "$(digest "$lib")" = 0e73bc68db8727530f6c8b7add9007754fd3911e9b1e7d9736a8399a5e39ebe4 ]
[ "$(digest "$xml")" = ea436386e2e33a3ebdaec27407455fa0501f9c15a4b5c0ee9c577d5f398c3143 ]
[ "$(digest "$dir/init/muse-audio.rc")" = 0d8581c627b68aeaccafee37da83c33b00cc82903a54339006e50554f16b5947 ]
[ "$(digest "$dir/init/bt-bonds.rc")" = 624ef73ff4a6ab49992c2c9be9294fbf87b10f21f59cb15a1c2ca040faf1c266 ]
[ "$(digest "$dir/init/bt-software-audio.rc")" = 7d4fc0c999a0ffc673a8541b5379fab5baa03aaecf9a40c1f86597e2c68cef4c ]
[ "$(digest "$dir/bt-bonds.sh")" = f06833c5bc7cc9c7f81fdcaa3f3961b9153afd8d21c193391021ea73a1b2a1d1 ]
[ "$(digest "$dir/bt-audio.sh")" = 6fc52d645519669621a430bdfa44c1f8404cd8edbd4a317550b55185c94453e6 ]
[ "$(stat -c %u:%g:%a:%s /data/misc/bt-bonds/storage)" = 0:1002:440:32 ]
# Drop the two layers on each target, plus the propagated policy alias.
umount -l "$lib"
umount -l "$lib"
umount -l "$xml"
umount -l "$xml"
umount -l "$dir/muse-audio.xml"
[ "$(digest "$lib")" = 2d68e5b0baeed136073836d0f241957fa10280f73990319090ec6e33d841af2c ]
[ "$(digest "$dir/muse-audio.xml")" = 1f89287b484c662a12757c15bcf2eaa78343f409f31a48889a4a208b7362753f ]
mount -o bind /dev "$1"
mount -t tmpfs -o size=64m tmpfs /dev
[ "$(stat -c %d /dev)" != "$(stat -c %d "$1")" ]
for d in __properties__ socket; do mkdir "/dev/$d"; mount -o bind "$1/$d" "/dev/$d"; done
for f in null random urandom; do ln -s "$1/$f" "/dev/$f"; done
[ ! -e /dev/bt-bonds.so ] && [ ! -e /dev/bt-audio.so ] || exit 1
# A synthetic file exercises the metadata checks without using a real key.
mkdir /dev/test-storage
truncate -s 32 /dev/test-storage/storage
chown 0:1002 /dev/test-storage /dev/test-storage/storage
chmod 0710 /dev/test-storage
chmod 0440 /dev/test-storage/storage
mount -o bind /dev/test-storage /data/misc/bt-bonds
echo 'Replaying post-fs and post-fs-data in the isolated namespace'
mount -o bind "$dir/muse-audio.xml" "$xml"
/system/bin/sh "$dir/bt-bonds.sh"
[ "$(digest "$lib")" = 1145fa72b8fc09b238da116f92f6eb4eb7034c79928b816f502dbd15f3467c3b ]
/system/bin/sh "$dir/bt-audio.sh"
sha256sum "$lib" "$xml"
[ "$(digest "$lib")" = 0e73bc68db8727530f6c8b7add9007754fd3911e9b1e7d9736a8399a5e39ebe4 ]
[ "$(digest "$xml")" = ea436386e2e33a3ebdaec27407455fa0501f9c15a4b5c0ee9c577d5f398c3143 ]
echo 'Startup overlay digests match the working configuration'
ANDROID
