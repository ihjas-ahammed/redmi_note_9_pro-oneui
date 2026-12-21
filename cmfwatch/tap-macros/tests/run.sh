#!/bin/bash
set -eu
cd "$(dirname "$0")/.."
classes=$(mktemp -d)
trap 'rm -rf "$classes"' EXIT
bash speech.sh compile
sdk=../hotspot-bridge/android.jar:build/speech/sherpa.jar:build/speech/kotlin.jar
javac --release 11 -cp "$sdk" -d "$classes" *.java ../watch-recorder/{LocalLink,Mute}.java tests/*.java
for test in PlaybackPositionTest WatchScriptTest MilesTest KeyCommandTest; do
    java -cp "$classes:$sdk" "dev.local.macros.$test"
done
