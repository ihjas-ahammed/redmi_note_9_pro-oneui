#!/bin/bash
set -eu
cd "$(dirname "$0")/.."
classes=$(mktemp -d)
trap 'rm -rf "$classes"' EXIT
sdk=../hotspot-bridge/android.jar
json=build/json.jar # Android's own is only a stub here
mkdir -p build
test -f $json || curl -sSfLo $json https://repo1.maven.org/maven2/org/json/json/20240303/json-20240303.jar
echo "3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed  $json" | sha256sum -c --quiet
javac --release 11 -cp "$sdk" -d "$classes" $(ls *.java | grep -vxE "(WatchLink|LinkClient).java") miles-api/*.java ../watch-recorder/{LocalLink,Mute}.java tests/*.java
for test in PlaybackPositionTest WatchScriptTest MilesTest KeyCommandTest SpellerTest KeypadTest CrownTest WhatsAppTest ClaudeTest PagesTest UnlockTest DialTest PhotoTest CodesTest PlaylistsTest MilesMenuTest WaterTest SpeakerTest; do
    java -cp "$classes:$json:$sdk" "dev.local.macros.$test"
done
