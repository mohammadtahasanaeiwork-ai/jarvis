# Persian Speech Engine — Architecture Decision

Status: implementation started; model integration is gated on reproducible validation.
Date: 2026-12-01
Canonical branch: `persian-support`

## Product decisions

- Voice character: **Natural** — conversational Persian pronunciation and prosody, not robotic system fallback.
- Runtime architecture: **Hybrid** — bundled app runtime with downloadable on-device models as the default private/offline path; cloud speech services may be used when online mode is selected or the local engine is unavailable. Cloud failure must fall back locally when a compatible local model is installed.
- Models are downloaded into app-private storage, verified before activation, loaded on demand, and unloaded under memory pressure. Do not inflate the base APK with large model weights.
- A missing Persian voice must never silently route Persian text to an English/default Android voice.

## Evaluated model candidates

### TTS primary candidate: Geode Ava-82M Persian (sherpa-onnx Kokoro export)

Repository: https://huggingface.co/Maximilian228/Geode-TTS-fa
License reported by model card: Apache-2.0 for the voice; lexicon is separately MIT-licensed.
Assets: INT8 ONNX model (~114 MB), voice table, Kokoro tokens, and a 120,003-entry Persian lexicon.
Runtime fit: reuses the existing sherpa-onnx Kokoro runtime already included in Jarvis.
Critical integration requirement: Persian text must pass through the documented Geode Persian front-end (normalization, lexicon, affix/letter rules, ezafe handling and IPA tokenization). Passing raw Persian text to the Kokoro phoneme model is not a valid integration.
Reported reference-device result: 391 MB memory and RTF 1.80 on Redmi Note 9 Pro with two threads for INT8. This is a model-card result, not a Jarvis/Poco benchmark.
Decision: primary engineering candidate because it fits the existing native runtime and has a dedicated Persian lexicon/front-end. It is not yet approved for production until the front-end, pronunciation vectors, Android inference and licensing notices are integrated and tested.

### TTS lightweight comparison: tiny-ava v2

Repository: https://huggingface.co/mehdi-hf/tiny-ava
License reported: CC-BY-4.0 (attribution required).
Assets: 34.4 MB ONNX, bilingual Persian/English, multiple voice IDs. The model card reports high CPU throughput and provides Persian sample sentences and held-out metrics.
Trade-off: it uses the tiny-voca architecture and a separate Persian G2P front-end; it is not a drop-in sherpa Kokoro model.
Decision: keep as a benchmark/fallback candidate. Compare perceived naturalness, pronunciation, startup time, memory and Android integration against Geode Ava before replacing the primary candidate.

### ASR primary candidate: Persian Zipformer-Transducer INT8

Repository: https://huggingface.co/ramin-mahmoodi/persian-zipformer-asr
License reported: Apache-2.0.
Assets: encoder INT8 (~114 MB), decoder INT8 (~1.74 MB), joiner INT8 (~0.4 MB), tokens and BPE vocabulary.
Runtime fit: standard sherpa-onnx OfflineRecognizer transducer model; Android Kotlin API supports OfflineRecognizer and transducer configuration.
Reported model-card evaluation: WER 18.75% on Common Voice 17.0 and 25.73% on FLEURS fa_ir; 5.30% on a studio-reading corpus. Results are author-reported and vary substantially by domain.
Important limitation: this is offline/utterance-level recognition, not a streaming recognizer. Jarvis must capture a bounded utterance, detect end-of-speech, resample to 16 kHz mono, decode off the audio thread, then return the transcript. Do not pretend it is streaming by attaching it to the existing English OnlineRecognizer path.
Decision: primary integration candidate, subject to independent sample validation and real-device latency/accuracy tests. Preserve the existing wake-word engine separately.

### ASR comparison: Shenava

- Shenava Rizeh and Koochik provide Persian sherpa-onnx exports, including small CTC models.
- The tiny Rizeh-Pizeh card reports WER around 24.5%; the 32M Rizeh card uses cautious "near-perfect" language without a directly comparable published benchmark in the surfaced card.
- These are candidates for a controlled benchmark, not automatic replacements for the Zipformer choice.

## Hybrid routing contract

1. **Offline mode:** use the local Persian ASR and local Persian TTS only. If either is missing or fails, show a clear status and offer model download; do not silently use a non-Persian voice.
2. **Online/Hybrid mode:** prefer the local Persian path for privacy and low-latency/common commands. Use the configured cloud provider when policy/settings require it or local inference cannot handle the request. Cloud TTS failure falls back to local Persian TTS when available.
3. ASR routing must be explicit and observable: local model status, Android/system recognizer status, and cloud recognizer status are separate. Do not label Android SpeechRecognizer as guaranteed offline.
4. The LLM route remains independent of speech route: local Qwen or configured cloud LLM may receive the transcript. Speech models must not change provider/model authority or phone-action approval rules.

## Integration plan

- [ ] Repair the existing compile failure in Persian date handling before adding more source changes.
- [ ] Pin exact model revisions and obtain per-file SHA-256 values; never download mutable `main` assets without verification.
- [ ] Implement a model manifest/downloader with progress, cancellation, free-space checks, checksum verification, staging install and rollback.
- [ ] Implement Geode Persian text front-end and run its published test vectors before loading the voice.
- [ ] Add a Persian TTS backend behind the existing `VoiceEngine`/speaker boundary; preserve interrupt, chunking, audio focus and memory-pressure behaviour.
- [ ] Add a bounded-utterance Persian OfflineRecognizer path with VAD/endpointer, 16 kHz resampling, background decoding and transcript post-processing.
- [ ] Keep English wake-word detection independent from Persian command transcription; do not replace wake assets with a Persian ASR model.
- [ ] Add unit tests for normalization, lexicon/G2P vectors, model integrity, cancellation, end-of-speech and routing.
- [ ] Run CI, then benchmark on Poco X5 Pro: cold start, RTF, peak RAM, first-audio latency, recognition WER/CER on conversational speech, thermal/battery impact.
- [ ] Retain attribution and all upstream LICENSE/NOTICE/CITATION files in the app's About/Open Source Notices screen.

## Non-negotiable acceptance criteria

- Persian input and spoken Persian output work end-to-end without requiring an installed Android Persian TTS voice.
- Airplane-mode test succeeds after models have been downloaded.
- Online mode can use cloud services, but a cloud failure does not cause English speech for Persian text.
- The engine never claims offline readiness until required model files pass integrity checks and load successfully.
- No model quality or speed claim is considered verified until tested on the target phone.
