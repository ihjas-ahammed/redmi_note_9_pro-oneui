#!/bin/bash
set -eu
cd "$(dirname "$0")"
export PATH="$(realpath ../../sdk/android-16):$PATH"
mkdir -p build
manifest=AndroidManifest.xml
if [ "${1:-}" = test ]; then sed 's@</manifest>@<instrumentation android:name=".Check" android:targetPackage="dev.local.hotspot"/></manifest>@' AndroidManifest.xml > build/check.xml; manifest=build/check.xml; fi
aapt2 link -I android.jar --manifest "$manifest" -o build/app.apk
mkdir -p build/dev/local/hotspot
find build/dev/local/hotspot -maxdepth 1 -name "*.class" -delete
javac --release 11 -cp android.jar -d build *.java
d8 --lib android.jar --min-api 36 --output build build/dev/local/hotspot/*.class
(cd build; jar uf app.apk classes.dex)
zipalign -f 4 build/app.apk build/aligned.apk
if ! test -f key.p12; then
 umask 077
 openssl rand -hex 20 > key.pass
 keytool -genkeypair -keystore key.p12 -storepass:file key.pass -alias local -keyalg RSA -validity 3650 -dname CN=Hotspot123
fi
apksigner sign --ks key.p12 --ks-pass file:key.pass --out Hotspot123.apk build/aligned.apk
apksigner verify Hotspot123.apk
