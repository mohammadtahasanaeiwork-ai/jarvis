# Independent Chat, Voice and Wake Controls

Status: Proposed behavior contract.

## Controls
- Master Jarvis: global enable/disable.
- Chat: text interaction enable/disable.
- Voice: full voice-session enable/disable.
- Wake Standby: optional wake phrase detection while Voice is off.

These represent user intent. Runtime availability and permissions are reported separately.

## Behavior matrix
| Master | Chat | Voice | Wake Standby | Effective behavior |
|---|---|---|---|---|
| Off | Any | Any | Any | Everything off; release app-owned audio resources |
| On | On | Off | Off | Text chat only |
| On | On | Off | On | Text chat plus optional wake standby |
| On | Off | On | Off | Voice interaction only |
| On | On | On | Off | Both channels available; shared AI core |
| On | Off | Off | On | Initially disallowed; require Chat or Voice as destination |

## Invariants
1. Master OFF overrides all controls.
2. Voice OFF stops full ASR capture, voice-session TTS and voice-only resources.
3. Voice OFF does not stop Chat or shared AI work.
4. Chat OFF does not stop Voice or shared AI work.
5. Wake Standby never creates a second simultaneous audio capture path.
6. A wake event requests Voice activation only after permission and platform checks.
7. Turning off one channel cancels that channel's pending UI work; shared work is cancelled only when no remaining consumer needs it or the user explicitly cancels it.
8. Persisted preferences are distinct from runtime readiness.

## State ownership
A Core state controller calculates effective state from preferences, permissions, Android service eligibility, hardware capability, model readiness and process lifecycle. UI sends intent events; it does not directly start or stop audio objects.

## Transition tests
Test Voice OFF during cloud streaming, recognition and TTS; Chat OFF while Voice is listening; Master OFF in every active state; Wake Standby with Chat active; wake events while backgrounded, locked and screen-off; permission revocation; process death; rapid repeated toggles and concurrent events.
