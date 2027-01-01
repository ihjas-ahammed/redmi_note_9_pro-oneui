#!/bin/bash
set -eu
cd "$(dirname "$0")"
export PATH="$(realpath ../../sdk/android-16):$PATH"
mkdir -p build
manifest=AndroidManifest.xml
if [ "${1:-}" = test ]; then sed 's@</manifest>@<instrumentation android:name=".Check" android:targetPackage="dev.local.hotspot"/></manifest>@' AndroidManifest.xml > build/check.xml; manifest=build/check.xml; fi
rm -f build/res.zip; aapt2 compile --dir res -o build/res.zip
aapt2 link -I ../hotspot-bridge/android.jar --manifest "$manifest" -o build/app.apk build/res.zip
mkdir -p build/dev/local/{macros,watchrecorder}
find build/dev/local/{macros,watchrecorder} -name "*.class" -delete
# WatchLink, LinkClient and native/ were for reCMF and go with it.
javac --release 11 -cp ../hotspot-bridge/android.jar -d build $(ls *.java | grep -vxE "(WatchLink|LinkClient).java") miles-api/*.java ../watch-recorder/{LocalLink,Mute}.java
d8 --lib ../hotspot-bridge/android.jar --min-api 36 --output build build/dev/local/{macros,watchrecorder}/*.class build/ai/meta/miles/api/*.class
(cd build; jar uf app.apk classes.dex)
zipalign -f 4 build/app.apk build/aligned.apk
if ! test -f key.p12; then
 umask 077
 openssl rand -hex 20 > key.pass
 keytool -genkeypair -keystore key.p12 -storepass:file key.pass -alias local -keyalg RSA -validity 3650 -dname CN=TapMacros
fi
apksigner sign --ks key.p12 --ks-pass file:key.pass --out TapMacros.apk build/aligned.apk
apksigner verify TapMacros.apk
