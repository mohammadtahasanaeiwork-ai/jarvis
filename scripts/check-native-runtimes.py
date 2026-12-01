#!/usr/bin/env python3
"""Verify the cached or freshly built llama-server binaries and their provenance."""
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
LOCK = ROOT / "scripts/native-runtime.lock"
SCRIPT = ROOT / "scripts/build-llama-android.sh"
MANIFEST = ROOT / "build/native-runtime-manifest.json"
EXPECTED = {
    "arm64-v8a": (2, 183, "ELF64", "AArch64"),
    "armeabi-v7a": (1, 40, "ELF32", "ARM"),
    "x86_64": (2, 62, "ELF64", "Advanced Micro Devices X86-64"),
}
ALLOWED_NEEDED = {"libc.so", "libm.so", "libdl.so"}

def fail(message):
    print(f"::error::{message}", file=sys.stderr)
    raise SystemExit(1)

def digest(path):
    h = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()

def lock_values():
    result = {}
    for line in LOCK.read_text().splitlines():
        line = line.strip()
        if line and not line.startswith("#"):
            key, value = line.split("=", 1)
            result[key] = value.strip()
    return result

def main():
    if not MANIFEST.is_file():
        fail(f"Native provenance manifest is missing: {MANIFEST}")
    values = lock_values()
    manifest = json.loads(MANIFEST.read_text())
    expected_abis = values["ABIS"].split(",")
    if manifest.get("schema") != int(values["NATIVE_CACHE_SCHEMA"]):
        fail("Native cache schema does not match native-runtime.lock")
    if manifest.get("source_commit") != values["LLAMA_CPP_COMMIT"]:
        fail("Cached llama.cpp source commit does not match the pinned commit")
    if manifest.get("lock_sha256") != digest(LOCK):
        fail("Native build lock changed since this runtime was built")
    if manifest.get("build_script_sha256") != digest(SCRIPT):
        fail("Native build script changed since this runtime was built")
    if manifest.get("ndk_version") != values["ANDROID_NDK_VERSION"]:
        fail("Native runtime was built with a different NDK version")
    if manifest.get("cmake_version") != values["CMAKE_VERSION"]:
        fail("Native runtime was built with a different CMake version")
    ndk = Path(os.environ.get("ANDROID_NDK_HOME", Path(os.environ.get("ANDROID_HOME", "")) / "ndk" / values["ANDROID_NDK_VERSION"]))
    ndk_properties = ndk / "source.properties"
    if not ndk_properties.is_file():
        fail(f"Pinned NDK is missing: {ndk_properties}")
    ndk_match = re.search(r"^Pkg.Revision\s*=\s*(.+)$", ndk_properties.read_text(), re.M)
    if not ndk_match or ndk_match.group(1).strip() != values["ANDROID_NDK_VERSION"]:
        fail("Installed Android NDK version does not match native-runtime.lock")
    cmake = os.environ.get("CMAKE_EXECUTABLE", str(Path(os.environ.get("ANDROID_HOME", "")) / "cmake" / values["CMAKE_VERSION"] / "bin/cmake"))
    if not Path(cmake).is_file():
        fail(f"Pinned CMake executable is missing: {cmake}")
    actual_cmake = subprocess.check_output([cmake, "--version"], text=True).splitlines()[0].split()[-1]
    if actual_cmake != values["CMAKE_VERSION"]:
        fail(f"Installed CMake version mismatch: expected {values['CMAKE_VERSION']}, found {actual_cmake}")
    if manifest.get("android_api") != int(values["ANDROID_API"]):
        fail("Native runtime Android API level mismatch")
    if manifest.get("abis") != expected_abis:
        fail(f"Native runtime ABI list mismatch: {manifest.get('abis')}")

    ndk = Path(os.environ.get("ANDROID_NDK_HOME", Path(os.environ.get("ANDROID_HOME", "")) / "ndk" / values["ANDROID_NDK_VERSION"]))
    readelf = os.environ.get("LLVM_READELF") or str(ndk / "toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-readelf")
    if not Path(readelf).is_file():
        readelf = shutil.which("readelf") or ""
    if not readelf:
        fail("Neither NDK llvm-readelf nor readelf is available for ELF validation")

    for abi in expected_abis:
        spec = manifest.get("libraries", {}).get(abi)
        if not spec:
            fail(f"Manifest has no runtime entry for {abi}")
        path = ROOT / spec["path"]
        if not path.is_file():
            fail(f"Native runtime missing for {abi}: {path}")
        size = path.stat().st_size
        if size < 1_000_000:
            fail(f"Native runtime is unexpectedly small for {abi}: {size} bytes")
        if not os.access(path, os.X_OK):
            fail(f"Native runtime is not executable for {abi}")
        actual_sha = digest(path)
        if actual_sha != spec.get("sha256"):
            fail(f"Native runtime SHA-256 mismatch for {abi}")
        header = subprocess.check_output([readelf, "-h", str(path)], text=True, errors="replace")
        cls = re.search(r"Class:\s+(\S+)", header)
        typ = re.search(r"Type:\s+(.+)", header)
        machine = re.search(r"Machine:\s+(.+)", header)
        elf_class, elf_machine, class_name, machine_name = EXPECTED[abi]
        if not cls or cls.group(1) != class_name or not machine or machine.group(1).strip() != machine_name:
            fail(f"ELF architecture mismatch for {abi}: {cls.group(1) if cls else '?'} / {machine.group(1).strip() if machine else '?'}")
        if not typ or not typ.group(1).startswith("DYN"):
            fail(f"Runtime for {abi} is not a position-independent executable (ELF DYN)")
        dynamic = subprocess.check_output([readelf, "-d", str(path)], text=True, errors="replace")
        needed = set(re.findall(r"Shared library: \[(.+?)\]", dynamic))
        unexpected = needed - ALLOWED_NEEDED
        if unexpected:
            fail(f"Unexpected non-system dynamic dependencies for {abi}: {sorted(unexpected)}")
        print(f"VALID {abi}: {size:,} bytes, SHA-256 {actual_sha}, NEEDED={','.join(sorted(needed))}")

    print("Native runtime provenance and all three ELF binaries verified.")

if __name__ == "__main__":
    main()
