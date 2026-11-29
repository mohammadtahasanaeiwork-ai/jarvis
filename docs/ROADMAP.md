# Jarvis Development Roadmap

Status: Active implementation on `persian-support`; `master` is untouched.

## Stage 1 — Repository audit
Completed. Fork/upstream, source structure, Gradle, Manifest, service lifecycle, voice/wake/chat code, workflows, tests and signing configuration were inspected read-only.

## Stage 2 — Architecture documentation
Completed. The independent `persian-support` branch and architecture, voice, wake, channel modes, AI routing, security/signing, roadmap and test-plan documents exist.

## Stage 3 — Baseline and engineering safeguards
Partially complete. CI runs on `persian-support`; Debug APK and ABI checks work; workflow-ignore behavior was corrected. Release signing configuration exists but actual secrets and certificate fingerprint are not verifiable from source. Branch protection is currently disabled. Native llama runtime artifacts were present in the cached build for all three ABIs, but CI still needs to fail closed on a cache miss/build failure.

## Stage 4 — Core state and channel separation
Initial implementation committed:
- Deterministic `JarvisModes` policy.
- Persisted Master, Chat, Voice and Wake Standby settings.
- Independent Home screen controls.
- Chat-only operation without microphone permission.
- Voice OFF stops capture and speech output without stopping Chat/AI.
- Wake Standby can operate independently and does not silently enable Voice.
- Six pure state-policy tests.

Remaining: service race/lifecycle tests, permission revocation, rapid toggles, cancellation boundaries and physical-device validation.

## Stage 5 — Voice and Persian support
Persian language selection is implemented. Input routes through Android's `fa-IR` speech recognizer; it may require internet and depends on the installed recognition service. Spoken Persian output uses Android's installed `fa-IR` TTS voice or a configured cloud voice. This is not yet a bundled offline Persian ASR/TTS engine. A licensed on-device model still needs evaluation and integration.

## Stage 6 — Ambient Wake feasibility
Software wake-word detection exists through AudioRecord/sherpa-onnx. Hardware SoundTrigger/DSP support on Poco X5 Pro remains unverified. Measure battery, CPU, RAM, false wakes and screen-off behavior before claiming low-power hardware standby.

## Stage 7 — Storage, models and backup/restore
Not implemented yet. Define a versioned archive schema; include app-owned settings, memories and optionally downloaded models; exclude API keys and release credentials by default; validate paths, sizes, checksums and atomic restore behavior.

## Stage 8 — Security and release pipeline
Partially complete. Release workflow checks signing secrets and expected certificate SHA-256, but secret values are not inspectable through repository source. Native runtime build must be mandatory for release. Add checksums and verify every public APK.

## Stage 9 — Validation and clean installation
Not complete. Unit tests and CI are not substitutes for installation on Poco X5 Pro / Android 14. Physical tests must cover Persian speech, audio quality, background restrictions, wake battery, memory pressure and backup/restore.

## Change control
Never commit development work directly to master. Do not delete files without explicit approval. Keep changes reviewable and reversible. Record commit IDs, changed files, exact test results and untested items. CI success is not proof of physical-device behavior.
