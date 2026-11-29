# Jarvis Development Roadmap

Status: Initial plan; stages advance on evidence and review.

## Stage 1 — Repository audit (completed, read-only)
Compared Fork/upstream and inspected project structure, Gradle, Manifest, service lifecycle, voice/wake/chat code, workflows, tests and signing configuration. Recorded facts and unknowns. No source changes during audit.

## Stage 2 — Architecture documentation
Create the persian-support branch from the audited commit. Add architecture, voice, wake, channel modes, AI routing, security/signing, roadmap and test-plan documents. Keep application source unchanged and verify branch head and paths.

## Stage 3 — Baseline and engineering safeguards
Capture reproducible baseline build/test results. Review workflow triggers, artifact retention, dependency pinning and release gates. Confirm application ID, SDK, ABI and dependencies. Confirm signing workflow without exposing private signing material. Establish branch protection where permissions allow.

## Stage 4 — Core state and channel separation
Introduce deterministic state for Master, Chat, Voice and Wake Standby. Separate UI state from service lifecycle. Split text interaction from microphone/ASR/TTS lifecycle. Preserve shared AI Router and Action Engine. Add transition tests before connecting Android services.

## Stage 5 — Voice and Persian support
Define provider-neutral ASR/TTS interfaces. Add Persian resources and full localization. Evaluate Persian ASR/TTS by license, quality, latency, RAM and model size. Implement voice lifecycle, interruption, cancellation and permission handling. Validate with real Persian speech.

## Stage 6 — Ambient Wake feasibility and implementation
Inspect target SoundTrigger/DSP capability and app-level access. Prototype hardware hotword only if supported. Keep a software fallback with measured battery and false-wake behavior. Add opt-in, visible status, local-only processing and safe fallback.

## Stage 7 — Storage, models and backup/restore
Review model management and storage. Define versioned backup schema. Implement safe export/import and integrity validation. Exclude credentials by default. Test large models, interrupted operations and low-storage cases.

## Stage 8 — Security and release pipeline
Configure signing secrets outside the repository. Verify fingerprint and update continuity. Harden GitHub Actions and release approvals. Produce signed arm64-v8a APK and independently verify package/signature.

## Stage 9 — Validation and clean installation
Run unit, integration, lint and build tests. Label emulator tests separately. Install on physical Poco X5 Pro and test Android 14. Measure wake latency, battery, memory, audio quality and screen-off reliability. Perform clean install and verify app-owned backup/restore. Publish only after acceptance criteria pass.

## Change control
Never commit development work directly to master. Do not delete files without explicit approval. Keep changes small, reviewable and reversible. Report changed files, commit IDs, tests run and tests not run after each implementation stage. CI success is not proof of physical-device behavior. Update this roadmap when evidence changes feasibility.
