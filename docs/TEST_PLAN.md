# Test Plan

Status: Initial acceptance plan.

## Test layers
1. Pure unit tests: state reducer, routing policy, permission decisions, backup validation and Persian text normalization.
2. Android component tests: service lifecycle, notifications, permissions and audio resource handling.
3. Integration tests: Chat/Voice/AI Router, cancellation, ASR/TTS adapters and model storage.
4. CI tests: reproducible build, lint, unit tests, artifact checks and release signature checks.
5. Physical-device tests: Poco X5 Pro / Android 14, OEM battery behavior, audio quality and screen-off operation.

Emulator results must be labeled separately from physical-device results.

## Core state matrix
Verify Master OFF overrides all; Chat ON + Voice OFF supports text without microphone capture; Chat + Wake Standby starts only the selected backend; Voice ON checks permissions/service eligibility; Chat OFF does not stop Voice; Voice OFF does not stop Chat or shared AI; Master OFF releases microphone/audio resources; rapid toggles do not create duplicate services or listeners.

## Voice tests
Permission granted/denied/revoked; stop during ASR, AI response and TTS; audio focus loss and route changes; interruption/barge-in; process death/recreation; Persian recognition on colloquial speech, noise, names, numbers and mixed technical terms; Persian TTS intelligibility, pronunciation, latency and interruption.

## Wake tests
DSP discovery and app registration feasibility; software fallback CPU/RAM/battery; false accepts/rejects; wake-to-command latency; screen on/off, Doze, battery saver, app standby and reboot; no cloud traffic or persistent raw audio; no duplicate capture during Voice transition.

## Security tests
API keys absent from source/logs; release signed by expected certificate; release not debuggable; model integrity; backup rejects path traversal, malformed metadata and oversized entries; restore failure does not corrupt existing data; actions enforce confirmation and authorization.

## Backup/restore tests
Empty, normal and large-model backups; interrupted export/import; insufficient storage; corrupt archive and unsupported schema; restore onto clean install; credentials excluded by default.

## Evidence recording
Record commit SHA, build variant, device/Android/ABI, exact test case, pass/fail/blocked/not-run, relevant redacted logs and limitations. Never mark unexecuted tests as passed.
