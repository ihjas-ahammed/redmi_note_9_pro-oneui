#!/bin/bash
# Builds autopair.jar (dex inside) with the same SDK layout as hotspot-bridge/muse-bridge.
set -eu
cd "$(dirname "$0")"
export PATH="$(realpath ../../sdk/android-16):$PATH"
AJ=../hotspot-bridge/android.jar
mkdir -p build && rm -rf build/*
javac --release 11 -cp $AJ -d build AutoPair.java
d8 --lib $AJ --min-api 31 --output build/autopair.jar build/dev/local/autopair/*.class
cp build/autopair.jar autopair.jar && ls -la autopair.jar
