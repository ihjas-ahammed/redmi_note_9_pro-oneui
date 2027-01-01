#!/bin/bash
# Builds Call Toggles from smali. Fast, Replies, Allow and Miles' client are compiled from source; Dark, Redirect and the
# rest are edited in smali/, since the version on the phone (1.7) was newer than the Java files next door.
# The version stands in Manifest.xml, which becomes the binary AndroidManifest.xml here.
# Needs apktool, ../android.jar, ../../../sdk/android-16 and ../key.p12 with ../key.pass (never in git).
set -e
here=$(cd "$(dirname "$0")" && pwd); T=$(realpath "$here/../../../sdk/android-16"); J=$here/../android.jar
w=$(mktemp -d); trap 'rm -rf "$w"' EXIT; mkdir "$w/c" "$w/d"
"$T/aapt2" link -I "$J" --manifest "$here/Manifest.xml" -o "$w/fast.apk"
javac --release 11 -cp "$J" -d "$w/c" "$here"/../*.java "$here"/../../tap-macros/miles-api/MilesApi.java
"$T/d8" --min-api 34 --lib "$J" --output "$w/d" "$w"/c/dev/local/hotspot/{Fast,Replies,Allow}*.class "$w"/c/ai/meta/miles/api/*.class
python3 -I - "$here" "$w" <<'PY'
import sys, zipfile
o = zipfile.ZipFile(sys.argv[2] + '/fast.apk', 'a')
o.write(sys.argv[2] + '/d/classes.dex', 'classes.dex')
open(sys.argv[1] + '/AndroidManifest.xml', 'wb').write(o.read('AndroidManifest.xml')); o.close()
PY
apktool d -r -f -o "$w/fast" "$w/fast.apk" >/dev/null
to=$here/smali/dev/local/hotspot
rm -rf "$to"/{Fast,Replies,Allow}*.smali "$here/smali/ai"
cp "$w"/fast/smali/dev/local/hotspot/*.smali "$to/"; cp -r "$w/fast/smali/ai" "$here/smali/"
apktool b -o "$w/unsigned.apk" "$here" >/dev/null; rm -rf "$here/build"
"$T/zipalign" -f 4 "$w/unsigned.apk" "$w/aligned.apk"
"$T/apksigner" sign --ks "$here/../key.p12" --ks-pass "file:$here/../key.pass" --out "$here/CallToggles.apk" "$w/aligned.apk"
"$T/aapt2" dump badging "$here/CallToggles.apk" | head -n 1
