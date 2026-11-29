# Jarvis Architecture

Status: Proposed architecture baseline. Target: Android 14, arm64-v8a first; initial device target Poco X5 Pro (8 GB RAM).

## Goals
- Persian-first text and voice interaction.
- Independent Master, Chat, Voice and Wake Standby controls.
- Provider-neutral cloud/local AI routing.
- Device actions behind deterministic permission and safety gates.
- Low idle CPU, battery, network and microphone use.
- Preserve reviewed existing capabilities.
- Clean installation, secure release signing and app-owned backup/restore.

## Components
1. Jarvis Core: lifecycle, state machine, settings, permissions, session coordination and event routing.
2. AI Engine: provider registry, model capabilities, cloud/local routing, streaming, cancellation, retry policy and usage limits.
3. Chat Engine: text input/output, conversation UI, history and chat lifecycle.
4. Voice Engine: microphone, audio focus, ASR, TTS, interruption and voice lifecycle.
5. Ambient Wake Engine: isolated wake detection, hardware offload where supported, measured software fallback otherwise.
6. Action Engine: Android integrations and accessibility actions with permission checks, confirmation gates and audit events.
7. Storage Layer: private settings, conversations, model files and versioned export/import.

## Dependency rules
- Chat and Voice may call the AI Engine; neither owns or shuts it down.
- Ambient Wake may request a Voice session but does not own Chat or AI lifecycle.
- Voice OFF releases microphone, ASR and voice-only audio resources; it must not stop Chat or shared AI work.
- Chat OFF disables text interaction only; it must not stop Voice, Wake or shared AI work.
- Master OFF disables all channels and wake standby, then releases resources.
- UI state is a projection of settings and runtime state, not the source of truth for service lifecycle.
- Device actions always pass through deterministic validation and authorization.

## State model
Persist user intent separately: masterEnabled, chatEnabled, voiceEnabled, wakeStandbyEnabled.
Runtime availability is separate: permissionGranted, hardwareHotwordAvailable, foregroundServiceAllowed, microphoneInUse, wakeModelReady and voiceSessionState.

Effective behavior:
- Master OFF overrides all other settings.
- Chat is active only when Master and Chat are enabled.
- Voice is active only when Master and Voice are enabled.
- Wake Standby is eligible only when Master and Wake Standby are enabled and no competing Voice capture session exists.
- Wake Standby may be enabled while Chat is active and Voice is off.

## Operating modes
| Mode | Chat | Voice session | Wake standby |
|---|---:|---:|---:|
| Fully off | Off | Off | Off |
| Chat only | On | Off | Off |
| Chat + wake standby | On | Off | On |
| Voice conversation | Optional | On | Suspended or integrated, never duplicated |

Wake standby still requires an audio sensing path. Software fallback may keep microphone capture active; only supported hardware offload can approach low-power hotword behavior.

## Android lifecycle constraints
- Use only justified service types and permissions.
- Microphone foreground services must comply with target Android version start restrictions, runtime permissions and visible-notification requirements.
- Do not assume a microphone foreground service can start from arbitrary background states or boot receivers.
- Evaluate Android SoundTrigger/DSP availability on the target device; do not infer it from SoC model alone.
- Handle process death, permission revocation, audio-focus loss, reboot and OEM battery restrictions.
- Do not claim always-on reliability until screen-off, Doze, reboot and OEM tests pass.

## Privacy
Wake detection runs locally. Raw standby audio is not stored or sent to cloud providers. Keep only the minimum transient buffer needed for detection. API credentials and signing materials never enter source control. Model downloads require integrity checks and app-private storage.

## Existing baseline
The audited source has a shared service lifecycle, software wake detection using AudioRecord and sherpa-onnx, and a shared voice/chat task path. Treat it as a capability reference, not a binding architecture.

## Non-goals
No bypassing Android restrictions, no unverified DSP promises, no ambient audio upload, and no treating CI success as proof of physical-device behavior.
