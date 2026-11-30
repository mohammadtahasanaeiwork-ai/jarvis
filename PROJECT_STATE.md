# Jarvis — Canonical Project State & Continuation Checkpoint

> Read this file first whenever continuing Jarvis in a new ChatGPT/AI session. This file is the project's durable handoff point. Do not restart discovery from scratch and do not create a second Jarvis project.

**Last verified:** 2026-11-30  
**Repository:** `mohammadtahasanaeiwork-ai/jarvis`  
**Canonical development branch:** `persian-support`  
**Original upstream/base branch:** `master` (preserve; do not develop here)  
**Related branch:** `jarvis-completion` (verified identical to `persian-support` at the time of this checkpoint)

## 1. Product goal

Build and ship ONE practical Android Jarvis app, based on the original Jarvis source in this repository, adapted for Persian and extended with the user's agreed capabilities. The result must be a working, installable APK for the user's Poco X5 Pro, not merely a translation demo or a collection of plans.

Persian Support and Jarvis Completion are not separate products or independent roadmaps:
- "Persian Support" describes the foundation/workstream.
- "Jarvis Completion" describes finishing that same product.
- All work must converge on the canonical `persian-support` branch until a deliberate, documented release strategy says otherwise.

## 2. Git source of truth and branch policy

- Repository: `mohammadtahasanaeiwork-ai/jarvis`
- Continue from `persian-support`. Do not switch to `master`, fork a new repo, or create another long-lived completion branch.
- Preserve `master` as the upstream/original-source reference.
- GitHub comparison checked on 2026-11-30:
  - `persian-support` was 16 commits ahead of `master`, 0 behind.
  - `jarvis-completion` compared as **identical** to `persian-support` (0 ahead, 0 behind, 0 changed commits).
- Last previously recorded development checkpoint: `1cbcafd111dde6c9d862c3c82ca39221d1874fc8`.
- Before every continuation, query the live branch head and CI status. The recorded SHA is a historical recovery anchor, not permission to reset or overwrite a newer head.
- Do not delete branches or rewrite history. Do not merge/reset anything merely to make branch names look tidy. Since `jarvis-completion` was identical when checked, no code migration was needed then; re-check before any branch cleanup.

## 3. Confirmed implementation checkpoint

The prior development session recorded the following as implemented on the development line:
- Android assistant architecture separating Master, Chat, Voice and Wake/standby responsibilities.
- AI provider/model configuration and provider selection foundations.
- Persian speech-recognition / TTS selection work.
- Secure API credential storage using Android Keystore / AES-GCM.
- Versioned backup and restore.
- Localized settings work and a TTS memory-release fix.
- CI build/test workflow and Debug APK artifact generation.
- ARM build/release workflow groundwork and release-signing verification design.

Previously reported CI result for the recorded checkpoint:
- 256 tests passed; 0 failures, 0 errors, 0 skipped.
- Lint passed with 30 warnings.
- A Universal Debug APK artifact was produced (reported size approximately 160 MB).

These are historical reported results. Re-run CI against the current branch head before relying on them or distributing an APK.

## 4. Product requirements still to finish or verify

Treat these as the completion checklist; inspect the source and tests before changing code.

### Persian experience
- Complete Persian UI translation and right-to-left (RTL) layout across all screens, dialogs, notifications, onboarding and settings.
- Verify Persian text entry, display, persistence and accessibility.
- Verify end-to-end Persian conversation: microphone input → ASR → model → Persian response → TTS.
- Test Persian voice quality, interruption, stop/continue behaviour and fallback paths.
- Do not claim fully offline Persian ASR/TTS until the actual models and full flow are verified on-device. Existing offline speech components may be English-only.

### Assistant capabilities and architecture
- Preserve the original Jarvis phone-control purpose and existing capabilities.
- Keep Master, Chat, Voice and Wake responsibilities separated and testable.
- Keep provider, model, role, capability and authority boundaries explicit.
- Support configurable AI providers/models and resilient failure/fallback handling.
- Keep user approval/human confirmation for consequential phone actions; do not weaken existing safety boundaries.
- Add agreed future capabilities incrementally, with tests and documentation, rather than speculative rewrites.

### Reliability, security and device fit
- Test clean installation on Poco X5 Pro (no previous Jarvis installation was reported).
- Test permissions, accessibility, microphone, notifications, background execution, battery restrictions and wake behaviour on the real device.
- Validate backup/restore on device.
- Validate API-key encryption and ensure secrets never enter source control, logs or backups in plaintext.
- Validate release signing, SHA-256 signer identity, and update compatibility. The first installed release should establish the permanent signing identity so later updates preserve app data.
- Release secrets previously identified as required: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`, `RELEASE_SIGNER_SHA256`. Never ask the user to paste secret values into chat or commit them to Git.
- Verify ARM64, ARMv7 and Universal APK outputs as applicable.
- Measure app size, startup, memory use, battery use and voice latency on the target phone.

## 5. Immediate next actions for the next agent

1. Read this file and the repository's current README, build files, source, tests and workflows.
2. Fetch the live head of `persian-support`; compare it with this checkpoint SHA and inspect any newer commits. Never reset to the checkpoint if the branch has advanced.
3. Verify the live status of CI and identify the exact workflow run/artifacts for the current head.
4. Compare `jarvis-completion` with `persian-support` again. If identical, keep `persian-support` as the only development line; do not create a duplicate branch or project.
5. Produce a short evidence-based gap report mapped to the requirements in section 4.
6. Implement the highest-priority remaining work directly on `persian-support` in small, testable commits. Prioritize a complete Persian end-to-end experience and a safe, reproducible installable APK.
7. After each meaningful change, run relevant tests/build/CI and update this checkpoint with the new commit SHA, test evidence, artifacts and remaining work.
8. Do not call the project complete until the APK is built from the canonical branch, installs on the target phone, works through the core Persian voice/chat flow, and its signing/update path is validated.

## 6. Session handoff protocol

At the end of every work session, update this file with:
- date and current canonical branch head SHA;
- exact files/features changed;
- commands/workflows/tests run and their actual results;
- APK artifact name, build/run link or workflow identifier (if produced);
- known failures, warnings and unresolved questions;
- the single next action.

When a new chat starts, the user should only need to say:

> Continue Jarvis from the repository's `PROJECT_STATE.md` checkpoint. Inspect the live `persian-support` branch and CI, then resume the next unfinished action. Do not create a separate Jarvis project or parallel completion branch.

The next agent must inspect the repository before acting; this checkpoint is context, not a substitute for source-code verification.


## 7. Future ideas and technology observatory

- The living idea register is [`FUTURE_IDEAS.md`](./FUTURE_IDEAS.md).
- Use it to capture future-facing tools, APIs, repositories, models, workflows and architectural ideas discovered by the user or an agent.
- New ideas are not implementation approval and must not derail the active APK completion milestone.
- Each entry should record its source, potential user value, Jarvis fit, dependencies, risks, evaluation requirements, status and one next step.
- Evaluate external services for current pricing, quotas, availability, privacy, security, license and vendor lock-in before integration.
- Keep integrations provider-neutral where practical and preserve user approval for consequential actions.
- Current captured examples: Tavily as a candidate web-intelligence/search provider; Simpson Associates' advertised AI-agent discovery workshop as a methodology reference (not an API or Jarvis plugin).
- At session handoff, record new ideas or status changes in `FUTURE_IDEAS.md`, while keeping the engineering next action focused on the active release milestone.
