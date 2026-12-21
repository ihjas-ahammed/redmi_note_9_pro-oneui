#!/bin/bash
# Read-only check of the live service mappings. Does not open a camera.
set -euo pipefail
cd "$(dirname "$0")"
phone=(adb)
if [[ -n ${PHONE:-} ]]; then phone+=(-s "$PHONE"); fi
for file in stagefright-fread/sf-fix.{rc,sh} camera-yuv/chi-live.{rc,sh}; do
    name=${file##*/}
    if [[ $name == *.rc ]]; then name=init/$name; fi
    "${phone[@]}" exec-out cat "/vendor/odm/etc/$name" | cmp "$file" -
done
"${phone[@]}" shell sh -s <<'ANDROID'
set -eu
check_mapping() {
    process=$1 lib=$2 copy=$3 expected=$4
    echo "Checking $process $lib"
    [ "$lib" -ef "$copy" ]
    [ "$(sha256sum "$lib" | cut -d' ' -f1)" = "$expected" ]
    pid=$(pidof "$process")
    inode=$(stat -c %i "$copy")
    awk -v ino="$inode" -v lib="$lib" '$2 == "r-xp" && $5 == ino && $6 == lib { found=1 } END { exit !found }' "/proc/$pid/maps"
}
check_mapping mediaserver32 /system/lib/libstagefright.so /dev/libsf32p.so \
    9f8e4cb3697bcf02834a9b076b5066c423c509bf8fb0373efd10880fb62e87b5
check_mapping zygote64 /system/lib64/libstagefright.so /dev/libsf64p.so \
    d104300e49e18599ff9c362f4b6f0e52423066e0768d1ad2aeb472c2f0b0c968
check_mapping android.hardware.camera.provider@2.4-service_64 /vendor/lib64/hw/com.qti.chi.override.so /dev/chi-live.so \
    a0d2562b512506f4cabbe7385f2033db3225fda7e8a50869b952012481171c81
grep -q '^/dev/block/dm-4 /vendor/odm ext4 ro,' /proc/mounts
[ "$(blockdev --getro /dev/block/dm-4)" = 1 ]
echo 'Video overlays match and odmfix is read-only'
ANDROID
