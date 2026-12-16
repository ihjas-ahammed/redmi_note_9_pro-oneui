#!/system/bin/sh
# Run after bt-bonds. Adapt the software audio client in a separate tmpfs copy.
set -eu
umask 077
src=/apex/com.android.bt/lib64/libbluetooth_jni.so
policy=/vendor/etc/audio_policy_configuration_sec.xml
dir=${1:-/vendor/odm/etc}
xml=$dir/bt-audio.xml
out=/dev/bt-audio.so
stage=preflight
trap 'log -t bt-audio "skipped at $stage"' EXIT
digest() { sha256sum "$1" | cut -d' ' -f1; }
[ "$(getprop ro.product.device)" = curtana ]
[ "$(getprop ro.build.version.incremental)" = S911USQU8GZIF ]
[ "$(digest "$dir/bt-audio.patch")" = 4cbde45112193094f8458092544179c152520d8591c299d3d5b0b961c0f205d6 ]
[ "$(digest "$src")" = 1145fa72b8fc09b238da116f92f6eb4eb7034c79928b816f502dbd15f3467c3b ]
[ "$(digest "$policy")" = 1f89287b484c662a12757c15bcf2eaa78343f409f31a48889a4a208b7362753f ]
[ "$(digest "$xml")" = ea436386e2e33a3ebdaec27407455fa0501f9c15a4b5c0ee9c577d5f398c3143 ]
[ -f /vendor/lib/hw/audio.bluetooth.default.so ]
[ -f /vendor/lib/hw/android.hardware.bluetooth.audio@2.0-impl.so ]
stage=descriptors
tmp=$(mktemp /dev/bt-audio.XXXXXXXX)
cp "$src" "$tmp"
. "$dir/bt-audio.patch"
[ "$(digest "$tmp")" = 0e73bc68db8727530f6c8b7add9007754fd3911e9b1e7d9736a8399a5e39ebe4 ]
chmod 0444 "$tmp"
chcon u:object_r:system_lib_file:s0 "$tmp"
mv "$tmp" "$out"
stage=mount
mount -o bind "$xml" "$policy"
mount -o bind "$out" "$src" || { umount "$policy"; exit 1; }
trap - EXIT
log -t bt-audio 'mounted software A2DP policy and Android 2.0 descriptors'
