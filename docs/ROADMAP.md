# Jarvis Development Roadmap

Status: Active implementation on `persian-support`; `master` is untouched.

## Stage 1 — Repository audit
Completed. Fork/upstream, source structure, Gradle, Manifest, service lifecycle, voice/wake/chat code, workflows, tests and signing configuration were inspected read-only.

## Stage 2 — Architecture documentation
Completed. The independent `persian-support` branch and architecture, voice, wake, channel modes, AI routing, security/signing, roadmap and test-plan documents exist.

## Stage 3 — Baseline and engineering safeguards
Implemented for CI:
- CI runs on `persian-support`.
- Debug APK build, ABI inspection, Unit Tests and Lint are required.
- Native llama runtime build is fail-closed; the APK check requires `libllama_server.so`, sherpa-onnx and ONNX Runtime for each packaged ABI.
- Robolectric runtime artifacts are cached and use the canonical Maven Central host.
- Workflow files are no longer accidentally ignored by `.gitignore`.
- CI artifacts have bounded retention and release artifacts include SHA-256 checksums.

Remaining: actual GitHub release secrets and signer fingerprint cannot be verified from source; branch protection is currently disabled.

## Stage 4 — Core state and channel separation
Initial implementation:
- Deterministic `JarvisModes` policy.
- Persisted Master, Chat, Voice and Wake Standby settings.
- Independent Home screen controls.
- Chat-only operation without microphone permission.
- Voice OFF stops microphone capture, speech recognition and spoken output without stopping Chat/shared AI.
- Chat OFF disables typed interaction while Voice remains available.
- Wake Standby can operate independently and does not silently enable Voice.
- Six pure state-policy tests.

Remaining: service race/lifecycle tests, permission revocation, rapid toggles, cancellation boundaries and physical-device validation.

## Stage 5 — Voice and Persian support
Persian language selection is implemented. Input routes through Android's `fa-IR` speech recognizer; it may require internet and depends on the installed recognition service. Spoken Persian output uses Android's installed `fa-IR` TTS voice or a configured cloud voice. This is not yet a bundled offline Persian ASR/TTS engine. A licensed on-device model still needs evaluation and integration.

## Stage 6 — Ambient Wake feasibility
Software wake-word detection exists through AudioRecord/sherpa-onnx. Hardware SoundTrigger/DSP support on Poco X5 Pro remains unverified. Measure battery, CPU, RAM, false wakes and screen-off behavior before claiming low-power hardware standby.

## Stage 7 — Storage, models and backup/restore
Version 1 is implemented:
- ZIP archive with manifest and SHA-256 per entry.
- App settings, routines, memory database, task history and optional downloaded models.
- Includes GGUF model files and voice/wake/ASR model directories when selected.
- API keys and runtime tokens are excluded; matching existing provider credentials are preserved during same-device restore.
- Restore rejects unsupported versions, wrong package IDs, duplicate/unsafe paths, oversized archives, corrupt hashes and invalid memory databases.
- Master Jarvis remains OFF after restore.
- Export/restore requires Master OFF and uses Android's document picker.
- One Robolectric round-trip test verifies credential exclusion and settings/credential preservation.

Remaining: physical-device export/import, very large model archives, interrupted I/O, insufficient storage and cross-install restore testing.

## Stage 8 — Security and release pipeline
Partially complete:
- CI requires native runtime artifacts and publishes checksums.
- Release workflow checks signing secrets and expected certificate SHA-256.
- Release signing secrets are not inspectable from repository source and are not confirmed configured.
- Provider, cloud TTS and local runtime credentials are encrypted at rest with AES-256-GCM using Android Keystore; plaintext preference values migrate on read.
- Physical-device Keystore validation and release signer configuration remain open.
- Branch protection is currently disabled.

## Stage 9 — Validation and clean installation
Not complete. Unit tests and CI are not substitutes for installation on Poco X5 Pro / Android 14. Physical tests must cover Persian speech, audio quality, background restrictions, wake battery, memory pressure and backup/restore.

## Change control
Never commit development work directly to master. Do not delete files without explicit approval. Keep changes reviewable and reversible. Record commit IDs, build variants, exact test results and untested items. CI success is not proof of physical-device behavior.
