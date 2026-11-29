# Ambient Wake / Wake Word Engine

Status: Proposed design; target-device hardware feasibility is unverified. Intended phrase: Hey Jarvis.

## Product flow
1. User enables Chat + Wake Standby while Voice is off.
2. Local detector recognizes Hey Jarvis.
3. Jarvis acknowledges or opens a short command-capture window.
4. User asks to enable voice mode (Persian command support follows Persian ASR implementation).
5. Jarvis checks permission and Android service eligibility.
6. Voice Engine starts a normal voice session.
7. Wake detector is suspended or handed off; never run two competing capture paths.

The wake detector must not run a full conversational ASR or AI model continuously.

## Backend priority

### A. Android hardware hotword / DSP
Investigate Android SoundTrigger and device hotword capabilities. Confirm whether a supported module is exposed to ordinary third-party apps; whether the model format/enrollment path is available; whether privileged permission, assistant role or system integration is required; and whether screen-off/Doze behavior works on the actual device.

Do not assume a separate always-on microphone exists. Hardware offload generally means a low-power audio subsystem processes a narrow wake-word task while the physical microphone is still sensing audio.

### B. Software fallback
The current source uses AudioRecord with sherpa-onnx keyword spotting. This is a fallback candidate, not equivalent to DSP offload.

Requirements: dedicated small model, bounded buffers, deterministic cleanup, measured CPU/RAM/battery, configurable sensitivity, false-accept/false-reject metrics, visible status, clear off switch and strict Android microphone foreground-service compliance. No raw audio persistence or network transmission.

If Android will not permit reliable background microphone capture, explain the limitation and offer a user-initiated foreground mode rather than bypassing platform policy.

## Privacy
Wake inference is local. No cloud request before wake. No persistent raw-audio files. Buffers are short-lived and discarded. Standby is opt-in and visibly represented wherever Android requires.

## Device evaluation
On Poco X5 Pro / Android 14: inspect SoundTrigger modules and model support; verify ordinary-app registration; test screen-on/off and Doze; measure idle battery against baseline; measure CPU/RAM, latency, false and missed activations; repeat under battery saver and OEM battery management; compare hardware and software paths.

## Acceptance
No cloud traffic or persistent raw-audio files in standby. No duplicate microphone consumers. Wake-to-command transition works under tested conditions. Battery and false-wake thresholds are agreed after baseline measurement, not invented beforehand.

## Known uncertainty
DSP access on the target phone is unverified. Software fallback may require microphone capture and consume battery. Android version, firmware, app role and permissions affect feasibility.
