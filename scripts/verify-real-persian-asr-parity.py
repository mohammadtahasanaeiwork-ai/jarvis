#!/usr/bin/env python3
"""Compare Jarvis Kotlin/JNI Persian ASR with the pinned Python sherpa reference."""
from pathlib import Path
import re
import sys
import unicodedata

import numpy as np
import sherpa_onnx
import soundfile as sf

from importlib.metadata import version

installed_version = version("sherpa-onnx")
if installed_version != "2.0.1":
    raise SystemExit(f"Expected sherpa-onnx 2.0.1, got {installed_version}")

ROOT = Path(__file__).resolve().parents[1]
MODEL_DIR = ROOT / "test-native" / "models" / "persian"
SAMPLE = MODEL_DIR / "sample.wav"
KOTLIN_SAMPLES = MODEL_DIR / "kotlin-decoded-samples.f32le"
KOTLIN_RESULT = MODEL_DIR / "kotlin-raw-result.txt"

required = [SAMPLE, KOTLIN_SAMPLES, KOTLIN_RESULT]
missing = [str(path) for path in required if not path.is_file()]
if missing:
    raise SystemExit("Missing Kotlin ASR parity inputs: " + ", ".join(missing))

samples, sample_rate = sf.read(SAMPLE, dtype="float32", always_2d=False)
if samples.ndim != 1:
    raise SystemExit(f"Expected mono fixture, got shape={samples.shape}")
if sample_rate != 16000:
    raise SystemExit(f"Expected 16000 Hz fixture, got {sample_rate}")

kotlin_samples = np.fromfile(KOTLIN_SAMPLES, dtype="<f4")
if kotlin_samples.shape != samples.shape:
    raise SystemExit(
        f"Waveform length mismatch: Kotlin={kotlin_samples.size}, soundfile={samples.size}"
    )
max_abs_error = float(np.max(np.abs(kotlin_samples - samples)))
print(f"PERSIAN_ASR_WAVEFORM_MAX_ABS_ERROR={max_abs_error:.10g}")
if max_abs_error > 1e-6:
    raise SystemExit("Kotlin WAV decoder differs from soundfile reference waveform")

recognizer = sherpa_onnx.OfflineRecognizer.from_transducer(
    encoder=str(MODEL_DIR / "encoder.int8.onnx"),
    decoder=str(MODEL_DIR / "decoder.int8.onnx"),
    joiner=str(MODEL_DIR / "joiner.int8.onnx"),
    tokens=str(MODEL_DIR / "tokens.txt"),
    num_threads=4,
    sample_rate=16000,
    feature_dim=80,
    decoding_method="modified_beam_search",
    max_active_paths=4,
)
stream = recognizer.create_stream()
stream.accept_waveform(sample_rate, samples)
recognizer.decode_stream(stream)
python_raw = stream.result.text
kotlin_raw = KOTLIN_RESULT.read_text(encoding="utf-8").strip()
print(f"PERSIAN_ASR_PYTHON_RAW_RESULT={python_raw}")
print(f"PERSIAN_ASR_KOTLIN_RAW_RESULT={kotlin_raw}")

def canonical(text: str) -> str:
    text = unicodedata.normalize("NFC", text).replace("ي", "ی").replace("ك", "ک")
    text = text.replace("\u200c", "")
    return re.sub(r"\s+", " ", text).strip()

if canonical(python_raw) != canonical(kotlin_raw):
    print("ERROR: Kotlin/JNI and Python sherpa outputs differ for the same model and waveform.", file=sys.stderr)
    raise SystemExit(2)

expected = ("شکلات", "بلژیکی", "آبمیوه", "گران")
missing_expected = [word for word in expected if word not in python_raw]
if missing_expected:
    print("ERROR: Python reference did not match the model-card sample transcript; missing " +
          ", ".join(missing_expected), file=sys.stderr)
    raise SystemExit(3)

print("PERSIAN_ASR_PARITY=PASS")
