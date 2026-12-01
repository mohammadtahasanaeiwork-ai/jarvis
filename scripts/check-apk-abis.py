"""Check ABI coverage and verify the exact llama-server binaries embedded in each APK."""
import hashlib
import json
import sys
from pathlib import Path
from zipfile import ZipFile

ARCH = {"armeabi-v7a": (1, 40), "arm64-v8a": (2, 183), "x86_64": (2, 62)}
variant = sys.argv[1]
directory = Path("app/build/outputs/apk") / variant
manifest_path = Path("build/native-runtime-manifest.json")
if not manifest_path.is_file():
    sys.exit("Native runtime provenance manifest is missing; build/validate native runtimes first.")
manifest = json.loads(manifest_path.read_text())

required = [
    "libllama_server.so",
    "libsherpa-onnx-jni.so",
    "libsherpa-onnx-c-api.so",
    "libsherpa-onnx-cxx-api.so",
    "libonnxruntime.so",
    "libonnxruntime4j_jni.so",
]
for name in [*ARCH, "universal"]:
    apk = directory / f"app-{name}-{variant}.apk"
    expected = set(ARCH) if name == "universal" else {name}
    with ZipFile(apk) as package:
        libraries = [p for p in package.namelist() if p.startswith("lib/") and p.endswith(".so")]
        packaged = {p.split("/")[1] for p in libraries}
        if packaged != expected:
            sys.exit(f"{apk}: expected {expected}, found {packaged}")
        for abi in expected:
            for library in required:
                member = f"lib/{abi}/{library}"
                try:
                    with package.open(member) as binary:
                        header = binary.read(20)
                        if library == "libllama_server.so":
                            h = hashlib.sha256()
                            h.update(header)
                            for chunk in iter(lambda: binary.read(1024 * 1024), b""):
                                h.update(chunk)
                            expected_sha = manifest["libraries"][abi]["sha256"]
                            if h.hexdigest() != expected_sha:
                                sys.exit(f"{apk}: packaged {abi}/{library} differs from validated build output")
                except KeyError:
                    sys.exit(f"{apk}: missing required native library {member}")
                if header[:4] != b"\x7fELF" or (header[4], int.from_bytes(header[18:20], "little")) != ARCH[abi]:
                    sys.exit(f"{apk}: incorrect ELF architecture for {abi}/{library}")
    print(f"{apk.name}: {', '.join(sorted(packaged))}; llama-server matches validated build")
