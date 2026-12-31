#!/bin/bash
# Adds DialGate to the presenter Bluetooth.apk copy already used by cmf-presenter.
# usage: build.sh SOURCE.apk OUT.apk   (needs apktool, d8, zipalign; ANDROID_JAR and BT=build-tools dir)
set -e
src=$(realpath "$1"); out=$(realpath -m "$2"); here=$(cd "$(dirname "$0")" && pwd); w=$(mktemp -d); trap 'rm -rf "$w"' EXIT
mkdir -p "$w/c" "$w/d"
javac --release 11 -cp "$ANDROID_JAR" -d "$w/c" "$here"/java/com/android/bluetooth/hfp/DialGate.java
"$BT/d8" --min-api 34 --lib "$ANDROID_JAR" --output "$w/d" "$w"/c/com/android/bluetooth/hfp/*.class
python3 -I - "$src" "$w" <<'PY'
import sys, zipfile
s = zipfile.ZipFile(sys.argv[1]); w = sys.argv[2]
with zipfile.ZipFile(w + '/g.apk', 'w') as o:
    o.writestr('AndroidManifest.xml', s.read('AndroidManifest.xml')); o.write(w + '/d/classes.dex', 'classes.dex')
PY
apktool d -r -f -o "$w/g" "$w/g.apk" >/dev/null; apktool d -r -f -o "$w/s" "$src" >/dev/null
rm -f "$w"/s/smali/com/android/bluetooth/hfp/DialGate*.smali
cp "$w"/g/smali/com/android/bluetooth/hfp/DialGate*.smali "$w/s/smali/com/android/bluetooth/hfp/"
python3 -I - "$w/s/smali/com/android/bluetooth/hfp/HeadsetService.smali" <<'PY'
import sys
p = sys.argv[1]; s = open(p).read()
if 'hfp/DialGate;->take' in s: sys.exit()  # SOURCE has the hook already: only DialGate itself is replaced
i = s.index('.method public dialOutgoingCallWithRedialCalltype(Landroid/bluetooth/BluetoothDevice;Ljava/lang/String;Ljava/lang/String;Z)Z')
j = s.index('.locals', i); k = s.index('\n', j); assert int(s[j+7:k]) >= 1
s = s[:k] + '''

    invoke-static {p0, p2}, Lcom/android/bluetooth/hfp/DialGate;->take(Landroid/content/Context;Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cmf_dial

    const/4 v0, 0x0

    return v0

    :cmf_dial''' + s[k:]
open(p, 'w').write(s)
PY
apktool b -o "$w/b.apk" "$w/s" >/dev/null
python3 -I - "$src" "$w" <<'PY'
import sys, zipfile
s = zipfile.ZipFile(sys.argv[1]); w = sys.argv[2]; n = zipfile.ZipFile(w + '/b.apk')
with zipfile.ZipFile(w + '/o.apk', 'w') as o:
    for i in s.infolist():
        z = zipfile.ZipInfo(i.filename, i.date_time); z.compress_type = i.compress_type; z.external_attr = i.external_attr
        o.writestr(z, n.read('classes.dex') if i.filename == 'classes.dex' else s.read(i.filename))
PY
"$BT/zipalign" -f -p 4 "$w/o.apk" "$out"; "$BT/zipalign" -c -p 4 "$out"; sha256sum "$out"
