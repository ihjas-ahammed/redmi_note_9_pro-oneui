#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
sdk=$(realpath ../../../sdk/android-16)
android=$(realpath ../../hotspot-bridge/android.jar)
out=$(realpath -m "${1:-../../out/callui}")
mkdir -p "$out"/{libs,stubs,gate,tools,dex}
fetch() {
    local file="$out/libs/${1##*/}.jar"
    if [[ ! -s "$file" ]]; then
        curl -fsSL "https://repo.maven.apache.org/maven2/$1.jar" -o "$file"
    fi
    echo "$2  $file" | sha256sum -c -
}
fetch org/smali/dexlib2/2.5.2/dexlib2-2.5.2 5a5c8982d8bd7d6e3bb1a0713049e3c78b719ec32b20f6b619885cec30a0dd61
fetch com/google/guava/guava/27.1-android/guava-27.1-android 686404f2d1d4d221911f96bd627ff60dac2226a5dfa6fb8ba517073eb97ec0ef
fetch com/google/code/findbugs/jsr305/3.0.2/jsr305-3.0.2 766ad2a0783f2687962c8ad74ceecc38a28b9f72a2d085ee438b7813e928d0c7
echo "19b1c9aca978d6346ef014b6e99c49afe88ee4f8e0d56491d25f419a6aa32f5e  $out/incall.apk" | sha256sum -c -
unzip -p "$out/incall.apk" classes2.dex > "$out/classes2.dex"
javac --release 11 -cp "$android" -d "$out/stubs" tools/InCallServiceImpl.java
javac --release 11 -cp "$android:$out/stubs" -d "$out/gate" gate/*.java
"$sdk/d8" --min-api 36 --lib "$android" --classpath "$out/stubs" --output "$out/dex" "$out"/gate/dev/local/callui/*.class
javac --release 11 -cp "$out/libs/*" -d "$out/tools" tools/Build.java
java -cp "$out/tools:$out/libs/*" Build "$out/classes2.dex" "$out/dex/classes.dex" "$out/ui.dex"
"$sdk/dexdump" -d "$out/ui.dex" | awk '/\|\[[0-9a-f]+\]/ {w=($0 ~ / com.android.incallui.InCallServiceImpl.onCall(Added|Removed):/)} w&&/\|/ {print substr($0,48)}'
python3 tools/Package.py "$out"
"$sdk/zipalign" -f -P 16 4 "$out/unsigned.apk" "$out/preview.apk"
"$sdk/zipalign" -c -P 16 4 "$out/preview.apk"
mkdir -p "$out/verify"
javac --release 11 -cp "$android" -d "$out/tools" tools/Verify.java
"$sdk/d8" --min-api 36 --lib "$android" --output "$out/verify" "$out/tools/Verify.class"
