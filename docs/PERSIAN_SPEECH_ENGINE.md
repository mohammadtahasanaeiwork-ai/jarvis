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


## 2026-12-01 — immutable model assets and runtime compatibility gate

### Candidate asset revisions

The following revisions are immutable source pins discovered from the model file pages. Do not replace them with mutable `main` URLs in the downloader.

**Persian TTS — Geode Ava-82M**

- Repository: `Maximilian228/Geode-TTS-fa`
- Asset revision: `b4c30e3d44ecd6e592c8b3c82290fd1d31a69578`
- `model.int8.onnx`: 114 MB; SHA-256 `42421a4ce99b96573f4c3f9b8b991d29b3318da60877b9331c4d80d181d211d0`
- `voices.bin`: 522 kB; SHA-256 `ff1f46a1b19e1b285289265d774d300e1d87e3e20d43387206fcec512ec70418`
- `tokens.txt`: 687 bytes; SHA-256 still to be computed from the pinned revision.
- `lexicon.txt`: 2.56 MB; SHA-256 still to be computed from the pinned revision.
- Preserve upstream `LICENSE`, `LICENSE-lexicon.txt`, `NOTICE.md` and `CITATIONS.md`; voice and lexicon have distinct license notices.
- Model card says this export targets sherpa-onnx 2.0.1. It requires the Persian front-end (normalization, lexicon, affix/letter rules and ezafe handling); raw Persian text is not a valid substitute.

**Persian ASR — Zipformer Transducer INT8**

- Repository: `ramin-mahmoodi/persian-zipformer-asr`
- Immutable model-file revision: `e3f55d6364899ec4d3d627d7416b8e0168b9cb5b`
- `encoder.int8.onnx`: 114 MB; SHA-256 `08735923618e196bd093b369f6843c8a390a6113a391e7b7095115582fd2cd27`
- `decoder.int8.onnx`: 1.74 MB; SHA-256 `9d4ad2da0335d86d8638ff026e6b37247d97df940af6ad40bba671af5fd4aa9d`
- `joiner.int8.onnx`: 399 kB; SHA-256 `a2a4a30585dc53e46afafd03690181107a610f67ff0e29cab460ec16df5cc00b`
- `tokens.txt`: 12,959 bytes; SHA-256 `435f9e09a290c764670044e54c2450670fc2eab50176cd912734fa6f92ab166f` (verified against the pinned Git blob identity).
- The model card's newer post-processing update is separate from the pinned model-weight revision. Do not silently mix files from different revisions.
- This is an utterance-level OfflineRecognizer model, not a streaming recognizer. Use bounded audio capture and background decoding; retain the existing English wake-word model separately.

### sherpa-onnx compatibility gate

- Jarvis currently pins sherpa-onnx Android AAR **1.13.8**, SHA-256 `633c24321e06b1fe79feafa03ea16cbc0f8a286641e2da3559bac91bdb13bd96`.
- The Geode Ava model card identifies sherpa-onnx **2.0.1** as its export target.
- Current upstream Kotlin TTS sources expose pre-tokenized `GenerationConfig.tokens` and `generateWithConfigAndCallback`; however, the exact Kotlin API in Jarvis's pinned 1.13.8 AAR has not yet been verified against the tagged 1.13.8 source. Do not assume that the current upstream API exists in the pinned binary.
- Before implementing the Ava frontend/backend, verify the exact `Tts.kt` and `OfflineRecognizer.kt` at the sherpa-onnx 1.13.8 tag. If pre-tokenized TTS input is absent, evaluate a controlled AAR upgrade to 2.0.1, including its exact checksum, native ABI packaging, JNI compatibility and all existing speech regression tests. Do not upgrade the dependency based only on the model card.
- A downloader manifest is **not ready** until SHA-256 values are recorded for every required asset, including the small text files. The hashes above are partial verification, not permission to activate a model.

### Integration boundary

- Persian TTS must transform text into validated phoneme/token sequences before calling sherpa. Keep the existing chunked playback, interruption, callback, audio-focus and unload lifecycle.
- Persian ASR must collect a bounded utterance from the existing microphone path, perform the 16 kHz mono conversion if required, and decode on a worker thread. Never run offline decoding on the AudioRecord thread.
- Preserve explicit Offline privacy: no Android platform recognizer or cloud route may be used as an invisible fallback.
- Do not claim Persian offline readiness, and do not request a reinstall, until model integrity, runtime load, automated tests and Poco X5 Pro device tests all pass.


## 2026-12-01 — exact sherpa API verification and dependency decision

The tagged source was fetched and compared directly, rather than inferred from current upstream documentation:

- sherpa-onnx **v1.13.8** `Tts.kt` (tag commit `11afbd0`) has `GenerationConfig` fields for silence scale, speed, speaker ID, reference audio/text, steps and extra options. It does **not** expose `phonemeCodepoints` or `tokens`.
- sherpa-onnx **v2.0.1** `Tts.kt` exposes both `GenerationConfig.phonemeCodepoints` and `GenerationConfig.tokens`, and retains `generateWithConfigAndCallback`. This is the interface required by the Geode Persian front-end.
- sherpa-onnx **v1.13.8** already has the required utterance-level ASR primitives: `OfflineRecognizer`, transducer config, `createStream()`, `decode()`, `getResult()`, and `OfflineStream.acceptWaveform(samples, sampleRate)`. Therefore the ASR architecture itself did not require a runtime upgrade; the TTS pre-tokenized-input API did.
- sherpa-onnx **v2.0.1** Android AAR release asset is 47.2 MB and has verified SHA-256 `a8d09d1d32f3eb8520482c6d3d43fae674681c5b050385967c70a3c2c9bf0ee7`.
- Matching Linux x64 native test JAR release asset has SHA-256 `744330a68a7024d9412f029c23b06f847b8444787c94e5118e0fdaf1b4b2cb3f`.

**Decision:** Jarvis's Android sherpa dependency was upgraded from 1.13.8 to 2.0.1 in commit `108727f82f459a57504885899c3fdc1535e8e52c` on `persian-support`. Gradle verifies the AAR SHA-256 before accepting it. The optional real-engine test setup was updated to use the matching 2.0.1 Linux native runtime.

**Validation status:** This is a dependency/API-enabling change, not Persian speech completion. CI must verify compilation, packaging, unit tests and lint after the upgrade. The model front-end, full model downloader, Persian ASR path and device tests remain incomplete. Do not treat the runtime upgrade alone as proof that Ava or Zipformer loads successfully.


## 2026-12-01 — primary Persian TTS candidate: Tiny-Ava v2

The leading Persian neural TTS candidate is now **Tiny-Ava v2**, rather than Geode Ava-82M. This is a technical selection for implementation, not a claim of device validation.

Why it is preferred:
- A public Android implementation already exists, including the Persian frontend and regression tests; this avoids the missing frontend specification/test-vector gap found with the Geode candidate.
- TTS ONNX asset: 36,034,045 bytes (about 34.4 MiB); ByT5 Persian G2P encoder/decoder together: 8,765,358 bytes (about 8.4 MiB).
- 24 kHz mono output matches Jarvis's existing audio output sample rate.
- The frontend provides Persian normalization (Arabic/Persian character folding, half-space handling, numbers, times and percentages), ByT5 G2P, an 84-symbol IPA inventory, stress/ezafe handling, single-character keyboard pronunciation and Persian/English span splitting.
- The model exposes Mana (voice ID 2) and Parisa (voice ID 0). Mana is the intended natural default; Parisa is retained as an alternate.
- Author-reported CPU throughput is substantially faster than real time; this is not a Poco X5 Pro benchmark.

Immutable upstream pin:
- Repository: `mallahyari/tiny-ava`
- Commit: `e980a0c3e777c5a05566f32d86349985beef2255`
- TTS asset `tiny-ava-v2.onnx`: 36,034,045 bytes; SHA-256 `ee49d4f51882cd7acbcd28ce7ace570e47897018d03db410b6b883bcc818bed2`.
- G2P encoder `g2p_encoder.onnx`: 3,459,754 bytes; SHA-256 `aa22db88525e657f1c1d44ba55ebb1e7e08d8693dcc6a5a22a5c053b518a600f`.
- G2P decoder `g2p_decoder.onnx`: 5,305,604 bytes; SHA-256 `8d6635098a78d9c3c6af4fb0d01f7b6a5f3d4396fc10b0e61959b384c237a4bc`.
- Frontend fingerprint from the model config: `33d3291d78b2f29ff5fdde148df7a0732ca8642c1b9da7bc3954e3b62021863d`.
- The model weights are CC BY 4.0, the Persian G2P model is MIT, the Mana voice data is CC0-1.0, and the Android frontend source is Apache-2.0. See `docs/THIRD_PARTY_NOTICES.md`.

The model's reference Android app uses ONNX Runtime 1.20.0. Maven Central does not publish an Android Java API artifact at 1.28.2; the nearest published patch-line artifact is 1.28.0. Jarvis therefore uses the 1.28.0 Java API while packaging sherpa-onnx 2.0.1's 1.28.2 native `libonnxruntime.so` via an explicit pick-first rule. This patch-level JNI/C-API compatibility must be verified by real model inference before enabling the voice by default.

**This milestone adds the tested Persian frontend source and immutable model manifest only.** The ONNX runtime adapter, verified model downloader, Speaker routing, settings UI, model inference, and Poco X5 Pro performance tests remain pending. Geode Ava remains a secondary candidate until its frontend rules and vectors are independently available and verified.

## Real-model CI execution gate

The opt-in integration test `PersianRealEngineTest.realZipformerLoadsAndTranscribesPinnedPersianSpeech` downloads the pinned Linux sherpa-onnx JNI runtime and a checksum-pinned Persian WAV fixture, then downloads and SHA-256-verifies the exact Zipformer model assets before native inference. It is intentionally expensive and runs only on a push whose commit message contains `[real-persian-asr]`; ordinary CI runs compile the test but do not execute it. To request a real inference run, include that marker in the commit message. A green ordinary CI run is not evidence that the Persian model was loaded or transcribed speech.
