#!/usr/bin/env bash
# Build the embedded llama-server executable for every APK ABI.
# The pinned toolchain and upstream source revision live in native-runtime.lock.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
source "$ROOT/scripts/native-runtime.lock"
WORK="${LLAMA_WORK_DIR:-$ROOT/build/llama-android}"
ANDROID_HOME="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
NDK="${ANDROID_NDK_HOME:-$ANDROID_HOME/ndk/$ANDROID_NDK_VERSION}"
CMAKE="${CMAKE_EXECUTABLE:-$ANDROID_HOME/cmake/$CMAKE_VERSION/bin/cmake}"

if [[ "${NATIVE_CLEAN_BUILD:-false}" == "true" ]]; then
  rm -rf "$WORK" "$ROOT/build/native-runtime-manifest.json"
  for abi in ${ABIS//,/ }; do rm -f "$ROOT/app/src/main/jniLibs/$abi/libllama_server.so"; done
fi

if [[ ! -f "$NDK/source.properties" || ! -f "$NDK/build/cmake/android.toolchain.cmake" ]]; then
  echo "Pinned Android NDK $ANDROID_NDK_VERSION not found at $NDK" >&2
  exit 2
fi
actual_ndk="$(sed -n 's/^Pkg.Revision[[:space:]]*=[[:space:]]*//p' "$NDK/source.properties" | head -n1)"
if [[ "$actual_ndk" != "$ANDROID_NDK_VERSION" ]]; then
  echo "NDK mismatch: expected $ANDROID_NDK_VERSION, found $actual_ndk" >&2
  exit 2
fi
if [[ ! -x "$CMAKE" ]]; then
  echo "Pinned CMake $CMAKE_VERSION not found at $CMAKE" >&2
  exit 2
fi
actual_cmake="$("$CMAKE" --version | head -n1 | awk '{print $3}')"
if [[ "$actual_cmake" != "$CMAKE_VERSION" ]]; then
  echo "CMake mismatch: expected $CMAKE_VERSION, found $actual_cmake" >&2
  exit 2
fi

mkdir -p "$WORK" "$ROOT/build"
if [[ ! -d "$WORK/llama.cpp/.git" ]]; then
  git clone --filter=blob:none --no-checkout https://github.com/ggml-org/llama.cpp.git "$WORK/llama.cpp"
fi
git -C "$WORK/llama.cpp" fetch --depth 1 origin "$LLAMA_CPP_COMMIT"
git -C "$WORK/llama.cpp" checkout --detach FETCH_HEAD
actual_source="$(git -C "$WORK/llama.cpp" rev-parse HEAD)"
if [[ "$actual_source" != "$LLAMA_CPP_COMMIT" ]]; then
  echo "llama.cpp source mismatch: expected $LLAMA_CPP_COMMIT, found $actual_source" >&2
  exit 2
fi

build_abi() (
  set -euo pipefail
  local abi="$1" build="$WORK/build-$1"
  local out="$ROOT/app/src/main/jniLibs/$abi/libllama_server.so"
  local flags=()
  case "$abi" in
    arm64-v8a) flags+=("-DGGML_CPU_ARM_ARCH=$LLAMA_ARM_ARCH") ;;
    armeabi-v7a) ;;
    x86_64) flags+=(-DGGML_AVX=OFF -DGGML_AVX2=OFF -DGGML_BMI2=OFF -DGGML_FMA=OFF -DGGML_F16C=OFF) ;;
    *) echo "Unsupported ABI: $abi" >&2; exit 2 ;;
  esac
  rm -rf "$build"
  "$CMAKE" -S "$WORK/llama.cpp" -B "$build" \
    -DCMAKE_TOOLCHAIN_FILE="$NDK/build/cmake/android.toolchain.cmake" \
    -DANDROID_ABI="$abi" -DANDROID_PLATFORM="android-$ANDROID_API" \
    -DANDROID_STL=c++_static -DCMAKE_BUILD_TYPE=Release \
    -DCMAKE_EXE_LINKER_FLAGS_RELEASE=-s -DBUILD_SHARED_LIBS=OFF \
    -DGGML_NATIVE=OFF -DGGML_OPENMP=OFF -DGGML_LLAMAFILE=OFF "${flags[@]}" \
    -DLLAMA_OPENSSL=OFF -DLLAMA_BUILD_TESTS=OFF -DLLAMA_BUILD_EXAMPLES=OFF \
    -DLLAMA_BUILD_UI=OFF -DLLAMA_USE_PREBUILT_UI=OFF -DLLAMA_BUILD_APP=OFF
  "$CMAKE" --build "$build" --target llama-server --parallel "${CMAKE_BUILD_PARALLEL_LEVEL:-$(nproc)}"
  install -Dm755 "$build/bin/llama-server" "$out"
  echo "Built $abi: $(stat -c '%s bytes' "$out")"
)

for abi in ${ABIS//,/ }; do build_abi "$abi"; done

python3 - "$ROOT" <<'PY'
import hashlib, json, os, re, subprocess, sys
from pathlib import Path
root = Path(sys.argv[1])
def sha(path): return hashlib.sha256(path.read_bytes()).hexdigest()
def lock_values(path):
    values = {}
    for line in path.read_text().splitlines():
        line = line.strip()
        if line and not line.startswith("#"):
            key, value = line.split("=", 1)
            values[key] = value.strip()
    return values
lock_path = root / "scripts/native-runtime.lock"
script_path = root / "scripts/build-llama-android.sh"
values = lock_values(lock_path)
ndk = Path(os.environ.get("ANDROID_NDK_HOME", Path(os.environ.get("ANDROID_HOME", "")) / "ndk" / values["ANDROID_NDK_VERSION"]))
ndk_props = (ndk / "source.properties").read_text()
ndk_version = re.search(r"^Pkg.Revision\s*=\s*(.+)$", ndk_props, re.M).group(1).strip()
cmake = os.environ.get("CMAKE_EXECUTABLE", str(Path(os.environ["ANDROID_HOME"]) / "cmake" / values["CMAKE_VERSION"] / "bin/cmake"))
cmake_version = subprocess.check_output([cmake, "--version"], text=True).splitlines()[0].split()[-1]
abis = values["ABIS"].split(",")
libraries = {}
for abi in abis:
    path = root / "app/src/main/jniLibs" / abi / "libllama_server.so"
    libraries[abi] = {"path": str(path.relative_to(root)), "size": path.stat().st_size, "sha256": sha(path)}
manifest = {
    "schema": int(values["NATIVE_CACHE_SCHEMA"]),
    "upstream": "https://github.com/ggml-org/llama.cpp",
    "source_commit": values["LLAMA_CPP_COMMIT"],
    "lock_sha256": sha(lock_path),
    "build_script_sha256": sha(script_path),
    "ndk_version": ndk_version,
    "cmake_version": cmake_version,
    "android_api": int(values["ANDROID_API"]),
    "abis": abis,
    "arm64_cpu_arch": values["LLAMA_ARM_ARCH"],
    "libraries": libraries,
}
out = root / "build/native-runtime-manifest.json"
out.parent.mkdir(parents=True, exist_ok=True)
out.write_text(json.dumps(manifest, indent=2) + "\n")
print(f"Wrote provenance manifest: {out}")
PY
