# Test Plan

Status: Automated suite exists; device-level acceptance remains open.

## Test layers
1. Pure unit tests: state reducer, routing policy, permission decisions, backup validation and Persian language selection.
2. Android component tests: service lifecycle, notifications, permissions and audio resource handling.
3. Integration tests: Chat/Voice/AI Router, cancellation, ASR/TTS adapters, backup/restore and model storage.
4. CI tests: reproducible build, lint, unit tests, artifact checks and release signature checks.
5. Physical-device tests: Poco X5 Pro / Android 14, OEM battery behavior, audio quality and screen-off operation.

Emulator/Robolectric results must be labeled separately from physical-device results.

## Core state matrix
Verify Master OFF overrides all; Chat ON + Voice OFF supports text without microphone capture; Chat + Wake Standby starts only the selected backend; Voice ON checks permissions/service eligibility; Chat OFF does not stop Voice; Voice OFF does not stop Chat or shared AI; Master OFF releases microphone/audio resources; rapid toggles do not create duplicate services or listeners.

## Voice tests
Permission granted/denied/revoked; stop during ASR, AI response and TTS; audio focus loss and route changes; interruption/barge-in; process death/recreation; Persian recognition on colloquial speech, noise, names, numbers and mixed technical terms; Persian TTS intelligibility, pronunciation, latency and interruption; behavior when Android has no Persian speech recognition or TTS voice installed.

## Wake tests
DSP discovery and app registration feasibility; software fallback CPU/RAM/battery; false accepts/rejects; wake-to-command latency; screen on/off, Doze, battery saver, app standby and reboot; no cloud traffic or persistent raw audio; no duplicate capture during Voice transition.

## Security tests
API keys absent from source/logs/backups; release signed by expected certificate; release not debuggable; model integrity; backup rejects path traversal, malformed metadata, duplicate entries and oversized archives; restore failure does not corrupt existing data; credentials are excluded by default.

## Backup/restore tests
Automated Robolectric test verifies:
- ZIP archive contains settings/routines/memory database and manifest checksums.
- Model and TTS credentials do not appear in exported settings.
- Safe preferences restore correctly.
- Master remains OFF.
- Matching existing provider credentials and cloud TTS credentials are preserved.
Still required: include-model archive, corrupt hash, path traversal, unsupported schema, interrupted export/import, insufficient storage, large models and clean-install restore on the physical phone.

## Evidence recording
Record commit SHA, build variant, device/Android/ABI, exact test case, pass/fail/blocked/not-run, relevant redacted logs and limitations. Never mark unexecuted tests as passed.

## Current CI evidence
- Commit `3572563507bc2c37fd65953d1bf34f1422a66e38`: Debug APK built; 253 unit tests passed; Lint passed.
- Commit `debb3af66e0cd8066529d40f766f2153141f0e4f`: Debug APK built; 253 unit tests passed; Lint passed; backup/restore implementation compiled.
- Commit `1c6c0f04d3b6bc8c65cf6efb5c743af9b7de3761`: Debug APK built; 254 unit tests passed (0 failures, 0 errors, 0 skipped); Lint passed. The added backup round-trip test passed.
- Commit `4e7d27caf8ea483b988669128c959a88102de49f`: Debug APK built; 256 unit tests passed (0 failures, 0 errors, 0 skipped); Lint passed. Added tests verify credential encryption at rest in the test environment and plaintext-profile migration.
- Native llama runtime build was skipped because its CI cache was restored; the APK ABI checker confirmed required runtime libraries in the packaged APK.
- No physical-device test has been performed by CI.
