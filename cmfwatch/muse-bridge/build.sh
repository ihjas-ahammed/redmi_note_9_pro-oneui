#!/bin/bash
set -eu
cd "$(dirname "$0")"
export PATH="$(realpath ../../sdk/android-16):$PATH"
jar=../hotspot-bridge/android.jar
mkdir -p build
aapt2 compile --dir res -o build/res.zip
aapt2 link -I "$jar" --manifest AndroidManifest.xml -o build/app.apk build/res.zip
javac --release 11 -cp "$jar" -d build *.java
d8 --lib "$jar" --min-api 31 --output build build/dev/local/musebridge/*.class
(cd build; jar uf app.apk classes.dex)
zipalign -f 4 build/app.apk build/aligned.apk
if ! test -f key.p12; then
 umask 077
 openssl rand -hex 20 > key.pass
 keytool -genkeypair -keystore key.p12 -storepass:file key.pass -alias local -keyalg RSA -validity 3650 -dname CN=MuseWatch
fi
apksigner sign --ks key.p12 --ks-pass file:key.pass --out MuseWatch.apk build/aligned.apk
apksigner verify MuseWatch.apk
