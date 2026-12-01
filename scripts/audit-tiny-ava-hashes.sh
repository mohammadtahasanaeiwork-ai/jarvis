#!/usr/bin/env bash
set -euo pipefail

repo="mallahyari/tiny-ava"
revision="e980a0c3e777c5a05566f32d86349985beef2255"
output="build/reports/tiny-ava-hashes.txt"
work="build/tiny-ava-hash-audit"
mkdir -p "$(dirname "$output")" "$work"
: > "$output"

# file | upstream path | expected byte length | pinned Git blob SHA-1
while IFS='|' read -r file path expected_size expected_git_sha; do
  [[ -n "$file" ]] || continue
  url="https://raw.githubusercontent.com/$repo/$revision/$path"
  destination="$work/$file"

  echo "Downloading $file from immutable revision $revision"
  curl --fail --location --retry 3 --retry-all-errors \
    --connect-timeout 30 --max-time 900 "$url" -o "$destination"

  actual_size="$(stat -c '%s' "$destination")"
  if [[ "$actual_size" != "$expected_size" ]]; then
    echo "::error::$file size mismatch: expected $expected_size, got $actual_size"
    exit 1
  fi

  actual_git_sha="$(git hash-object "$destination")"
  if [[ "$actual_git_sha" != "$expected_git_sha" ]]; then
    echo "::error::$file Git blob SHA-1 mismatch: expected $expected_git_sha, got $actual_git_sha"
    exit 1
  fi

  actual_sha256="$(sha256sum "$destination" | awk '{print $1}')"
  printf '%s\t%s\t%s\t%s\n' "$file" "$actual_size" "$actual_sha256" "$actual_git_sha" | tee -a "$output"
done <<'ASSETS'
g2p_encoder.onnx|android-app/app/src/main/assets/models/g2p_encoder.onnx|3459754|4552ee4941dd67ff3e4adb26e5c47787cd947b21
g2p_decoder.onnx|android-app/app/src/main/assets/models/g2p_decoder.onnx|5305604|29d7ef2f6c8ca944d9ad655625e1d194a3b757a2
tiny-ava-v2.onnx|android-app/app/src/main/assets/models/tiny-ava-v2.onnx|36034045|ae801508cd75ae8dae44c186a0c5c0af0f394e77
ASSETS

echo "Tiny-Ava SHA-256 audit completed; every download matched its pinned size and Git blob identity."
