#!/usr/bin/env bash
# Download the proprietary files this setup needs from their upstream sources.
# Nothing proprietary is stored in this repo.
#   - Camera sensor/tuning blobs + Qualcomm IMS apk/JNI libs: TheMuppets (LineageOS 22.2, miatoll)
#   - Qualcomm IMS framework jars: extracted from an official LineageOS 22.2 miatoll build
set -euo pipefail
OUT=${1:-blobs}
B=https://raw.githubusercontent.com/TheMuppets/proprietary_vendor_xiaomi_miatoll/lineage-22.2/proprietary
mkdir -p "$OUT"/camera "$OUT"/ims/lib/arm64 "$OUT"/framework
for f in com.qti.sensormodule.ofilm_s5kgw1.bin com.qti.sensormodule.ofilm_s5kgw1_mirrorflip.bin \
         com.qti.sensormodule.sunny_s5kgw1.bin com.qti.sensormodule.sunny_s5kgw1_mirrorflip.bin \
         com.qti.sensormodule.sunny_ov32a1q.bin com.qti.tuned.ofilm_s5kgw1.bin \
         com.qti.tuned.sunny_s5kgw1.bin com.qti.tuned.sunny_ov32a1q.bin; do
  curl -fsSL "$B/vendor/lib64/camera/$f" -o "$OUT/camera/$f"
done
curl -fsSL "$B/system_ext/priv-app/ims/ims.apk" -o "$OUT/ims/ims.apk.orig"
for l in libimsmedia_jni.so libimscamera_jni.so; do
  curl -fsSL "$B/system_ext/lib64/$l" -o "$OUT/ims/lib/arm64/$l"
done
cat <<MSG
Done. Still needed by hand, from a LineageOS 22.2 miatoll zip (extract payload.bin, then the ext4 images):
  product.img    -> framework/ims-ext-common.jar
  system_ext.img -> framework/qti-telephony-hidl-wrapper.jar, framework/qti-telephony-utils.jar
  e.g.  debugfs -R "dump /framework/ims-ext-common.jar $OUT/framework/ims-ext-common.jar" product.img
Copy them into $OUT/framework/.
MSG
