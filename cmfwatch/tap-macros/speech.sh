#!/bin/bash
# Pinned English streaming model and Arm64 runtime. Cached under ignored build/.
set -eu
cd "$(dirname "$0")"
mkdir -p build/speech
cd build/speech
fetch() {
    if ! test -s "$1"; then
        curl -fsSL --retry 3 "$3" -o "$1.part"
        mv "$1.part" "$1"
    fi
    printf '%s  %s\n' "$2" "$1" | sha256sum --check --quiet
}
release=https://github.com/k2-fsa/sherpa-onnx/releases/download
model=sherpa-onnx-streaming-zipformer-en-20M-2023-02-17
fetch sherpa.aar 5a629a899888cb2760e245d9d5340858b15591aee7fa13644cf57199ff2829b9 "$release/v1.12.14/sherpa-onnx-1.12.14.aar"
fetch kotlin.jar 1bcc74e8ce84e2c25eaafde10f1248349cce3062b6e36978cbeec610db1e930a https://repo.maven.apache.org/maven2/org/jetbrains/kotlin/kotlin-stdlib/2.1.20/kotlin-stdlib-2.1.20.jar
unzip -p sherpa.aar classes.jar > sherpa.jar
if [ "${1:-}" = compile ]; then exit 0; fi
fetch speech.tar.bz2 9c559283e8498d3fe95913c79ca1cb454bb26281ac2b102b41306c7d752765d9 "$release/asr-models/$model.tar.bz2"
mkdir -p lib/arm64-v8a assets
unzip -joq sherpa.aar jni/arm64-v8a/{libonnxruntime,libsherpa-onnx-jni}.so -d lib/arm64-v8a
if ! test -f "$model/joiner-epoch-99-avg-1.int8.onnx"; then
    tar -xjf speech.tar.bz2 "$model"/{tokens.txt,{encoder,decoder,joiner}-epoch-99-avg-1.int8.onnx}
fi
for part in encoder decoder joiner; do
    cp "$model/$part-epoch-99-avg-1.int8.onnx" "assets/$part.onnx"
done
cp "$model/tokens.txt" assets/
