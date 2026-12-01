# Persian offline ASR — implementation and recovery notes

Last reviewed: 2026-12-01

## Model source and immutable asset pin

- Repository: https://huggingface.co/ramin-mahmoodi/persian-zipformer-asr
- Revision: \`e3f55d6364899ec4d3d627d7416b8e0168b9cb5b\`
- Architecture: Zipformer Transducer INT8, sherpa-onnx OfflineRecognizer
- Input: 16 kHz, mono, 80-dimensional filterbank features
- Model card license: Apache-2.0
- Total required bundle: 115,757,880 bytes (about 110.4 MiB)

| File | Size (bytes) | Integrity |
|---|---:|---|
| \`encoder.int8.onnx\` | 113,609,320 | SHA-256 \`08735923618e196bd093b369f6843c8a390a6113a391e7b7095115582fd2cd27\` |
| \`decoder.int8.onnx\` | 1,736,806 | SHA-256 \`9d4ad2da0335d86d8638ff026e6b37247d97df940af6ad40bba671af5fd4aa9d\` |
| \`joiner.int8.onnx\` | 398,795 | SHA-256 \`a2a4a30585dc53e46afafd03690181107a610f67ff0e29cab460ec16df5cc00b\` |
| \`tokens.txt\` | 12,959 | Git blob SHA-1 \`055891257377d4268ef8373291981802ab815998\` |

The ONNX weights are Git LFS objects, so verify their content SHA-256 values rather than the Git LFS pointer blob. The small tokenizer is a normal Git blob and is verified with the Git object header plus its content. All URLs are constructed from the immutable revision, never from \`main\`.

## Download and recovery behavior

- Settings exposes a separate **Persian offline speech recognition** model row.
- \`ModelDownloader.downloadPersianAsr\` stages assets in \`files/persian-asr-zipformer.new\`.
- Each asset is size-checked and cryptographically verified before it is marked complete.
- Partial downloads stay in \`.part\` files after network failure. The next attempt sends HTTP \`Range: bytes=<offset>-\` and continues when the server returns a valid 206 response.
- If the server ignores Range and returns 200, the partial is safely restarted from byte zero.
- A complete partial file is verified before it is promoted.
- The existing installed model is not replaced until every asset is verified; installation uses a staging/backup rename and a revision marker.
- The model files are downloaded by the app at runtime. They are not committed into the Jarvis repository.

This is specifically designed for the reported interrupted-network case: reconnecting and starting the same download again should continue from retained partial data rather than silently accepting a truncated model.

## Runtime path

- Jarvis pins sherpa-onnx Android **2.0.1**; its Kotlin API is used to configure an utterance-level \`OfflineRecognizer\`.
- \`PersianOfflineAsr\` loads the verified encoder, decoder, joiner and tokens with 3 inference threads, modified beam search and 4 active paths.
- \`VoiceInput\` remains the sole microphone owner. When Persian offline ASR is selected, it buffers the wake-to-command audio from the existing 16 kHz microphone stream. It does not open a second recorder, so speech immediately after “Hey Jarvis” is retained.
- The bounded utterance ends after 2.4 seconds of trailing low-energy audio or a 30-second hard limit. Decoding runs on a dedicated worker, never on the microphone or UI thread.
- Persian text cleanup normalizes Arabic Yeh/Kaf, common half-space forms and wake-prefix text.
- In explicit Offline mode, a missing or failed local Persian ASR model must not fall through to Android's platform SpeechRecognizer or a cloud service. Auto/Online mode may use the platform recognizer if the local model is unavailable; the settings hint discloses this behavior.

## Validation boundary

- Automated tests cover the immutable manifest, file sizes and hashes, HTTP Range resume, clean restart when Range is ignored, Persian half-space normalization and wake-prefix removal.
- CI compile/package confirms the sherpa 2.0.1 Kotlin integration is buildable.
- **Not yet proven:** actual model download on the Poco X5 Pro, native model load, real Persian transcription quality, noisy-room VAD behavior, latency, RAM, heat and battery consumption. Model-card WER figures are author-reported and are not a Jarvis device benchmark.
- The current ASR path is utterance-level, not partial/streaming. Persian barge-in while Jarvis is speaking is still a separate unfinished task.

Do not declare Persian offline voice ready or request a reinstall until the model has been downloaded, loaded and tested on the Poco X5 Pro.
