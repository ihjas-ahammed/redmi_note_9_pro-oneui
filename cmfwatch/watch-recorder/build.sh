#!/bin/bash
set -eu
cd "$(dirname "$0")"
export PATH="$(realpath ../../sdk/android-16):$PATH"
mkdir -p build
manifest=AndroidManifest.xml
rm -f build/res.zip; aapt2 compile --dir res -o build/res.zip
aapt2 link -I ../hotspot-bridge/android.jar --java build --manifest "$manifest" -o build/app.apk build/res.zip
mkdir -p build/dev/local/watchrecorder; find build/dev/local/watchrecorder -name "*.class" -delete
javac --release 11 -cp ../hotspot-bridge/android.jar -d build *.java build/dev/local/watchrecorder/R.java
d8 --lib ../hotspot-bridge/android.jar --min-api 36 --output build build/dev/local/watchrecorder/*.class
(cd build; jar uf app.apk classes.dex)
zipalign -f 4 build/app.apk build/aligned.apk
if ! test -f key.p12; then
 umask 077
 openssl rand -hex 20 > key.pass
 keytool -genkeypair -keystore key.p12 -storepass:file key.pass -alias local -keyalg RSA -validity 3650 -dname CN=WatchRecorder
fi
apksigner sign --ks key.p12 --ks-pass file:key.pass --out WatchRecorder.apk build/aligned.apk
apksigner verify WatchRecorder.apk
