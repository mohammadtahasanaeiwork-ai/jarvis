#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$root"

native="test-native"
runtime="$native/sherpa-onnx-v2.0.1-linux-x64-jni"
models="$native/models/persian"
jar="$native/sherpa-onnx-native-lib-linux-x64-2.0.1.jar"
sample="$models/sample.wav"

mkdir -p "$runtime" "$models"

curl --fail --location --retry 3 --retry-all-errors \
  --connect-timeout 30 --max-time 900 \
  "https://github.com/k2-fsa/sherpa-onnx/releases/download/v2.0.1/sherpa-onnx-native-lib-linux-x64-2.0.1.jar" \
  -o "$jar"
printf '%s  %s\n' \
  "744330a68a7024d9412f029c23b06f847b8444787c94e5118e0fdaf1b4b2cb3f" "$jar" | sha256sum --check
unzip -q -o "$jar" -d "$runtime"

curl --fail --location --retry 3 --retry-all-errors \
  --connect-timeout 30 --max-time 900 \
  "https://huggingface.co/ramin-mahmoodi/persian-zipformer-asr/resolve/e3f55d6364899ec4d3d627d7416b8e0168b9cb5b/sample.wav" \
  -o "$sample"
printf '%s  %s\n' \
  "e4f83ec981187afc2bd5902d604dfa55c3692c4010a5de2232b15427ca697b97" "$sample" | sha256sum --check
test "$(stat -c '%s' "$sample")" = "775738"

lib="$runtime/sherpa-onnx/native/linux-x64"
test -s "$lib/libonnxruntime.so"
test -s "$lib/libsherpa-onnx-jni.so"
echo "Real Persian ASR fixtures are ready. Native libraries: $lib"
