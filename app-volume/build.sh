#!/bin/bash
set -eu
cd "$(dirname "$0")"
export PATH="$(realpath ../sdk/android-16):$PATH"
jar=../cmfwatch/hotspot-bridge/android.jar
rm -rf build; mkdir -p build
aapt2 compile --dir res -o build/res.zip
aapt2 link -I "$jar" --manifest AndroidManifest.xml -o build/app.apk build/res.zip
javac --release 11 -cp "$jar" -d build *.java
d8 --lib "$jar" --min-api 33 --output build build/dev/local/appvolume/*.class
(cd build; jar uf app.apk classes.dex)
zipalign -f 4 build/app.apk build/aligned.apk
if ! test -f key.p12; then
 umask 077
 openssl rand -hex 20 > key.pass
 keytool -genkeypair -keystore key.p12 -storepass:file key.pass -alias local -keyalg RSA -validity 3650 -dname CN=AppVolume
fi
apksigner sign --ks key.p12 --ks-pass file:key.pass --out AppVolume.apk build/aligned.apk
apksigner verify AppVolume.apk
