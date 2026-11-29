# Voice System

Status: Proposed design.

## Responsibilities
Voice Engine owns voice sessions: microphone acquisition/release, audio focus, ASR lifecycle, TTS lifecycle, interruption/barge-in, cancellation, voice UI state and diagnostics. It does not own the shared AI Engine, Chat Engine or Master state.

## Session states
DISABLED, WAITING_FOR_PERMISSION, STARTING, LISTENING, RECOGNIZING, THINKING, SPEAKING, INTERRUPTED, STOPPING and ERROR. Transitions must be explicit, observable, cancellable and idempotent.

## Start contract
- Verify Master and Voice settings.
- Check microphone permission and Android foreground-service eligibility.
- Start the appropriate user-visible service where required.
- Acquire audio focus and microphone.
- Initialize ASR/TTS lazily.
- Report actionable failures.

## Stop contract
- Stop ASR capture and close AudioRecord/stream resources.
- Cancel voice-only recognition and synthesis.
- Release audio focus and microphone.
- Stop or downgrade microphone foreground service as appropriate.
- Preserve Chat sessions and shared AI requests unless explicitly cancelled.
- Respect Wake Standby setting without creating two microphone consumers.

## Persian requirements
- Persian (fa-IR) is the primary locale.
- UI strings, settings, accessibility labels, errors and notifications need Persian resources.
- Evaluate ASR on colloquial speech, names, numbers and mixed Persian/English technical terms.
- Evaluate TTS pronunciation, prosody, latency and intelligibility.
- Normalize Persian/Arabic character variants, ZWNJ, punctuation, digits and colloquial variants.
- Never silently route Persian speech to an unsupported recognizer.

## Recognition and synthesis
Use provider-neutral ASR/TTS interfaces. Compare local and cloud options on quality, license, privacy, latency, model size and RAM. Android system TTS may serve as fallback. Cloud processing requires explicit configuration and clear disclosure. Support streaming, cancellation and interruption. Do not initialize TTS when neither Voice nor a user-requested spoken notification needs it.

## Acceptance
Voice OFF releases microphone and voice-only resources. Chat remains usable. Voice activation checks permissions and platform eligibility. No duplicate capture sessions occur. Persian recognition and synthesis meet separately defined physical-device quality thresholds.
