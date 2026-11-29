# Independent Chat, Voice and Wake Controls

Status: Initial implementation committed on `persian-support`. Physical-device lifecycle validation remains pending.

## Controls
- **Master Jarvis**: global enable/disable. OFF overrides every other switch.
- **Chat**: enables/disables text input and text interaction.
- **Voice**: enables/disables microphone-based conversation and spoken replies.
- **Wake Standby**: optional local wake-word detection while Voice is OFF.

Preferences are persisted independently. Runtime readiness and permission availability are reported separately.

## Behavior matrix

| Master | Chat | Voice | Wake Standby | Effective behavior |
|---|---|---|---|---|
| Off | Any | Any | Any | All interaction channels stop |
| On | On | Off | Off | Text chat only; no microphone capture |
| On | On | Off | On | Text chat plus local wake detection |
| On | Off | On | Off | Voice interaction only |
| On | On | On | Off | Chat and Voice share the AI core |
| On | Off | Off | On | Wake detection only; wake event reports Voice is off |
| On | Off | Off | Off | No interaction service is required |

## Implemented behavior
- `JarvisModes` is a pure deterministic policy object.
- Settings persist Master, Chat, Voice and Wake Standby separately.
- Home screen has independent Chat, Voice and Wake Standby switches.
- Chat-only operation uses the Android data-sync foreground-service type and does not require microphone permission.
- Voice OFF stops microphone capture, Google recognition and current speech output; shared AI and Chat remain available.
- Chat OFF disables typed interaction while Voice remains available.
- Wake Standby can run without Chat or Voice; a wake event does not silently turn Voice on.
- Master OFF stops the service and overrides all saved channel preferences.

## Invariants and remaining validation
1. Master OFF overrides every channel.
2. Voice OFF must not stop Chat or shared AI work.
3. Chat OFF must not stop Voice or shared AI work.
4. Wake Standby must never create a second simultaneous audio capture path.
5. No raw standby audio is persisted or sent to a cloud provider.
6. Permissions are checked before microphone capture.
7. Persisted intent is distinct from runtime readiness.
8. Rapid toggles, process death, permission revocation, and in-flight cancellation still require physical-device validation.

## Android service policy
Chat-only uses `FOREGROUND_SERVICE_TYPE_DATA_SYNC`; Voice or Wake Standby uses `FOREGROUND_SERVICE_TYPE_MICROPHONE` when permission is granted. Android version and background-start restrictions still apply.
