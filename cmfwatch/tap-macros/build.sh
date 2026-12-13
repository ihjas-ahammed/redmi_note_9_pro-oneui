#!/bin/bash
set -eu
cd "$(dirname "$0")"
export PATH="$(realpath ../../sdk/android-16):$PATH"
mkdir -p build
bash speech.sh
manifest=AndroidManifest.xml
if [ "${1:-}" = test ]; then sed 's@</manifest>@<instrumentation android:name=".Check" android:targetPackage="dev.local.hotspot"/></manifest>@' AndroidManifest.xml > build/check.xml; manifest=build/check.xml; fi
rm -f build/res.zip; aapt2 compile --dir res -o build/res.zip
aapt2 link -I ../hotspot-bridge/android.jar --manifest "$manifest" -o build/app.apk build/res.zip
mkdir -p build/dev/local/{macros,watchrecorder}
find build/dev/local/{macros,watchrecorder} -name "*.class" -delete
javac --release 11 -cp ../hotspot-bridge/android.jar:build/speech/sherpa.jar:build/speech/kotlin.jar -d build *.java ../watch-recorder/{LocalLink,Mute}.java
d8 --lib ../hotspot-bridge/android.jar --min-api 36 --output build build/speech/{sherpa,kotlin}.jar build/dev/local/{macros,watchrecorder}/*.class
(cd build; jar uf app.apk classes.dex -C speech lib -C speech assets)
zipalign -f 4 build/app.apk build/aligned.apk
if ! test -f key.p12; then
 umask 077
 openssl rand -hex 20 > key.pass
 keytool -genkeypair -keystore key.p12 -storepass:file key.pass -alias local -keyalg RSA -validity 3650 -dname CN=TapMacros
fi
apksigner sign --ks key.p12 --ks-pass file:key.pass --out TapMacros.apk build/aligned.apk
apksigner verify TapMacros.apk
