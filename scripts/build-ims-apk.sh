#!/usr/bin/env bash
# Repack Qualcomm ims.apk with its JNI libs inside (lib/arm64-v8a, stored, page aligned) and re-sign.
# The app lives on system_ext, so it must carry its own native libs. Needs build-tools (zipalign, apksigner) + keytool.
set -euo pipefail
IN=${1:-blobs/ims/ims.apk.orig}; LIBS=${2:-blobs/ims/lib/arm64}; OUT=${3:-out/imsapp}
mkdir -p "$OUT/lib/arm64"; cp "$LIBS"/*.so "$OUT/lib/arm64/"
python3 - "$IN" "$LIBS" <<'PY'
import sys, zipfile, os
src = zipfile.ZipFile(sys.argv[1]); out = zipfile.ZipFile('ims-unsigned.apk', 'w')
for i in src.infolist():
    if not i.filename.startswith('META-INF/'):
        out.writestr(i, src.read(i.filename), compress_type=i.compress_type)
for l in sorted(os.listdir(sys.argv[2])):
    zi = zipfile.ZipInfo('lib/arm64-v8a/' + l); zi.compress_type = zipfile.ZIP_STORED
    out.writestr(zi, open(os.path.join(sys.argv[2], l), 'rb').read())
out.close()
PY
[ -f ims.keystore ] || keytool -genkeypair -keystore ims.keystore -storepass imsfix -keypass imsfix \
  -alias ims -keyalg RSA -keysize 2048 -validity 20000 -dname "CN=imsfix"
zipalign -f -p 4 ims-unsigned.apk ims-aligned.apk
apksigner sign --ks ims.keystore --ks-pass pass:imsfix --key-pass pass:imsfix --out "$OUT/ims.apk" ims-aligned.apk
rm -f ims-unsigned.apk ims-aligned.apk "$OUT/ims.apk.idsig"
echo "built $OUT (ims.apk + lib/arm64)"
