#!/bin/bash
set -eu
cd "$(dirname "$0")/.."
classes=$(mktemp -d)
trap 'rm -rf "$classes"' EXIT
sdk=../hotspot-bridge/android.jar
javac --release 11 -cp "$sdk" -d "$classes" *.java ../watch-recorder/{LocalLink,Mute}.java tests/*.java
for test in PlaybackPositionTest WatchScriptTest MilesTest KeyCommandTest SpellerTest CrownTest WhatsAppTest PagesTest UnlockTest DialTest PhotoTest CodesTest PlaylistsTest; do
    java -cp "$classes:$sdk" "dev.local.macros.$test"
done
