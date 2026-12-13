# Jarvis — Canonical Project State & Continuation Checkpoint

> Read this file first whenever continuing Jarvis in a new ChatGPT/AI session. This file is the project's durable handoff point. Do not restart discovery from scratch and do not create a second Jarvis project.

**Last verified:** 2026-12-01  
**Repository:** `mohammadtahasanaeiwork-ai/jarvis`  
**Canonical development branch:** `persian-support`  
**Original upstream/base branch:** `master` (preserve; do not develop here)  
**Related branch:** `jarvis-completion` (now 7 commits behind `persian-support`; no divergent commits reported)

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
  - `persian-support` is 23 commits ahead of `master`, 0 behind.
  - `jarvis-completion` is 7 commits behind `persian-support`, 0 ahead (the comparison reports only the new work on `persian-support`).
- Historical development checkpoint: `1cbcafd111dde6c9d862c3c82ca39221d1874fc8`.
- Latest application-source commit before this checkpoint update: `7a3f1355b300191b48364c40a46acd31c6797bc8` (Persian ASR comment clarification). The immediately preceding source changes are `85b0cc8` (Persian resources) and `b78a103` (RTL support).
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

## 3A. Latest continuation findings (2026-11-30)

- Live canonical branch: `persian-support`; latest application-source commit: `7a3f1355b300191b48364c40a46acd31c6797bc8`.
- Branch comparison: `persian-support` is 23 commits ahead of `master`, 0 behind; `jarvis-completion` is 7 commits behind and has no unique commits according to the comparison.
- Added `app/src/main/res/values-fa/strings.xml` with Persian translations for all 256 string resource names present in the default `values/strings.xml`. A structural check found no missing resource names, duplicate names, unescaped ampersands or mismatched format placeholders. This check is not a substitute for Android resource compilation or linguistic/device QA.
- Set `android:supportsRtl="true"` in the manifest. The inspected Home, Settings, Assistant and Onboarding layouts primarily use start/end-relative positioning; full-screen RTL review remains required.
- Confirmed `speechLanguage="fa"` routes recognition to Android `fa-IR`; spoken output requests Android TTS `fa-IR`. If the device lacks a Persian TTS voice, the current implementation falls back to the device default voice and records a language error.
- Confirmed the Chat prompt asks the model to reply in the user's language, including Persian. Persian ASR is Android-service-dependent and may require internet; no bundled offline Persian ASR/TTS has been verified.
- Corrected the stale JarvisService comment so it accurately describes English bundled ASR versus Android Hindi/Persian recognition.
- CI workflow is configured to run on pushes to `persian-support`. For commit `7a3f1355b300191b48364c40a46acd31c6797bc8`, the combined-status endpoint returned an empty status list. The available workflow-run lookup only returns pull-request-triggered runs and returned none; therefore the push CI result is **not verified** (do not interpret this as a pass or a failure).
- No new APK artifact was downloaded, built locally, or verified in this session. Release signing secrets and signer fingerprint remain unverified.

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

1. Fetch the live head of `persian-support` after this checkpoint commit; never reset to an older SHA.
2. Inspect the GitHub Actions **push** run for the live head and verify `assembleDebug`, `check-apk-abis.py debug`, `testDebugUnitTest`, `lintDebug`, and the `jarvis-debug-apk` artifact. Do not treat an empty commit-status response as CI success.
3. If CI passes, download the exact-head Debug APK and perform a clean install and core checks on Poco X5 Pro. Record the artifact checksum and build commit.
4. Review all screens in Persian/RTL, including dialogs, onboarding, notifications, task island, routines, models, memories and backup/restore; fix any remaining English strings or layout-direction defects.
5. Verify the end-to-end Persian ASR → model reply → TTS flow on the target phone, including missing fa-IR TTS voice, interruption, follow-up, offline/online transitions and permission revocation.
6. Verify release signing secrets and the permanent signer SHA-256 without exposing secret values; build and verify signed ARM64, ARMv7 and Universal Release APKs.
7. Validate clean install, update compatibility, backup/restore, app permissions, accessibility, background execution, battery, memory and voice latency on the target phone.
8. Do not call the project complete until the signed APK is built from the canonical branch, installs on the target phone, works through the core Persian voice/chat flow, and its signing/update path is validated.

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

## 8. Verified continuation update — 2026-11-30 (supersedes older CI status above)

- Canonical branch head verified via GitHub commit API: `persian-support` at `ad6cda5e2f7bc7b21e31a53999d9827ab69bf5fe`.
- Change in this commit: added `app/src/main/res/values-fa/routines.xml` (46 lines) to translate routine-related Android resources into Persian while retaining resource identifiers and format placeholders.
- Push CI run #24: [run 46470711457](https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46470711457), conclusion **success**. Job `build` completed successfully.
- Verified job steps: Debug APK build and ABI check succeeded; `testDebugUnitTest` and `lintDebug` succeeded; reports and APK artifacts uploaded.
- Test report parsed from the exact run artifact: **256 tests, 0 failures, 0 errors, 0 skipped**.
- Lint report: **0 errors, 29 warnings**.
- Debug APK ABI validation reported:
  - `app-arm64-v8a-debug.apk`: arm64-v8a
  - `app-armeabi-v7a-debug.apk`: armeabi-v7a
  - `app-x86_64-debug.apk`: x86_64
  - `app-universal-debug.apk`: arm64-v8a, armeabi-v7a, x86_64
- Exact-run artifact: `jarvis-debug-apk`, artifact ID `15402004164`, run ID `46470711457`. The artifact was downloaded and unpacked for inspection. SHA-256:
  - arm64-v8a Debug: `73ed429b9b948d624e077eb2039a7de6d79e86f19c38a7d447753df1c48d53d4`
  - armeabi-v7a Debug: `c3b99e649c009bf9b486a846305b421210dd62c68b9e505ef8d0c357ab6bf333`
  - Universal Debug: `2b6f6bc8cf56194b50c99b051cb5513056f4ca471887c2e5293c3e8739ea3542`
  - x86_64 Debug: `43034591066539ac9466655373864223bdab12aaf6ffd575a8787d0283336d12`
- No release APK has been produced or published. The release workflow runs only on a `v*` tag and requires GitHub Actions secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`, plus repository variable `RELEASE_SIGNER_SHA256` (64 hex characters). Secret presence/value and signer identity have **not** been verified in this session.
- No clean install or real-device Persian voice/ASR/TTS, accessibility, background, backup/restore, or update-signature test has been performed on the Poco X5 Pro. Do not describe this Debug artifact as the final release.
- Workflow emitted deprecation warnings for `actions/setup-java@v4` and Node 20-based GitHub Actions; non-blocking for run #24, but should be scheduled for maintenance.
- **Next action:** confirm that the required release signing secrets and `RELEASE_SIGNER_SHA256` repository variable are already configured (without sharing their values in chat). Then review the signing identity and release workflow, create a deliberate version tag only after confirmation, and validate the signed APKs. In parallel, install the ARM64 Debug APK on the Poco X5 Pro for functional QA.

## 9. Verified continuation update — 2026-11-30 (CI run #28)

- Live canonical branch head verified: `persian-support` at `b35ec71d5a63dc218aa18fe1e43b3b200b0bb37e`.
- Commit message: `fix: translate local model resources into Hindi`.
- CI push run #28: [run 46478925669](https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46478925669), exact head SHA above, conclusion **success**.
- The single `build` job completed successfully. Verified successful steps include `Build debug APK`, `Unit tests and lint`, and both artifact upload steps. The on-device native runtime build/cache steps were **skipped** because the workflow restored cached runtime outputs; this run does not establish a fresh native rebuild.
- Artifacts from this exact run (not expired at checkpoint time):
  - `jarvis-debug-apk`, artifact ID `15405334043`, archive size 167,632,972 bytes; [download artifact](https://api.github.com/repos/mohammadtahasanaeiwork-ai/jarvis/actions/artifacts/15405334043/zip).
  - `test-and-lint-reports`, artifact ID `15406717646`; [download reports](https://api.github.com/repos/mohammadtahasanaeiwork-ai/jarvis/actions/artifacts/15406717646/zip).
  - `screenshots`, artifact ID `15406452968`; [download screenshots](https://api.github.com/repos/mohammadtahasanaeiwork-ai/jarvis/actions/artifacts/15406452968/zip).
- The archive size above is the GitHub artifact ZIP size, not the APK file size. The APK has not yet been downloaded/extracted and its individual APK size and SHA-256 are not yet verified.
- The run's test/lint workflow step succeeded. Individual test count and lint warning/error totals have not yet been parsed from the report artifact; do not infer them from the job conclusion alone.
- No Release APK, signing identity, clean device install, or real-device Persian voice/local-model validation is established by this run.
- Next action: inspect/download the exact-run APK and reports; then continue source-level verification of the embedded model runtime and Persian voice path. Keep release signing secrets out of chat and source control.

## 10. Exact-run artifact inspection — 2026-11-30

- Downloaded and inspected the exact artifacts from CI run #28 (commit `b35ec71d5a63dc218aa18fe1e43b3b200b0bb37e`).
- Unit-test report: **256 tests across 43 suites; 0 failures, 0 errors, 0 skipped**.
- Android Lint report: **0 errors, 29 warnings**. Warnings are non-blocking but remain maintenance items.
- Debug APKs extracted from the run artifact:
  - `app-arm64-v8a-debug.apk`: 33,998,220 bytes; SHA-256 `4d97c4ea676f835293a718666c21dc8d5949879370926725f4bdb9fabd1c6720`.
  - `app-armeabi-v7a-debug.apk`: 31,943,550 bytes; SHA-256 `3370e21e165704668e61af720ea0540761ce4a03f112d419fb72a64d8a33376e`.
  - `app-x86_64-debug.apk`: 36,370,781 bytes; SHA-256 `67afaa7c1139dd140b18d13ada409aaa59213760deaa70b5c0c3df04a191191d`.
  - `app-universal-debug.apk`: 70,995,931 bytes; SHA-256 `4ddedcd15bf16e05c7a62d3d52740586493ff6ecd75d2292ab80b57ace96f9e5`.
- The archive was generated by CI for commit `b35ec71...`; the later `PROJECT_STATE.md`-only checkpoint commit `c2264fc61d8f3f13e18b9b38e5dffe44b9b44e44` does not change application code. It is the current branch head.
- Device installation and runtime QA remain outstanding; these APKs are **Debug**, not signed Release builds.
- Next action: inspect the downloaded APK/runtime packaging and the embedded local-model download/server lifecycle; then proceed to target-device QA and release-signing verification.

## 11. Runtime packaging inspection — 2026-11-30

- The exact-run ARM64 Debug APK was extracted to inspect its ZIP contents. It contains:
  - `lib/arm64-v8a/libllama_server.so` (11,992,416 bytes)
  - sherpa-onnx native libraries for the speech runtime.
- This confirms the embedded llama server binary is packaged in the ARM64 Debug APK. It does **not** prove successful process execution, model inference, Persian response quality, or acceptable memory/thermal behaviour on a physical phone.
- Source review confirms the intended path: `AiRouter` exposes the built-in Qwen profile, `EmbeddedRuntime` starts the packaged child process, and `RuntimeSocketFactory` restricts the HTTP client to the app-owned filesystem socket and checks peer UID. The GGUF downloader implements HTTPS-only redirects, partial Range resume, storage checks, GGUF header validation and optional SHA-256 verification; its unit tests are included in the 256-test passing suite.
- Runtime model configured in source: Qwen2.5-1.5B-Instruct Q4_K_M. Model download is separate from the APK and has not been performed or validated on the user's device.
- Current code checkpoint remains commit `b35ec71d5a63dc218aa18fe1e43b3b200b0bb37e`; subsequent commits `c2264fc` and `4e51f53` update only `PROJECT_STATE.md`. This entry is a documentation-only checkpoint update.
- Next required external validation: install the ARM64 Debug APK on the Poco X5 Pro, grant permissions, verify app startup and core chat/voice flows, then test model download and local inference while monitoring storage, RAM, heat and battery. Release signing remains a separate milestone.


## 12. First signed Release attempt — 2026-11-30

- Created GitHub Release v0.1.0 targeting the exact persian-support head commit ef48aa1ddefbda09641c5e6356ea2f4acc9377b5.
- Confirmed via authenticated repository Settings UI that the four required secret names exist (KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD) and the variable name RELEASE_SIGNER_SHA256 exists. Secret values were not accessed or exposed.
- Release workflow run #1: [46486640474](https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46486640474), tag v0.1.0, exact SHA above. Workflow signing prerequisite step passed; tests and lint passed (2m45s); release APK build passed and produced ARM64, ARMv7, x86_64 and universal APKs.
- Verification failed at Verify every public APK with Signature mismatch. The actual signer certificate SHA-256 printed by apksigner was EA7A4697788A775F777A441D357337276E34D49B173A1B477A9603D664D0551F; expected repository variable value was 1DBD3CC1113C79EA9D451F7356D472CA48E5C36C63E965783B8D687DF527C0DD. First checked APK reported by logs: app-release.apk.
- Publish release step was skipped. Release v0.1.0 currently contains only GitHub-generated source archives; no APK assets have been published.
- The mismatch means the key used by CI is not the certificate fingerprint configured as expected. Do not change RELEASE_SIGNER_SHA256 to the observed digest merely to make CI pass: the intended permanent local JKS and its verified backup were previously recorded as having the expected 1DBD... fingerprint. First reconcile the local JKS fingerprint and the KEYSTORE_BASE64 secret (and confirm alias jarvis-release) without sharing any secret data. Likely fault is a different JKS encoded in KEYSTORE_BASE64, but this is not yet proven.
- No new keystore was generated and no secret values were changed.
- Next action (requires user): On the phone, confirm the original file $HOME/jarvis-signing/jarvis-release.jks still reports SHA-256 1DBD3CC1113C79EA9D451F7356D472CA48E5C36C63E965783B8D687DF527C0DD for alias jarvis-release. If it does, update only the GitHub Actions secret KEYSTORE_BASE64 using a fresh Base64 encoding of that exact original JKS; do not change the expected fingerprint variable or expose passwords/contents in chat. Then re-run a corrected release process, accounting for the already-published source-only v0.1.0 release (the existing workflow's gh release create command is not idempotent and needs an intentional safe retry strategy).


## 13. Verified continuation update — 2026-12-01 (Persian command, voice preview, CI and release workflow)

- Application source checkpoint: `83001d289308fcff8a1e889c85525d26a460393e` on canonical branch `persian-support`.
- Changes since the prior checkpoint:
  - Expanded Persian command lexicon with common navigation, volume, media and device-control terms (including go/home, increase/decrease, stop, enable/disable).
  - Added Persian Bluetooth settings handoff recognition and expanded the safe toggle-request allowlist. Android does not permit Jarvis to silently toggle every protected system setting; for those requests it opens the relevant Android Settings screen and explicitly reports that the user must complete the toggle there.
  - Added regression assertions for Persian Bluetooth, home navigation, volume decrease and media pause commands.
  - Fixed the embedded model download button so it respects the user's mobile-data permission instead of unconditionally allowing a roughly 1 GB download over metered data.
  - Changed the voice preview sample to use Persian or Hindi text when that command language is selected, so the preview actually exercises the selected TTS language.
  - Fixed Release workflow checkout to build from the selected release tag, including manual dispatch against an existing tag. This prevents a manual release run from accidentally building the selected branch while publishing assets to an older tag.
- CI run #42: [46521636969](https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46521636969), exact source SHA `83001d289308fcff8a1e889c85525d26a460393e`, conclusion **success**.
  - Debug APK build and ABI validation succeeded.
  - Unit tests: **258 tests, 0 failures, 0 errors, 0 skipped** across 43 suites.
  - Android Lint: **0 errors, 29 warnings**.
  - Artifacts: `jarvis-debug-apk` ID `15428685167`; `test-and-lint-reports` ID `15426519812`; `screenshots` ID `15428805257`.
  - Extracted APK SHA-256:
    - ARM64: `549e65f2ac6d2b8338629c03984f96956f1008772eeafbf3ec3273fd9fe2b1fb`
    - ARMv7: `2fc4ced0798ae895ac1b10d81b789d4d2e7321e44125ac582831861a5f5f529c`
    - Universal: `948d8a8099e91f56fc558d48015c1d8918a80064c23c18aa9381918b901f7089`
    - x86_64: `91df6fa887aaba4388e212bda961d16dbcd74f94ceac2dae714a95a1f418e09d`
  - The exact ARM64 APK includes `libllama_server.so` and sherpa-onnx libraries. CI restored cached native runtime outputs; the native runtime build step was skipped, so this run is not evidence of a fresh native rebuild.
- CI run #41 failed only because a new test incorrectly expected a Bluetooth off request to produce `toggleRequested=false`. The app intentionally opens Android Settings for protected toggles and returns `toggleRequested=true` for both on/off requests; the test was corrected. Run #42 then passed.
- CI workflow now ignores push-only changes to `PROJECT_STATE.md` and `FUTURE_IDEAS.md` so checkpoint updates do not waste a full Android build. Workflow config commit: `08de9ef1503283942f307cef52595fbeda51db4f`. Its verification run #43 is pending at this checkpoint update.
- Release remains blocked on the signing identity mismatch from Release attempt #1:
  - Actual certificate used by the current `KEYSTORE_BASE64` secret: `EA7A4697788A775F777A441D357337276E34D49B173A1B477A9603D664D0551F`.
  - Expected permanent signer fingerprint: `1DBD3CC1113C79EA9D451F7356D472CA48E5C36C63E965783B8D687DF527C0DD`.
  - Do not change the expected fingerprint to match the wrong key. The user must verify the original local `jarvis-release.jks` (alias `jarvis-release`) and update only the GitHub Actions secret `KEYSTORE_BASE64` with a fresh Base64 encoding of that exact keystore. Never expose keystore data or passwords in chat.
  - The next release should use a new tag (e.g. `v0.1.1`) on the current verified source; do not rebuild the old `v0.1.0` source tag as if it contained these fixes.
- No physical-device install or Persian ASR/TTS, accessibility, backup/restore or update-signature test has been performed. The user has an earlier Debug installation and a downloaded local model; before uninstalling a differently signed Debug APK, export a Jarvis backup with **include models enabled** and verify the archive. The backup implementation supports the `models`, `kokoro`, `kws` and `asr` directories up to a 2 GB total, but provider credentials are intentionally excluded and must be re-entered after restore.
- **Next action:** user verifies the original JKS fingerprint and updates only `KEYSTORE_BASE64` privately; then create a new release tag, build and verify signed APKs, and guide a backup-first migration to the permanent signer. In parallel, obtain real-device QA on the Poco X5 Pro; do not claim final completion before that test.


## 14. Verified continuation update — 2026-12-01 (Persian ASR default, script normalization and stable CI)

- Current application source head before this documentation update: `0c2c476996f14179aa1c2e346e707e2ef7812659` on `persian-support`.
- Additional Persian improvements:
  - Normalize Persian ZWNJ, Arabic Tatweel, Arabic Yeh/Kaf variants and Arabic vowel marks before token matching. This allows common ASR variants such as `واتس‌اپ`, `وای‌فای` and Arabic-Ya spellings of YouTube to resolve consistently.
  - Set the default speech language to Persian (`fa`) in this Persian-support build when no language preference has been saved. Existing explicit English or Hindi choices remain respected; the user can still change language in Settings.
  - Added regression tests for Persian ZWNJ and Arabic-script spellings, and a Settings test for the Persian default plus English/Hindi overrides.
  - Updated the Kokoro crash-fallback test to explicitly select English because that test validates the English Kokoro path; it must not depend on the Persian default.
- CI run #46: [46523969565](https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46523969565), source SHA `3dc6e02f8271b9828200817c254a6111a7d06790`, conclusion **success**. It verified Persian ZWNJ/Arabic script normalization: 258 tests, 0 failures, 0 errors, 0 skipped; lint 0 errors and 29 warnings.
- CI run #47 failed only because `CrashSafetyTest.kokoroFailingFallsBackAndStillFinishesSpeaking` assumed the default speech language was English. The app now correctly defaults to Persian, so the test was made explicit about selecting English for its Kokoro-specific scenario.
- CI run #48: [46525668466](https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46525668466), exact source SHA `0c2c476996f14179aa1c2e346e707e2ef7812659`, conclusion **success**.
  - Debug APK build and ABI validation succeeded.
  - Unit tests: **260 tests across 44 suites, 0 failures, 0 errors, 0 skipped**.
  - Android Lint: **0 errors, 29 warnings**.
  - Artifacts: `jarvis-debug-apk` ID `15428448145`; `test-and-lint-reports` ID `15429167783`; `screenshots` ID `15430600938`.
  - Extracted APK SHA-256:
    - ARM64: `1b137a1b579810db4476d4a32cd4b0e45f25dc871dd7ac1ef743e0b86541f865`
    - ARMv7: `941443354fab1e531089d53d3ab8a6e9dd7e551a7f495b5e3b27d7aa5c2f57c3`
    - Universal: `bd9dd86b6ef72a153b672b55acae0fc3bc0012a8584f3ab48d10dd86825e2388`
    - x86_64: `9dde9bc96d1a8b87403ad03a97ba1c5dad9861229c91559e3ca7149bdd0e4917`
- CI run #49 was also manually dispatched against the same exact source SHA `0c2c476996f14179aa1c2e346e707e2ef7812659` and completed successfully, independently confirming the same code state.
- Both #46 and #48 restored cached native runtime outputs; the native runtime build step was skipped. This is not a fresh native rebuild and does not replace physical-device execution checks.
- No real-device validation has been performed on the Poco X5 Pro. Do not claim Persian microphone recognition, Persian TTS voice availability, accessibility commands, local model inference or update migration are confirmed until tested on the device.
- Release signing remains the only known repository-side release blocker: CI's current `KEYSTORE_BASE64` secret produced certificate SHA-256 `EA7A4697788A775F777A441D357337276E34D49B173A1B477A9603D664D0551F`, while the intended permanent signer is `1DBD3CC1113C79EA9D451F7356D472CA48E5C36C63E965783B8D687DF527C0DD`. Keep the expected fingerprint unchanged. The user must verify the original local JKS and update only `KEYSTORE_BASE64` privately.
- Release workflow now checks out the selected release tag for both tag-push and manual-dispatch events. Once the signing secret is corrected, create a new tag (for example `v0.1.1`) on the current `persian-support` source; do not reuse old `v0.1.0` as though it contains these fixes.
- Migration safety: before uninstalling any older Debug build with a different signature, export a Jarvis ZIP backup with the **Include models** switch enabled and verify the archive. It can preserve the local Qwen model and model directories within the 2 GB backup limit. API/provider credentials are intentionally excluded and must be re-entered after restore.
- **Next action:** user verifies the original JKS SHA-256 and privately replaces `KEYSTORE_BASE64`; then create the new release tag, verify signed ARM64/ARMv7/Universal APKs, and proceed with backup-first installation and on-device Persian QA.


## 14. Verified continuation update — 2026-12-01 (CI runs #48 and #49, current APK artifact)

- Live canonical branch verified: `persian-support` at `0c2c476996f14179aa1c2e346e707e2ef7812659`. No application-source commits were made during this continuation.
- CI run #48: [46525668466](https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46525668466), push event, exact head SHA above, conclusion **success**. Debug APK build and ABI validation succeeded; unit tests and Android Lint succeeded; APK, reports and screenshots were uploaded.
- CI run #49: [46526369492](https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46526369492), manual `workflow_dispatch` event, same exact head SHA, conclusion **success**. This was a second verification build of the same source, not a new code change. APK, reports and screenshots were uploaded.
- Exact run #48 test report was downloaded and parsed: **260 tests, 0 failures, 0 errors, 0 skipped** (65.857 seconds total reported test time).
- Exact run #48 Android Lint report: **0 errors, 29 warnings**.
- Exact run #48 Debug APK artifact: `jarvis-debug-apk`, artifact ID `15428448145`, archive size 167,642,863 bytes. Extracted APKs and SHA-256:
  - ARM64: 34,000,948 bytes; `1b137a1b579810db4476d4a32cd4b0e45f25dc871dd7ac1ef743e0b86541f865`
  - ARMv7: 31,946,278 bytes; `941443354fab1e531089d53d3ab8a6e9dd7e551a7f495b5e3b27d7aa5c2f57c3`
  - x86_64: 36,373,505 bytes; `9dde9bc96d1a8b87403ad03a97ba1c5dad9861229c91559e3ca7149bdd0e4917`
  - Universal: 70,998,659 bytes; `bd9dd86b6ef72a153b672b55acae0fc3bc0012a8584f3ab48d10dd86825e2388`
- APK ZIP inspection confirmed native libraries are packaged for ARM64, ARMv7 and x86_64, including `libllama_server.so` and sherpa-onnx libraries. This verifies packaging only, not runtime execution on the phone.
- Run #48 native llama runtime build step was skipped because cached native outputs were restored; no fresh native rebuild was performed in this run.
- Run #49 artifacts: `jarvis-debug-apk` ID `15429342626`, `test-and-lint-reports` ID `15429352815`, `screenshots` ID `15429218193`. Run #49 passed, but its report archive has not yet been downloaded and parsed separately.
- Source review at the exact head confirms:
  - package/application ID: `com.jarvis.assistant`;
  - versionCode `1`, versionName `0.1.0`;
  - minSdk 26, targetSdk 35;
  - Persian is the tested default speech-language preference, with English and Hindi still selectable;
  - Persian recognition requests Android `fa-IR` recognition, and Persian output requests Android `fa-IR` TTS. Missing system Persian TTS falls back to the device default voice and records an error. Bundled offline ASR model remains English-only; offline Persian ASR/TTS is **not verified**.
- Release remains blocked: the last recorded release workflow signing mismatch is unchanged (CI used certificate SHA-256 `EA7A4697788A775F777A441D357337276E34D49B173A1B477A9603D664D0551F`, while the intended permanent signer is `1DBD3CC1113C79EA9D451F7356D472CA48E5C36C63E965783B8D687DF527C0DD`). Release `v0.1.0` still has no APK assets. Do not change the expected signer fingerprint to match the unintended key.
- No physical-device install or Poco X5 Pro functional test was possible in this session. Accessibility actions, background microphone, Persian ASR/TTS quality, local Qwen inference, backup/restore and update-signature migration remain unverified on device.
- **Next action:** (1) user privately verifies that the original local `jarvis-release.jks` alias `jarvis-release` has the intended `1DBD...` fingerprint and updates only the GitHub Actions `KEYSTORE_BASE64` secret if needed; (2) user installs the exact-head ARM64 Debug APK or performs backup-first migration if replacing a differently signed build; (3) continue source and on-device Persian QA, then prepare a new signed release tag (not old `v0.1.0`).


## 15. Live continuation verification — 2026-12-01 (branch head, CI #49 and Release failure diagnosis)

- Re-read this checkpoint from the live `persian-support` branch. Current branch head at verification time: `c118d8c6a8b45459ee4fdda30d85b75a2d9b06eb`.
- Compared `0c2c476996f14179aa1c2e346e707e2ef7812659...c118d8c6a8b45459ee4fdda30d85b75a2d9b06eb`: exactly two commits ahead, both modifying only `PROJECT_STATE.md` (55 added lines); no application source changes after the tested SHA.
- Live Actions listing shows latest CI runs are #49 and #48; no newer run appeared in the latest five-run listing.
- CI #49 (run ID `46526369492`) is completed with conclusion **success**, event `workflow_dispatch`, branch `persian-support`, exact application SHA `0c2c476996f14179aa1c2e346e707e2ef7812659`. Its build job and Debug APK, test/lint and screenshot artifact uploads all succeeded. Native model runtime rebuild was skipped because cached outputs were restored.
- Run #49 artifacts are live and unexpired at verification time:
  - `jarvis-debug-apk`, ID `15429342626`, archive size 167,642,847 bytes.
  - `test-and-lint-reports`, ID `15429352815`.
  - `screenshots`, ID `15429218193`.
  - Run #49 test report archive has not yet been downloaded and parsed; do not copy the #48 test count onto #49.
- CI #48 remains the parsed test evidence: 260 tests, 0 failures, 0 errors, 0 skipped; Android Lint 0 errors and 29 warnings. Its exact APK hashes and ABI checks are recorded in section 14.
- Release v`0.1.0` was rechecked through GitHub API and has **zero release assets**.
- Re-fetched Release workflow run #1 (`46486640474`) and its job logs. The live log excerpt shows `base64: error: invalid input` during the keystore decode command, and the job failed before the signed APK build, certificate verification and publishing steps. Therefore, the earlier statement in section 12 that this same run reached APK signature verification and reported a certificate fingerprint mismatch is **not supported by the currently retrieved run log**; treat the signer-mismatch diagnosis as unverified until a corrected release run produces an APK and reports its signer.
- The current release workflow decodes `KEYSTORE_BASE64` into a temporary JKS before running `assembleRelease`. The immediate repository-side release blocker evidenced by run #1 is malformed/invalid Base64 input (or an invalidly encoded secret); secret values cannot be inspected through this connection and must not be shared in chat.
- Required next action: on the user's device, verify the original local JKS alias `jarvis-release` has the intended SHA-256 fingerprint `1DBD3CC1113C79EA9D451F7356D472CA48E5C36C63E965783B8D687DF527C0DD`; only if it matches, freshly Base64-encode that exact file without line breaks and replace GitHub Actions secret `KEYSTORE_BASE64` privately. Do not change `RELEASE_SIGNER_SHA256` to an unverified fingerprint.
- After the secret is corrected, create a **new** release tag (e.g. `v0.1.1`) on the current `persian-support` source, not the old `v0.1.0` tag; build and verify signed APKs before publishing.
- Persian recognition still requests Android `fa-IR`; bundled offline Persian ASR/TTS remains unverified. No Poco X5 Pro runtime test has been evidenced. Backup-first migration and on-device QA remain outstanding.


## 16. Release verification parser correction — 2026-12-01

- Release attempt v0.1.2: run [46531039076](https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46531039076) completed **failure**. The signing prerequisite passed; Debug tests and lint passed; signed Release APK assembly passed for ARM64, ARMv7, x86_64 and Universal outputs.
- The verification step failed only because its sed expression expected `Signer #N certificate SHA-256 digest:`, while this Android Build Tools version emits `V2 Signer: certificate SHA-256 digest:`. The log's actual digest was `1dbd3cc1113c79ea9d451f7356d472ca48e5c36c63e965783b8d687df527c0dd`, matching the intended permanent signer. The prior assumption of a key mismatch is disproven for this run.
- Fixed `.github/workflows/release.yml` on `persian-support` in commit `e1c44c7c5442b635068f9a28bb6b0a0e239f02e6`. Digest extraction now matches the certificate SHA-256 line independent of signer prefix and normalizes separators/case.
- The existing tag `v0.1.2` still points to the old workflow commit; do not simply rerun it because tag checkout would use the old parser. Required user action: create a fresh tag `v0.1.3` at commit `e1c44c7c5442b635068f9a28bb6b0a0e239f02e6` using GitHub CLI. Once triggered, continue checking the Release run through APK verification and publication.
- No release APK has yet been published. Do not uninstall any existing app; backup-first migration and Poco X5 Pro runtime validation remain outstanding.


## 17. Release v0.1.3 verification follow-up (2026-12-01)

- Tag `v0.1.3` points to `e1c44c7c5442b635068f9a28bb6b0a0e239f02e6`; Release run `46533096639`.
- Signing prerequisites passed; Debug unit tests and lint passed; signed Release APK assembly passed for arm64-v8a, armeabi-v7a, x86_64, and universal.
- The APK signer SHA-256 verification progressed past the digest comparison, so the configured permanent signer matched. Release verification then failed because `apkanalyzer` was not on PATH (`command not found`); publication was skipped.
- Workflow fix committed to `persian-support`: `3d8f3fd981e9643c5ac7e72ed5563be99f755383`. The non-debuggable check now uses the Android build-tools `aapt dump badging` executable already located by the workflow, instead of assuming `apkanalyzer` is on PATH.
- The failed `v0.1.3` tag still references the prior workflow; create a fresh tag `v0.1.4` at commit `3d8f3fd981e9643c5ac7e72ed5563be99f755383` to run the corrected workflow. Do not uninstall any existing Jarvis installation. Device QA, backup-first migration, and Persian speech quality validation remain outstanding.


## 18. Release v0.1.4 test-runtime failure and CI resilience fix — 2026-12-01

- Release run [46533874445](https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46533874445), tag `v0.1.4`, completed **failure** during `testDebugUnitTest`; release APK assembly, signer verification and publishing were skipped.
- Test report summary: 260 tests completed, 26 failed. The failures shared Robolectric's `MavenArtifactFetcher` path and `java.io.IOException` while fetching Android framework runtime artifacts; the log did not expose a more specific HTTP status. This is evidence of a test-runtime dependency download failure, not 26 demonstrated independent application defects.
- The release workflow's Robolectric cache restore missed (`~/.m2/repository/org/robolectric` was not cached). The existing `actions/cache@v4` step does not persist the cache on a failed job by default.
- Updated `.github/workflows/release.yml` on `persian-support` in commit `80d369fad3d6ac71bb605b57202926257cd35483`: the test/lint command retries up to three times with a short delay, and an explicit `actions/cache/save@v4` step with `if: always()` persists Robolectric runtime artifacts even if tests fail. Genuine test failures still fail the release.
- The failed `v0.1.4` tag cannot pick up this workflow change because tag builds check out the tagged commit. A fresh tag must point to the updated branch head after this checkpoint commit. Then inspect whether tests pass from the warmed runtime cache; if not, diagnose the exact remaining failure rather than weakening or skipping tests.
- No APK has been published. Keep existing installation intact. After release, still require APK/manifest/signature/hash checks and backup-first installation/update validation on the Poco X5 Pro. Persian ASR/TTS quality and full feature acceptance remain unverified.


## 19. Persian conversation remediation — 2026-12-01

- Live canonical branch head before this update: `e273737dbbb5186dc69d851e5d95daf999ffecdc` (branch `persian-support`). Development remains on the canonical repository; no branch or repository was created.
- Version discrepancy resolved from live source:
  - Git ref `v0.1.5` resolves to commit `205580f187e522530bd5d26ac2140506ada5d30a`.
  - The Android Gradle configuration on `persian-support` still declares `versionCode = 1` and `versionName = "0.1.0"`. A tag named `v0.1.5` is therefore not evidence that the installed APK reports version 0.1.5.
  - The checkpoint at the tag's commit records the v0.1.4 Release workflow failure; no verified v0.1.5 APK asset was established through the available repository data. Do not equate tag name, Gradle app version, and published APK version.
- Source diagnosis:
  - `SystemVoice.speakReady` previously detected missing `fa-IR` TTS data and then explicitly called `setLanguage(Locale.getDefault())`, silently switching Persian output to the phone's default voice. This directly explains English speech despite a Persian speech-language selection.
  - `VoiceInput`'s bundled sherpa ASR model is explicitly English-only. `JarvisService` routes Persian recognition to Android `SpeechRecognizer` with `fa-IR`; this is service/device-dependent and is not an offline Persian ASR implementation. It also uses a one-shot recognition request rather than a persistent live stream.
  - `FastCommandRouter` already had English and Romanized-Hindi time patterns, but the Persian vocabulary did not normalize common forms such as `چنده`, `چند`, `است`, and `الان` into a recognized clock query. The clock executor did use Android's current `Date()`, but formatted its answer in English only.
  - Existing follow-up conversation is bounded (last three exchanges / ten-minute window) and listens for a short follow-up interval; it is not yet the fully persistent, interruption-capable Live conversation requested.
  - The embedded Qwen runtime is packaged in the app architecture, but source inspection cannot establish that the user's downloaded GGUF is intact, loaded, or producing inference on the Poco X5 Pro.
- Changes committed to `persian-support`:
  - `22bc71a`: fail closed when requested Android TTS language data is missing; do not silently fall back to another language; report the missing voice through `lastLanguageError`.
  - `502ce27`: normalize common Persian clock vocabulary in `Lexicon`.
  - `7225e3d`: recognize normalized Persian time questions in `FastCommandRouter`.
  - `a6ba116`: format system time as Persian text and Persian digits when the speech language is Persian; still reads the actual device clock.
  - `e273737`: add unit-test cases for four Persian clock phrasings.
- Validation:
  - The new parser tests are committed but have **not yet been executed in CI** in this continuation.
  - The combined commit-status endpoint returned an empty status list for the inspected head; this is **unverified**, not a pass.
  - No APK was built or installed in this work session. No physical-device TTS/ASR/local-inference or live-interruption test has been performed.
- Status classification:
  1. Implemented, automatic tests passing: **none newly claimed** (tests are committed; CI result pending).
  2. Implemented, physical-device verification pending: Persian TTS no-fallback behaviour; Persian clock parser and system-time response.
  3. Not yet completed: reliable Persian ASR validation; persistent live conversation/VAD tuning; real local Qwen model integrity/inference validation; complete Persian UI/RTL audit; on-device performance and battery measurements.
- Next action: verify CI for the new head and fix any real test failures; then implement and test the Persian TTS/clock behaviour in isolation, followed by the required Poco X5 Pro checks. Preserve the existing installation and user data.


## 20. Persian TTS error visibility — 2026-12-01

- Continued only on `persian-support`; latest application changes are now followed by a documentation checkpoint.
- Additional commits:
  - `036930e`: add a user-facing English fallback string for missing Persian TTS.
  - `bd5a5cf`: add the Persian translation for that message.
  - `990dc0d`: after a speech attempt, Jarvis checks the requested Persian TTS error and surfaces a localized status/notification instead of silently completing as though audio was played.
- Resource consistency check: default `values/strings.xml` and Persian `values-fa/strings.xml` each contain 277 unique string names, including the new error message. This is a structural check only; Android resource compilation remains pending.
- The chat system prompt was inspected and explicitly asks the model to reply concisely in the user's language, including Persian. The observed English voice issue is therefore in the TTS selection/fallback path, not an absent Persian instruction in the chat prompt.
- Validation remains pending: no Android Gradle build or unit test execution was possible from this environment (the public Git clone attempt could not resolve github.com); the GitHub combined-status endpoint returned no status entries for the inspected head. Do not mark the new tests or build as passing until a real CI run is observed.
- No APK build, install, or device-side test was performed. The TTS error handling and clock response require verification on the Poco X5 Pro, including a device with no Persian TTS voice and one with a Persian voice installed.
- Next action: obtain exact-head CI evidence, resolve any compilation/test failures, then proceed to device-side ASR/TTS and local-model validation. Keep the existing installation and data intact.


## 21. Persian date and TTS failure-path completion — 2026-12-01

- Additional changes on the same canonical branch:
  - `dd57c47`: normalize Persian date vocabulary (date, today, day and common spoken forms).
  - `cb8d0cb`: route common Persian date questions to the system date command.
  - `9cd2896`: add unit-test cases for three Persian date phrasings.
  - `d71ff01`: use Android ICU `PersianCalendar` to produce the Solar Hijri date from the device clock when Persian is selected.
  - `e00233c`: use Android ICU's timezone type for the Persian calendar.
  - `f99326b`: remove a duplicate date pattern.
  - `ac672c4`: report Android TTS initialization failure, not only missing language data.
  - `3d40302`: surface either missing `fa-IR` data or Android TTS initialization failure in the app status/notification.
- Static source checks:
  - The Persian clock/date phrases normalize into dedicated fast-command paths; they do not depend on the LLM's knowledge of the current time.
  - Persian time is read from the Android device clock and rendered with Persian digits.
  - Persian date uses Android ICU's Persian calendar and the device timezone.
  - The Persian chat prompt explicitly requests replies in the user's language.
  - Default and Persian string-resource files each contain 277 unique resource names.
- Test status: unit tests for the new Persian time/date routes are committed. **No build or tests have yet been observed passing**. The GitHub combined-status endpoint still returned no entries for the inspected head; the local checkout attempt was blocked by DNS/network access. Treat CI as pending/unverified.
- Device status: no APK was installed or changed. Real Persian TTS voice availability, Android speech recognition, time/date spoken output, Qwen inference, continuous conversation, interruption, RAM/thermal and battery behaviour all still require the Poco X5 Pro.
- Next action: obtain exact-head CI results and correct any build/test errors; only then proceed to the physical-phone checks. Do not remove the existing app or its data.


## 10. Persian speech engine — decision and implementation start (2026-12-01)

- User confirmed the product choices: voice character **Natural**; runtime architecture **Hybrid**.
- Canonical branch remains `persian-support`; no side repository or development branch created.
- Live branch before this work was `0b0a73c705531eace64e2e88adc3247899d62666`.
- Investigated current voice implementation:
  - Existing Kokoro backend downloads an English-only model (`kokoro-int8-en-v0_19`).
  - Persian currently routes to Android `SystemVoice(fa-IR)`; if the phone has no Persian voice, it now fails visibly rather than speaking English.
  - Existing ASR model is English Kroko through sherpa-onnx streaming; Persian is routed to Android `SpeechRecognizer(fa-IR)`.
  - Existing `Speaker` already has cloud voice support and local fallback boundaries, so a dedicated Persian local backend can be added without replacing the app's voice architecture.
- Found and fixed a pre-existing Kotlin compile error in `FastActionExecutor.kt`: Android ICU does not expose the imported `PersianCalendar` type as used here. Replaced it with `Calendar.getInstance(TimeZone, ULocale)` and `timeInMillis`.
  - Fix commit: `b60af3e1330b0c787e6e7e08e72225861f22a898`.
  - CI run #70 for that source commit: https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46542145020 — was **in progress** at checkpoint writing; inspect final result before relying on it.
  - Previous CI run #69 for source commit `3d40302dc401c586454a52b3a7e711c05ec36126` failed at `:app:compileDebugKotlin` due to the unresolved `PersianCalendar` import and cascading date-expression errors. Tests/lint did not run in that attempt.
- Added `docs/PERSIAN_SPEECH_ENGINE.md` in commit `a82748d040bfa0edca5b1859dae460811be531aa`.
- Technical model evaluation recorded there:
  - TTS primary candidate: Geode Ava-82M Persian ONNX INT8 (Apache-2.0 voice, separate MIT lexicon, approx. 114 MB model + Persian front-end assets). Must implement its documented 120k lexicon/front-end; raw Persian text cannot be passed directly as Kokoro phonemes. Reported memory/RTF are model-card numbers from Redmi Note 9 Pro, not Poco tests.
  - TTS comparison candidate: tiny-ava v2 (34.4 MB ONNX, CC-BY-4.0, requires its own G2P/runtime integration).
  - ASR primary candidate: Persian Zipformer-Transducer INT8 (approx. 110 MB, Apache-2.0, sherpa-onnx OfflineRecognizer). It is utterance-level, not streaming; Jarvis must capture bounded audio and decode off the audio thread. Author-reported WER varies by domain (18.75% Common Voice; 25.73% FLEURS).
  - Shenava models are retained as ASR benchmark alternatives, not selected blindly.
- No Persian speech model has yet been integrated, downloaded, or run on Android. Model revisions and SHA-256 values must be pinned before downloader implementation. No target-device speed/quality claim is verified.
- Next action: confirm CI #70 outcome; pin model revisions/assets/checksums; implement safe model download/install and Persian TTS front-end/backend; then implement bounded-utterance offline Persian ASR and hybrid routing with tests.



## 11. CI continuation after run #71 — 2026-12-01

- Live canonical branch head verified: `1d4f74ac76b70b1d5eb35f2c269f4b5bf7a1c094` (`persian-support`). This is six commits ahead of `a82748d040bfa0edca5b1859dae460811be531aa`; no other branch or repository was created.
- The missed CI run #71 is `46542223081` for `a82748d`. Debug APK assembly succeeded, but unit tests failed: **260 tests, 1 failure**. The failing test was `CloudVoiceTest.speakerUsesLocalVoiceForLegacyCleartextProfile` at line 207. Its expectation that an invalid legacy HTTP cloud endpoint should speak through a local fallback conflicted with the Persian fail-closed requirement (no silent fallback to a non-Persian/default voice).
- Follow-up work updated the test to assert the intended safe behaviour, retained the configuration error alongside the local engine error, and added a policy preventing Android's platform recognizer from being used in explicit Offline mode until a verified local recognizer exists for the selected language. The platform recognizer may transmit audio off-device; Offline mode must not silently cross that privacy boundary.
- Run #73 (`46543240475`) also failed while the fail-closed regression test was being refined. The subsequent final run #75 is the current exact-head evidence.
- CI run #75: [46545153784](https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46545153784), push event, exact head `1d4f74ac76b70b1d5eb35f2c269f4b5bf7a1c094`, conclusion **success**. Debug APK build and unit-tests/lint step passed; screenshots and reports uploaded. The test report artifact was downloaded and inspected: **261 tests, 0 failures, 0 ignored, 100% success**. Android Lint: **0 errors, 29 warnings**.
- Exact-head Debug artifact: `jarvis-debug-apk`, artifact ID `15438542058`, ZIP size 167,653,075 bytes; report artifact ID `15438223012`; screenshot artifact ID `15439420433`. Artifacts expire 2026-12-15. This is a Debug build, not a Release APK and not proof of device functionality.
- Native model runtime build steps were skipped because CI restored cached outputs; no fresh native rebuild is claimed.
- Source review at this head confirms:
  - Persian Android TTS still depends on an installed `fa-IR` system voice unless a compatible cloud voice is configured; missing language data now fails visibly instead of speaking English.
  - Existing bundled Kokoro model is English-only. The selected Geode Ava Persian ONNX voice and its Persian front-end/lexicon have **not** yet been integrated.
  - Existing bundled sherpa streaming ASR is English Kroko. Persian currently uses Android `SpeechRecognizer(fa-IR)` in Auto/Online mode; explicit Offline mode now refuses that platform route and displays a localized unavailable message. The selected Persian Zipformer OfflineRecognizer has **not** yet been integrated.
  - `docs/PERSIAN_SPEECH_ENGINE.md` records the Hybrid/ Natural decisions, candidate model limitations, and integration plan. Model revisions/checksums are not yet pinned.
- Status classification:
  1. **Implemented with passing automated tests:** current TTS fail-closed regression coverage; Persian language setting and platform-recognizer privacy policy; current branch CI build/tests/lint.
  2. **Implemented, physical-device verification pending:** Persian clock/date command path; Persian TTS missing-voice reporting; offline recognizer privacy guard.
  3. **Not completed:** local Persian ASR/TTS model integration; full persistent live conversation/VAD/interruption; real Qwen model inference validation; complete RTL/device audit; Poco X5 Pro performance, battery and thermal testing.
- Next engineering action: pin immutable revisions and SHA-256 checksums for Geode Ava assets and Persian Zipformer assets, verify the upstream front-end/test vectors, then implement the Persian TTS backend and bounded-utterance OfflineRecognizer behind existing voice interfaces. Do not claim Persian offline readiness or ask the user to reinstall until a verified build and a specific device test are ready.


## 12. Persian model pinning and sherpa compatibility gate — 2026-12-01

- Added a technical compatibility and asset-pinning section to `docs/PERSIAN_SPEECH_ENGINE.md`.
- Identified immutable candidate asset revisions:
  - Geode Ava-82M TTS: `b4c30e3d44ecd6e592c8b3c82290fd1d31a69578`.
  - Persian Zipformer INT8 ASR model assets: `e3f55d6364899ec4d3d627d7416b8e0168b9cb5b`.
- Verified SHA-256 values for the Ava INT8 ONNX and voice table, plus the Zipformer INT8 encoder, decoder and joiner. SHA-256 values for the required small text assets (`tokens.txt` and Persian TTS `lexicon.txt`) remain outstanding; no complete downloader manifest is claimed.
- Important runtime mismatch/gate: Jarvis pins sherpa-onnx Android AAR 1.13.8 (SHA-256 recorded in Gradle), while the Ava model card identifies sherpa-onnx 2.0.1 as its export target. Current upstream Kotlin TTS sources expose pre-tokenized `GenerationConfig.tokens`, but exact API compatibility with the pinned 1.13.8 AAR has not been proven. Do not wire the model or upgrade the native AAR until the exact tagged API and binary compatibility are verified.
- Persian Zipformer remains an utterance-level OfflineRecognizer candidate; it must not be inserted into the current English streaming recognizer path. Existing English wake-word detection remains independent.
- Status classification unchanged: model integration is **not implemented**; no Persian offline speech readiness or Poco X5 Pro performance is claimed.
- Next action: verify sherpa-onnx 1.13.8 tagged Kotlin API and compare with 2.0.1; obtain hashes for every small text asset; then make a tested dependency decision before implementing either speech backend.


## 13. sherpa-onnx runtime upgrade for Persian TTS API — 2026-12-01

- Fetched and compared the exact tagged Kotlin sources:
  - v1.13.8 `Tts.kt` did not contain `GenerationConfig.tokens` or `phonemeCodepoints`.
  - v2.0.1 adds both fields and retains `generateWithConfigAndCallback`, which is required for the Ava/Geode Persian phoneme frontend.
  - v1.13.8 already contained the needed utterance-level `OfflineRecognizer` / `OfflineStream.acceptWaveform` primitives for the planned Persian ASR route.
- Upgraded the app's pinned sherpa-onnx Android AAR to **2.0.1** in commit `108727f82f459a57504885899c3fdc1535e8e52c`. New AAR SHA-256 is `a8d09d1d32f3eb8520482c6d3d43fae674681c5b050385967c70a3c2c9bf0ee7`; Gradle still verifies the downloaded AAR before build.
- Updated optional real-engine test setup and recorded the matching Linux x64 native test JAR checksum.
- **Pending validation:** CI compile, APK packaging, unit tests and lint after the native dependency change. If any regressions appear, fix them or revert the dependency change rather than leaving a broken branch.
- **Not completed:** Geode Persian frontend/backend integration, Persian Zipformer OfflineRecognizer integration, all remaining model file checksums, and target-device tests. The dependency upgrade alone does not establish Persian speech readiness.


## 14. Tiny-Ava Persian frontend foundation — 2026-12-01

- CI run #83 (`46547196197`) passed after the sherpa 2.0.1 native-library path correction: Debug APK build, ABI validation, unit tests and lint all succeeded.
- Selected Tiny-Ava v2 as the leading Persian neural TTS candidate because its public Android implementation includes a Persian frontend and regression tests; Geode Ava remains secondary because its referenced frontend specification/test vectors were not found in the checked public repository.
- Added the Tiny-Ava Persian frontend source to Jarvis under `app/src/main/java/com/jarvis/assistant/voice/persian/`: text normalization, 84-symbol phoneme mapping, keyboard single-character pronunciations, Persian/English span splitting and WSOLA time stretching.
- Added frontend regression tests, an Apache-2.0 source license copy, third-party notices, and an immutable model manifest with exact source commit, model sizes and Git blob SHA-1 identifiers.
- Source model pin: `mallahyari/tiny-ava@e980a0c3e777c5a05566f32d86349985beef2255`. TTS and G2P asset URLs are fixed to this immutable revision.
- Frontend/manifest commit: `4cbb25272f7222af7e7b0079403e49bd65c63fc4`; follow-up fix for Kotlin URL interpolation and manifest tests: `e9dd2e67ff82f0a59f407640b4f9bc38b684c4e4`.
- **CI #85 passed** (run `46548505951`): Debug APK build and ABI validation succeeded; **272 unit tests passed, 0 failures, 0 errors, 0 skipped**; Lint reported **29 warnings and 0 errors**. The report artifact is `15440057132`; the debug APK artifact is `15439902151` (166,722,700-byte ZIP, SHA-256 `e9412820713e2bf273c11197d472d3fd84b323ae5ab1aaba1326d636a2d14ebd`). Artifacts expire 2026-12-15.
- **Implemented and CI-compiled, but not yet runtime-validated:** ONNX Runtime Java API dependency, Tiny-Ava G2P/TTS inference backend, Git-blob SHA-1 verifier, verified atomic model downloader, and revision marker.
- **Still pending:** connect the backend to Speaker, add Settings/onboarding download and voice-selection UI, run actual Tiny-Ava inference with the downloaded model on Android/Poco X5 Pro, integrate Persian offline ASR, and perform device quality/performance tests.
- Next: connect Speaker and Settings UI, then validate real model inference on the phone. Preserve Kokoro for English and route Persian spans to Tiny-Ava. After TTS, integrate the pinned Persian Zipformer OfflineRecognizer for speech input.

- CI #85 result URL: https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46548505951
- Current frontend/manifest code head tested by CI: `e9dd2e67ff82f0a59f407640b4f9bc38b684c4e4`. Checkpoint-only commit after that: `0a55c7c4bf32c1c6dc098afb134a15b8ae1c6b56` (no application-code changes).


## 15. Tiny-Ava ONNX backend and verified downloader — 2026-12-01

- CI run #89 (`46550239589`) passed after fixing the ONNX Runtime Java artifact version and ABI packaging.
- Debug APK build passed and the ABI checker confirmed only `arm64-v8a`, `armeabi-v7a`, and `x86_64` in the universal APK and split APKs.
- Unit tests: **274 passed, 0 failures, 0 errors, 0 skipped**. Lint: **29 warnings, 0 errors**.
- Debug APK artifact ID: `15441056997`, ZIP size 167,206,652 bytes, SHA-256 `9e051bc2dacb59e4a4645093f8c3f9af82dddaa6b09a1de5b24b20859ed8e1c2`. Reports artifact ID: `15439478963`. Screenshots artifact ID: `15440548048`. All expire 2026-12-15.
- Maven Central does not publish `onnxruntime-android:1.28.2`; Jarvis uses the published 1.28.0 Java API and prefers sherpa-onnx 2.0.1's 1.28.2 native `libonnxruntime.so`. This patch-level JNI compatibility is still pending real inference validation.
- Added the Tiny-Ava inference backend with ByT5 G2P encoder/decoder, TTS ONNX session, 24 kHz output, speed adjustment, shared AudioOut playback, cancellation and idle native-session release.
- Added Git blob SHA-1 verification and tests for known Git object hashes. Model downloads are staged, size/hash-verified, and installed atomically with a revision marker.
- Current application-code commit tested by CI: `0ed70c04127aeeeff48289eaaed14ebd72002a7e`. Checkpoint updates after it do not change app code.
- **Important boundary:** CI verifies compilation, APK packaging, ABI layout and unit tests; it does not download the model, execute neural inference, or prove Persian audio quality on the Poco X5 Pro. The engine is not yet connected to Speaker or Settings UI, so do not treat this APK as the completed Persian voice release.
- Next: integrate Speaker routing (Tiny-Ava for Persian, Kokoro for English), add the model download/voice selection controls, then perform real on-device inference and latency/quality checks before implementing Persian offline ASR.
- CI URL: https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46550239589


## 16. Persian ASR model resources and continuous capture — 2026-12-01

### Version and branch reconciliation

- GitHub has a published release/tag \`v0.1.5\` pointing to commit \`205580f187e522530bd5d26ac2140506ada5d30a\` on the master line.
- The development branch \`persian-support\` is descended from that tag and has advanced substantially; at this checkpoint it is 84 commits ahead and 0 behind. No tag or master commit was changed.
- Gradle \`versionName\` is still \`0.1.0\` both at the v0.1.5 tag and on the development branch. Therefore \`v0.1.5\` is the GitHub release/tag label, not the current Gradle app version. Do not describe the current branch APK as v0.1.5. Reconcile app versionName/versionCode only as part of a deliberate future release decision.

### Persian ASR resources

- Added \`docs/PERSIAN_ASR.md\` and pinned the Persian Zipformer Transducer INT8 model to \`ramin-mahmoodi/persian-zipformer-asr@e3f55d6364899ec4d3d627d7416b8e0168b9cb5b\`.
- The four required files total 115,757,880 bytes (about 110.4 MiB). Encoder, decoder and joiner are verified by pinned LFS SHA-256; \`tokens.txt\` is verified by Git blob SHA-1.
- Added a resumable, integrity-checked downloader. Interrupted \`.part\` files are retained; HTTP Range is used on retry; if the host ignores Range, the partial is restarted cleanly. Files are staged and verified before the previous installation can be replaced.
- Added a Persian offline ASR download row to Settings and Persian/Hindi strings for the model status and privacy behavior.
- Added the sherpa-onnx 2.0.1 \`OfflineRecognizer\` wrapper and connected it to the existing single microphone owner. Persian commands use buffered wake-to-command audio from the same 16 kHz stream; endpoint silence is 2.4 seconds, maximum utterance is 30 seconds, and native decode runs off the microphone/UI thread.
- Added Persian text normalization and wake-prefix cleanup.

### CI evidence and current status

- Run #124 (\`46608305924\`, commit \`33e9f62f\`): Debug APK build succeeded; **281 unit tests passed, 0 failures, 0 errors, 0 skipped**. Lint failed with 10 MissingTranslation errors, all for Persian voice/ASR labels in Hindi resources.
- Added all 10 missing Hindi strings in commit \`976b511360d5d9e4dbaabec843dddef021e6e3cb8\`. CI run #125 (\`46609009781\`) is currently validating that fix.
- The debug APK artifact from #124 was produced for CI validation only; it has not been installed on the user's phone. No release or tag was created.
- The model binaries have **not** been downloaded into the repo or verified on the Poco. The app-side downloader is implemented; device download/load/transcription still require real-device validation.

### Status classification

1. **Implemented with automated coverage:** immutable Persian ASR asset manifest; file integrity checks; resumable Range downloads; restart-on-200 behavior; Persian text and wake-prefix cleanup; sherpa API compile; Hindi resource coverage added. Run #124's 281 unit tests passed.
2. **Implemented but device validation pending:** Persian OfflineRecognizer load path; same-microphone utterance capture and bounded endpointing; Settings download control; Tiny-Ava Persian TTS backend/routing; Persian clock/date routing. No actual Persian model inference or Poco performance is claimed.
3. **Not completed:** CI #125 green result; actual Persian ASR/TTS model downloads and native inference on Poco X5 Pro; Persian barge-in while TTS is speaking; partial streaming ASR; end-to-end live conversation validation; Qwen2.5-1.5B real inference validation; complete RTL/localization audit; battery/thermal/latency tests.

### Next actions

1. Confirm CI #125 build, all unit tests and lint.
2. After CI is green, prepare a controlled device test path for the Persian ASR and Tiny-Ava model downloads. Do not ask the user to delete/reinstall the currently installed app.
3. Validate real model load and a short Persian utterance on Poco X5 Pro; capture latency, memory and recognition output.
4. Then address Persian barge-in and persistent conversation behavior. Keep the existing English wake-word and streaming ASR paths intact.


## 17. CI recovery and Persian ASR integration checkpoint — 2026-12-01

- Recovered the live branch after interrupted work. Current source head before this checkpoint: `7ed15d60a4fda24a4c5779f82f265f23b4c12e92` on `persian-support`. No other branch/repository was created and `master`/the published `v0.1.5` tag were not changed.
- CI #125 (`46609009781`) failed at lint, not at Kotlin compilation or unit tests. The actionable errors were invalid/missing format placeholders in the Hindi translation of `tiny_ava_slow` while SettingsFragment passed a speed argument. Corrected the resource entry; subsequent CI #127 validates the corrected tree.
- CI #127 (`46609913530`) on source head `7ed15d60a4fda24a4c5779f82f265f23b4c12e92` completed successfully:
  - Debug APK build: success.
  - ABI packaging check: success; debug APK variants include `armeabi-v7a`, `arm64-v8a` (and the configured x86_64 universal/split packaging).
  - Unit tests: **281 passed, 0 failures, 0 errors, 0 skipped** (51 test suites).
  - Lint: **0 errors, 29 warnings**.
  - Artifacts: debug APK ID `15468265219`; test/lint reports ID `15468490439`; screenshots ID `15468665298`. These are CI artifacts, not a release and not installed on the user's phone.
  - Run URL: https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46609913530
- Persian ASR work now present on the branch: immutable model manifest and integrity-checked resumable downloader; Settings download entry; sherpa-onnx 2.0.1 OfflineRecognizer wrapper; shared microphone capture path with bounded utterances (2.4 s trailing silence, 30 s maximum); off-thread decode; Persian orthography and wake-prefix cleanup. Automated coverage compiles this path and covers the downloader/manifest/text helpers.
- **Important test boundary:** CI does not download the 110.4 MiB ASR assets, instantiate the recognizer with real files, decode real Persian speech, or measure Poco X5 Pro performance. These are still device/runtime validation tasks. Do not mark Persian offline speech as fully verified.
- Status:
  1. **Implemented with automated coverage:** downloader integrity/resume behavior; pinned model metadata; Persian post-processing and wake-prefix cleanup; OfflineRecognizer API compile; Settings/resource wiring; CI #127 green with 281/281 tests and lint 0 errors.
  2. **Implemented, device validation pending:** real ASR model download/install/load/inference; Tiny-Ava TTS real model inference and spoken output; continuous Persian utterance capture and endpointing on device; Persian clock/date commands on device.
  3. **Not completed:** verify Qwen2.5-1.5B real local inference and multi-turn context; Persian barge-in/echo behavior during TTS; end-to-end live Persian conversation; complete RTL/accessibility audit; Poco latency, memory, battery and thermal validation; update/install preservation test.
- Next engineering step: review the full microphone/voice state machine for lifecycle and barge-in races, add focused automated tests where possible, then prepare a controlled device test path for downloading and validating the pinned ASR and Tiny-Ava models. Do not ask the user to uninstall or clear app data.


## 18. Live recovery and source audit — 2026-12-01 (verified from GitHub)

### Canonical branch and version reconciliation
- Live `persian-support` branch head at audit time: `d265d54a8b83747ba4bf458b683c834cd1c0e71b`.
- Latest source commit: `fix: prevent cancelled Persian utterances from entering ASR decode`. It invalidates a stale Persian capture before decode and re-checks the session token atomically before accepting the utterance.
- The supplied `238947fe` checkpoint is a real earlier commit (`238947fe283eb1fff6982de6837d10a01b15a33e)) that makes Persian ASR executor enqueue/release lifecycle race-safe. It is not the current branch head.
- CI run #138: [46613176847](https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46613176847), exact head `d265d54a8b83747ba4bf458b683c834cd1c0e71b`, push event, conclusion **success**. Debug APK build and `testDebugUnitTest lintDebug` succeeded. Cached native runtime outputs were restored; native runtime build step was skipped.
- Exact-run reports artifact: `test-and-lint-reports`, ID `15467968786`; parsed XML totals: **285 tests across 52 suites, 0 failures, 0 errors, 0 skipped**. Android Lint report: **29 warnings**, CI step successful. Debug APK artifact ID `15469087818` (ZIP size 167,307,821 bytes), not installed on the target phone.
- Non-blocking workflow warnings include `actions/setup-java@v4` deprecation and Node 20 action-runtime deprecation. These are maintenance work, not test failures.
- The user-reported CI #129 / 281 tests is now stale relative to the live branch: current verified push run is #138 / 285 tests.
- The branch API reports `master` at `e4a892a4ff115a442d1aedb943ea901b05a27277`. The development branch is **158 commits ahead and 1 behind master** (diverged); the single master-side commit is documentation-only and has not been merged. Do not merge or alter `master`.
- Tag `v0.1.5` still points to `205580f187e522530bd5d26ac2140506ada5d30a`; `persian-support` is **98 commits ahead, 0 behind** that tag. The tag is a historical release label, not the current app version. Current Gradle `versionName` remains `0.1.0` and `versionCode` remains `1`.

### Source audit findings
- `Speaker` routes Persian text to Tiny-Ava when its model is installed; otherwise it attempts Android `fa-IR` TTS. `SystemVoice` explicitly checks `TextToSpeech.setLanguage` and does not speak through an unrelated default voice when Persian is unavailable; it records a visible language error. The Tiny-Ava error path also attempts the explicit `fa-IR` system voice, not English.
- Persian clock/date commands already have a fast, model-independent route. `Lexicon` normalizes Persian time phrases; `FastCommandRouterTest` covers `ساعت چنده`, `الان ساعت چنده`, `ساعت چند است`, and `ساعت رو بگو`. `FastActionExecutor` reads `Date()` / Android ICU calendar and constructs Persian digits. This proves source/test coverage only, not that the installed APK or microphone path actually reaches the route or that audio is emitted.
- `VoiceInput` owns a single AudioRecord stream; Persian offline ASR buffers bounded utterances and uses a session gate to reject stale/cancelled turns. English wake-word/streaming recognition remains separate. The code uses Android acoustic echo cancellation when enabled and a speech-vs-echo barge-in recognizer. Real-world false-interruption, echo and power behaviour remain unverified.
- `app/build.gradle.kts` currently declares `versionName = 0.1.0`, `versionCode = 1`, and the configured three ABIs. Do not change version metadata or create a Release during the active Persian conversation repair.
- The current `values/strings.xml` is English source and `values-fa/strings.xml` provides Persian translations; `supportsRtl=true` is set. A complete screen-by-screen RTL/accessibility/localization audit has not been performed.

### Status classification
1. **Implemented with automated coverage:** Persian ASR downloader/manifest/integrity helpers; Persian text normalization; Tiny-Ava frontend/model manifest and backend compile path; Speaker routing and explicit Android Persian TTS language check; Persian fast-clock/date parser; stale Persian ASR session rejection; CI #138 with 285/285 tests and Lint 0 errors.
2. **Implemented but real-device validation pending:** actual Tiny-Ava download and neural inference; Persian Zipformer download/load/decode; spoken fa-IR fallback/error visibility; clock/date spoken response through the installed APK; continuous listening, echo cancellation and barge-in; Qwen local model download/load/inference; model RAM/thermal/latency on Poco X5 Pro.
3. **Not completed:** confirm the user's installed APK build SHA/commit; full microphone → Persian ASR → conversation → LLM → Persian TTS flow; sustained multi-turn live conversation; verify interruption/re-listening on device; full RTL/accessibility audit; resource/battery measurements; update-signature/data-preservation test.

### Next action
- Do not infer that the source-level clock or TTS code is the cause of the reported installed-app behaviour. First compare the installed APK build/version with the current branch artifact and use focused device diagnostics for `speechLanguage`, selected voice engine, Tiny-Ava model installation/inference, `Speaker.lastError`, and fast-command routing. Continue source fixes only where a reproducible defect is established. Do not ask the user to uninstall or clear app data.


## 19. Persian barge-in VAD implementation — 2026-12-01 (CI pending)

- Application-source commit: `6d569267297d5d2ecfb1f47fe769e16c8a4c7b2d` — `fix: detect Persian speech barge-in with echo cancellation`.
- Updated:
  - `app/src/main/java/com/jarvis/assistant/voice/VoiceInput.kt`
  - `app/src/main/java/com/jarvis/assistant/service/JarvisService.kt`
  - `app/src/main/java/com/jarvis/assistant/voice/VoiceSessionGate.kt`
  - `app/src/test/java/com/jarvis/assistant/voice/VoiceSessionGateTest.kt`
- Root cause: the previous barge-in gate required the bundled English streaming recognizer (`voice.canTranscribe`). Persian utterances were therefore not reliably detectable when only the Persian utterance-level recognizer was available.
- Added `BargeInVad`: a conservative three-consecutive-frame speech-onset detector with a noise-adaptive threshold. It is used only for Persian when the verified Persian ASR bundle is installed and Android acoustic echo cancellation is available and actually enabled. The existing transcript-comparison/stop-keyword path remains intact.
- On Persian speech onset, recent microphone pre-roll is retained and passed into the existing Persian ASR capture session after Jarvis stops speaking. This does not create a second microphone owner.
- Added four unit tests covering consecutive-frame thresholding, quiet-frame reset, adaptive noise threshold and explicit reset.
- Push CI run #139: [46615001411](https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46615001411), exact source commit `6d569267297d5d2ecfb1f47fe769e16c8a4c7b2d`. At the time this checkpoint was written, the workflow was still **in progress** at `Build debug APK`; test/lint results are not yet known. Do not mark this fix CI-verified until the run completes.
- Status:
  1. **Implemented; automated tests added; CI pending.** VAD helper and state integration are committed.
  2. **Device validation pending.** Actual Poco X5 Pro echo cancellation, false-trigger rate, interruption latency, preserved Persian pre-roll and resume-after-reply have not been measured.
  3. **Not completed.** Full Persian Live conversation, end-to-end ASR/LLM/TTS, and real-device reliability remain outstanding.
- Next action: verify CI #139 build, unit tests and lint; fix any failure. Then prepare a safe device-test path that does not uninstall or clear data from the currently installed app.


## 20. CI #139 verified — Persian barge-in VAD — 2026-12-01

- CI run #139: https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46615001411
- Exact application-source commit tested: `6d569267297d5d2ecfb1f47fe769e16c8a4c7b2d` (`fix: detect Persian speech barge-in with echo cancellation`).
- Workflow job `build`: **completed / success**. Debug APK assembly and the APK ABI-check command succeeded; `testDebugUnitTest` and `lintDebug` both completed successfully; all three artifact uploads succeeded.
- Exact-run unit-test XML parsed from artifact `test-and-lint-reports` (ID `15470326453`): **289 tests across 53 suites; 0 failures, 0 errors, 0 skipped**. This includes the four `BargeInVadTest` cases.
- Android Lint report: **29 warnings, 0 errors**. Warnings are non-blocking and remain maintenance items.
- Native llama runtime build step was **skipped** because the workflow restored the existing runtime cache. This run does not claim a fresh native runtime rebuild.
- Artifacts (available at checkpoint time; expire 2026-12-15):
  - Debug APK archive `jarvis-debug-apk`, ID `15468014997`, ZIP size 167,314,710 bytes, ZIP SHA-256 `d27453a80e20da18d54be319a54fba0b08bc70ee8f17a5aaeaccc2cc8c966aff`.
  - Reports `test-and-lint-reports`, ID `15470326453`, ZIP SHA-256 `9d763ab9d68005a2c835a42c2c8c5b52f398017c164d0ba6ff8cfc9ff82d2a30`.
  - Screenshots ID `15470331677`, ZIP SHA-256 `d9af8c8d7329694fc8048229fd58d1d40fb2490f8131e63299f9123f3dfc97df`.
- Downloaded and inspected the exact-run APK archive. It contains ARM64, ARMv7, x86_64 and Universal APKs. ABI inspection of the extracted APK contents confirms the ARM64 split contains `arm64-v8a`, ARMv7 contains `armeabi-v7a`, x86_64 contains `x86_64`, and Universal contains all three. SHA-256:
  - ARM64: `a008ec9faae30c3857fc196bf479ad0af6e41dbcb163cdccf13e6655681bea87` (33,970,892 bytes).
  - ARMv7: `0ca94b111941d6b4c84c4fd431112f3079707a7b27cb9b7be80cd49425d8b7a4` (31,951,656 bytes).
  - Universal: `569dd8981448070b915f9c23411159202eb8845660060f4d2649101d1d286e9c` (70,682,840 bytes).
  - x86_64: `b41744bc7653ed360b66168fc3b28341bfd44dfe6306da4d7e0436372fd00759` (36,374,846 bytes).
- Current `persian-support` branch head is documentation-only commit `c18af0885f8012c020b55eb97f478837a707768f`, one commit ahead of the CI-tested source SHA; its diff changes only this checkpoint file. The CI workflow ignores pushes that change only `PROJECT_STATE.md` and `FUTURE_IDEAS.md`.
- Source build configuration at the tested head: package `com.jarvis.assistant`, versionName `0.1.0`, versionCode `1`, minSdk `26`, targetSdk `35`; configured ABIs are `arm64-v8a`, `armeabi-v7a`, `x86_64`.
- This is a **Debug** artifact, not a Release. No Release signing certificate or signer fingerprint was inspected; no Release APK was built. No install or runtime test was performed on the Poco X5 Pro. Do not advise replacing the existing installation until signing compatibility/data-preservation is established.
- Non-blocking warnings observed: `actions/setup-java@v4` deprecation and Node 20 action-runtime deprecation for GitHub Actions dependencies.
- Status:
  1. **Implemented and CI-verified:** Persian speech-onset VAD integration; four focused VAD tests; 289/289 unit tests; APK assembly and three-ABI packaging check; lint with 0 errors.
  2. **Built but not device-verified:** exact-run Debug APK and Persian barge-in path.
  3. **Still outstanding:** physical Poco validation of AEC availability/activation, false interruption rate, interruption latency, preservation of Persian pre-roll, ASR decode after interruption and resumption; full end-to-end Persian ASR → LLM → TTS; Qwen/Tiny-Ava/Zipformer real inference and performance; Release signing/update compatibility; complete RTL/accessibility and battery/thermal checks.
- Next action: prepare a safe, non-destructive Poco X5 Pro test of this exact Debug build and capture the installed app/build identity first. Do not uninstall or clear app data. Then validate Persian barge-in and the complete Persian conversation path before moving to Release signing.


## 21. CI #142 verified — clean Native Runtime rebuild — 2026-12-01

- Canonical development branch: `persian-support`. CI #142 tested commit `9bc8c86e0be65bb8008963fb33b5e8da98b0ee75` (`ci: fix native runtime ABI lock parsing`).
- Run: https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46618720796
- Run ID `46618720796`; build job ID `142542509439`; conclusion **success**.
- This run proves a real clean native build, not a cache-only restore:
  - The native runtime cache restore step completed, but the build step ran with `NATIVE_CLEAN_BUILD=true`.
  - The build script therefore deleted the restored llama.cpp work tree, provenance manifest and all three existing `libllama_server.so` outputs before compiling.
  - Logs show a fresh clone/checkout of pinned llama.cpp commit `bee23322f1baa3d2dd16b8339bed6aff4a8eb663`, followed by CMake compilation/linking for all three ABIs.
  - Fresh output sizes: arm64-v8a **11,992,416 bytes**; armeabi-v7a **8,436,008 bytes**; x86_64 **13,585,688 bytes**.
  - The provenance/ELF validator passed all three outputs. SHA-256 values:
    - arm64-v8a: `84998fcdb3cfa64e408ca57e2a7cb819871d36628fde00ec968833258c795ba1`
    - armeabi-v7a: `f359b5a99740b8460c624801da83edd54649c920cd6f53a11a51a820a5079bf8`
    - x86_64: `21981793086e0ae32fd4ee204e959e4840a4d346dae73591f907a3c684d8cb10`
  - The validator confirmed ELF class/machine, PIE (ELF DYN), executable bit, SHA-256, pinned source/toolchain provenance, and only the expected system shared libraries (`libc.so`, `libdl.so`, `libm.so`).
- CI build also succeeded: Debug APK build and ABI packaging validation; unit tests; Android Lint; all artifact uploads.
- Exact-run reports artifact `test-and-lint-reports`, ID `15472958164`, was downloaded and parsed: **289 tests across 53 suites; 0 failures, 0 errors, 0 skipped**.
- Exact-run Android Lint baseline: **29 warnings, 0 errors**. The report's 17 warning classes were subsequently triaged in `docs/CI_LINT_AUDIT.md`; three commits after the tested SHA apply source/configuration remediation. The audit deliberately retains `OldTargetApi` (targetSdk 35 pending Android 16/API 36 device validation) and a narrow `StaticFieldLeak` annotation (the singleton stores only applicationContext). The remediation is committed but was not part of CI #142 and must not be called CI-verified until the current branch head passes a new run.
- Exact-run artifacts (available at checkpoint time; expire 2026-12-15):
  - Debug APK archive `jarvis-debug-apk`, ID `15473700365`, ZIP size 167,314,382 bytes, ZIP digest `sha256:48196a1559ea453b83a8067c118fe1d222349ffa4a52631ed56a33331de104c4`.
  - Reports `test-and-lint-reports`, ID `15472958164`, ZIP digest `sha256:e1bdc6ad38222802c3f76862f7b28ec0ea7ec68e3589c777f6f93ce7cdbecac9`.
  - Screenshots ID `15472568823`, ZIP digest `sha256:7b3277ceb156b49082c53d46067a048c1605c44d7f9bbfaa78430606ddb8ce5f`.
- The Debug APK ZIP was downloaded and inspected. Individual APK SHA-256 and sizes:
  - ARM64: 33,970,700 bytes; `37d6a83c1cc287096f9af2137345090e15de51b44aa962e96e0a1fabfdcc3f7e`.
  - ARMv7: 31,951,528 bytes; `aa8d9f5c2f3eed293f851e09d5a0c571134c54ecddcc7a179ca97652a91dcbd0`.
  - Universal: 70,682,580 bytes; `468b9f8b0a2e8d68bb56b48f77ba429caae77d5a9578671e32dbf31554898fb4`.
  - x86_64: 36,374,910 bytes; `f2fc25a4a89e6e195365be6873c2ad7e2af85fced7145c6d723ac920179be5e1`.
  - All three `libllama_server.so` entries extracted from the APKs match the exact fresh-build SHA-256 values above, including the three-ABI Universal APK.
- Non-blocking warnings remain in the native toolchain (upstream CMake deprecation / compiler warnings) and GitHub Actions Node 20 deprecation notices. The build is green; these are maintenance items, not evidence of failed compilation.
- This is a **Debug** build. The artifact ZIP digest is not an individual APK checksum. No APK was installed or functionally tested on the Poco X5 Pro in this run. No Release was created and signing/update compatibility remains unverified.
- Branch reconciliation after CI #142: `persian-support` is now **5 commits ahead, 0 behind** the tested SHA. Three pre-existing follow-up commits modify the CI/release workflows, Gradle/dependency configuration, manifest/resources and the warning locations listed in `docs/CI_LINT_AUDIT.md`; two subsequent commits update this recovery checkpoint. Current branch head: `21eeff02d8847c8e8138f89a2ab18a8f50be298c`. The CI workflow was upgraded to current action majors and now exposes `workflow_dispatch` input `clean_native` (default false).
- **Next engineering action:** run CI on the current `persian-support` head with `workflow_dispatch` and `clean_native=true`, then parse its exact test/lint artifacts. This is required to prove the three-commit lint cleanup and new workflow; CI #142 alone cannot prove them. Do not create a release or claim device validation.


## 22. Persian model integrity and download preflight — 2026-12-01

### Live source and CI verification

- Canonical branch: `persian-support`.
- Historical application-source head at CI #149: `7f9ea4b4d5ece645e602f237ad88040f5fdf91cb`; superseded by Sections 23–24 below.
- Commit `36638f64cea0580f6f4434c46cfdfe08d0d94731`: `fix: reverify Persian speech model integrity before inference`.
- Commit `7f9ea4b4d5ece645e602f237ad88040f5fdf91cb`: `fix: preflight Persian model storage and verify staged installs`.
- CI #148: [run 46631609533](https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46631609533), exact SHA `36638f64cea0580f6f4434c46cfdfe08d0d94731`, conclusion **success**.
  - Debug APK build and ABI check succeeded.
  - Exact-run report artifact `test-and-lint-reports`, ID `15479489941`: **293 tests across 53 suites; 0 failures, 0 errors, 0 skipped**.
  - Android Lint: **3 warnings, 0 errors**.
  - Native llama runtime cache was restored and validated; source rebuild was skipped. The clean source rebuild remains independently established by CI #142.
- CI #149: [run 46632840655](https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46632840655), exact SHA `7f9ea4b4d5ece645e602f237ad88040f5fdf91cb`, conclusion **success**.
  - Debug APK build and ABI check succeeded.
  - Exact-run report artifact `test-and-lint-reports`, ID `15478344932`: **294 tests across 53 suites; 0 failures, 0 errors, 0 skipped**.
  - Android Lint: **3 warnings, 0 errors**.
  - Native llama runtime cache was restored and validated; source rebuild was skipped.
- CI #149 Debug APK artifact: `jarvis-debug-apk`, ID `15480761418`, ZIP size 170,812,922 bytes, archive SHA-256 `af31234a26c8b700cefd2fc973c5dd3d760d669bf1745596152dec6d8c280b52`.
- Extracted APKs from that exact artifact:
  - ARM64: 35,072,282 bytes; SHA-256 `a95fdbbcc63dc57e2068a3934f69fb36eacaaf341ad953ebf51b9b9e77109a4f`.
  - ARMv7: 33,053,106 bytes; SHA-256 `0fe767c1a03ac2eeac7203172af98fdb95ba9f8aae77f18c60b099695dd41bec`.
  - Universal: 71,784,162 bytes; SHA-256 `213681e0b456c1ebc19d09e021377f43cd38682bcb20777d71ca541809ebf566`.
  - x86_64: 37,476,492 bytes; SHA-256 `d2638a5002022b2b6eae4588768776221a8a81fc435925940aeeb4797e686269`.
  - ZIP inspection confirmed each split contains only its named ABI and the Universal APK contains arm64-v8a, armeabi-v7a and x86_64.
- These are **Debug** APKs, not signed Release builds. No APK was installed on the Poco X5 Pro.

### Code changes

- `PersianAsrModel.verifyAsset/verifyInstalled` verifies every installed ASR asset before native recognizer initialization. As of commit `b94a2cc`, all four Zipformer assets, including `tokens.txt`, use pinned SHA-256 values.
- `TinyAvaModel.verifyAsset/verifyInstalled` now verifies the full content of all three TTS assets before ONNX sessions are opened. These pinned upstream assets currently use Git blob SHA-1 values, not SHA-256; do not describe them as SHA-256 verified.
- Both full integrity checks run on their background model-loading workers. The existing fast marker/size checks remain for UI/model-status rendering and are not treated as cryptographic validation.
- Added tests that mutate files without changing their byte length, proving content-hash checks reject same-size tampering.
- Persian model downloads now check available app-private storage before starting and reserve an additional 32 MiB safety margin.
- Final staged-install validation now re-hashes all model assets before the previous model backup is discarded; failed verification restores the prior installed directory.
- Added a unit test for the storage preflight threshold.

### Persian speech stage — current classification

1. **Source implemented and CI-verified:** Persian utterance-level Zipformer ASR path, Tiny-Ava v2 ONNX TTS path, language routing, content-integrity checks before loading, storage preflight, staged install/rollback, and unit coverage.
2. **Not proven by CI:** actual ONNX inference using the downloaded Persian weights, speech recognition accuracy, naturalness/pronunciation, first-audio latency, sustained multi-turn conversation, barge-in quality, RAM/thermal/battery use on Poco X5 Pro.
3. **Remaining source-level hardening:** all seven Persian ASR/TTS model assets now have pinned SHA-256 values (Sections 24–25). Tiny-Ava interrupted downloads resume with HTTP Range (commits `6d912a4` and `2afc929`). Current automated tests still do not perform real neural inference.
4. **Device/release validation remains blocked on safe installation identity:** do not uninstall, clear data, or install this Debug APK over an existing Jarvis installation until the currently installed package's signer and a data-preserving migration/update path are verified.

### Next action

- Preserve the user's installed app and data. First identify the installed package version and signing certificate without uninstalling or clearing storage; then plan a safe device test using a signer-compatible build. Continue source-level model/hash hardening in parallel. Do not call the Persian speech stage complete until the real Poco X5 Pro inference and end-to-end Persian voice flow pass.


## 23. ASR downloader corruption recovery — 2026-12-01

### Source changes and exact CI evidence

- Branch: `persian-support`.
- Commit `9c2174c4b9de254a62a3fb1bbe562d8bf4339f30`: the Persian ASR downloader now calls `PersianAsrModel.verifyInstalled` before skipping a download. The previous size/marker-only check could accept a same-size corrupted ONNX file and leave the model unrecoverable through the normal download action.
- Commit `eb26c6c04a4b161d2c0ba565aaa98d4e225ab4e1`: added a same-length corruption regression test.
- CI #153: [run 46707881771](https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46707881771), exact SHA `eb26c6c04a4b161d2c0ba565aaa98d4e225ab4e1`, conclusion **success**.
  - Debug APK build and ABI validation succeeded.
  - Exact-run report artifact `test-and-lint-reports`, ID `15520587100`: **297 tests across 55 suites; 0 failures, 0 errors, 0 skipped**.
  - Android Lint: **3 warnings, 0 errors**. Remaining warnings: `OldTargetApi` (targetSdk 35), `GradleDependency` (core-ktx 1.16.0; detector reports 1.19.1), and `DataExtractionRules` (legacy fullBackupContent declaration).
  - Debug APK artifact `jarvis-debug-apk`, ID `15519657151`, ZIP size 170,819,927 bytes; archive SHA-256 `db22f50dcc7c4cabf3333f2e05199bac71a2996b84802f2f964ed23bd45f84e0`.
  - Native runtime cache was restored and validated; source rebuild was skipped. Independent source rebuild remains established by CI #142.
- CI #152 for the code-only fix commit was cancelled by the subsequent test commit; CI #153 validates both changes together.

### Stage-one boundary

- The downloader's installed-model verification and recovery path are now stronger and CI-verified.
- This does **not** prove real Persian transcription, native inference, latency, memory, thermal behavior, or microphone behavior on the Poco X5 Pro.

## 24. Persian ASR tokenizer SHA-256 hardening — 2026-12-01

- Commit `b94a2cc3bf9e8b315d57ab7b20b38b2a14feec48` pins the exact immutable Zipformer `tokens.txt` file with SHA-256 `435f9e09a290c764670044e54c2450670fc2eab50176cd912734fa6f92ab166f`.
- The tokenizer bytes were checked against the existing Git blob SHA-1 `055891257377d4268ef8373291981802ab815998` before recording the SHA-256. The model manifest, manifest regression test, and `docs/PERSIAN_SPEECH_ENGINE.md` were updated atomically.
- All four Persian Zipformer assets now use SHA-256 pins; no ASR model asset relies on Git blob SHA-1.
- CI #154: [run 46709136237](https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46709136237), exact SHA `b94a2cc3bf9e8b315d57ab7b20b38b2a14feec48`, conclusion **success**.
  - Debug APK build and ABI validation succeeded.
  - Exact-run report artifact `test-and-lint-reports`, ID `15521610370`: **297 tests across 55 suites; 0 failures, 0 errors, 0 skipped**.
  - Android Lint: **3 warnings, 0 errors**; the same three known warnings remain: `OldTargetApi`, `GradleDependency`, and `DataExtractionRules`.
  - Debug APK artifact `jarvis-debug-apk`, ID `15522370079`, ZIP size 170,819,953 bytes; archive SHA-256 `3eeaff237708a016f4e86eeb82fa25e141c4db13cc7f762d636f620fde14f3b8`.
  - Native runtime cache was restored and validated; source rebuild was skipped. Independent source rebuild remains established by CI #142.
- Tiny-Ava SHA-256 migration completed in commits `0567d82` and `c8bace2`; all three TTS assets now use SHA-256 at runtime. Exact hashes and CI evidence are in Section 25.

### Current next actions

1. CI #154 is now confirmed successful and its exact-run artifacts are recorded above.
2. Add a real-model inference test path rather than relying only on mocks and compile-time API tests.
3. Arrange a safe Poco X5 Pro test for model download, native ASR load/transcription, Tiny-Ava synthesis/playback, bilingual routing, barge-in, latency, RAM and thermal behavior.
4. Keep Release signing and installation migration separate from Debug validation. Never uninstall, clear data, or overwrite a signer-incompatible installation without a verified backup and migration plan.


## 25. Tiny-Ava SHA-256 migration and regression verification — 2026-12-01

### Exact immutable model hashes

- Upstream repository: `mallahyari/tiny-ava`.
- Immutable source revision: `e980a0c3e777c5a05566f32d86349985beef2255`.
- The audit script `scripts/audit-tiny-ava-hashes.sh` downloads each exact asset, verifies its byte length and existing Git blob SHA-1 identity, then calculates SHA-256. It runs only for a commit whose message contains `[tiny-ava-hash-audit]`.
- Verified assets:
  - `g2p_encoder.onnx`: 3,459,754 bytes; SHA-256 `aa22db88525e657f1c1d44ba55ebb1e7e08d8693dcc6a5a22a5c053b518a600f`.
  - `g2p_decoder.onnx`: 5,305,604 bytes; SHA-256 `8d6635098a78d9c3c6af4fb0d01f7b6a5f3d4396fc10b0e61959b384c237a4bc`.
  - `tiny-ava-v2.onnx`: 36,034,045 bytes; SHA-256 `ee49d4f51882cd7acbcd28ce7ace570e47897018d03db410b6b883bcc818bed2`.
- CI #156 audit step succeeded and produced `tiny-ava-hash-audit` artifact ID `15521866111` (397 bytes; archive SHA-256 `6c26a56b82e8cd220b006cbfc77d2ab52807e0b353878bc0d7b067185ed71f3e`). CI #156's overall build failed for the obsolete helper described below; the audit artifact itself is valid.

### Source migration and CI

- Commit `0567d82e096403f3333d97dbbbff72669598d6d3` migrates `TinyAvaModel.Asset`, installed-file verification, and the resumable downloader from Git blob SHA-1 to SHA-256. The model tests, downloader resume tests, and `docs/PERSIAN_SPEECH_ENGINE.md` were updated.
- CI #156: [run 46710463253](https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46710463253) failed during Kotlin compilation because an obsolete, unused `downloadVerifiedAsset` helper still referenced the removed `gitBlobSha1` property. The new SHA-256 audit step had already passed. This was a real compile failure and was not reported as success.
- Commit `c8bace25c24ee45da35ad4b16e457e74b2150a61` removes that dead helper; no active download path depended on it.
- CI #157: [run 46711244885](https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46711244885), exact commit `c8bace25c24ee45da35ad4b16e457e74b2150a61`, conclusion **success**.
  - Debug APK build: success.
  - Exact-run report artifact `test-and-lint-reports`, ID `15521513347`: **297 tests across 55 suites; 0 failures, 0 errors, 0 skipped**.
  - Tiny-Ava model and downloader tests: 5 tests, all passed.
  - Android Lint: **3 warnings, 0 errors**; known warnings remain `OldTargetApi`, `GradleDependency`, and `DataExtractionRules`.
  - Debug APK artifact `jarvis-debug-apk`, ID `15522807648`, ZIP size 170,814,375 bytes; archive SHA-256 `1cd82071afc0e5efaa3a91b554ef428ddd70b4879b6f254fab1677ec2b2b480c`.
  - Native runtime cache was restored and validated; source rebuild was skipped. CI #142 remains the independent source-build evidence.
- The APK is a Debug artifact, not a Release build or a device-validated stable release.

### Stage-one status after CI #157

- All four Persian Zipformer ASR assets and all three Tiny-Ava TTS assets now have pinned SHA-256 checksums in source.
- Download resumption, integrity verification, and same-size corruption detection have automated coverage.
- Real ASR inference, real Tiny-Ava synthesis/playback, Persian speech accuracy/naturalness, latency, peak memory, thermal behavior, long-session stability, and end-to-end Poco X5 Pro operation remain **unverified**. Do not mark Stage One complete until real-model inference and device acceptance tests pass.

### Next actions

1. Build a reproducible real-model inference test path for Persian Zipformer and Tiny-Ava, using the exact pinned assets and checking actual tensor input/output contracts.
2. Run the required device test on Poco X5 Pro: offline model download, ASR transcription, TTS playback, bilingual routing, barge-in, latency, RAM and thermal behavior.
3. Only after Stage One passes, proceed to Qwen live conversation and later UI/Release work.

## 26. Real Persian Zipformer CI test activation — 2026-12-01

### Live recovery and CI audit

- Canonical branch before this work was `persian-support` at `466dc474c93d5d968c45019714e6cf32eba627a4`. No parallel branch/repository was created; `master` was not changed.
- CI #158, run `46713957587`, exact SHA `bef6fb9faeb65923f756c71cabbb5ccbb2e001dd`, failed at `:app:compileDebugUnitTestKotlin`. The real ASR test imported `javax.sound.sampled.AudioSystem/AudioFormat`, which are unavailable on the Android test compile classpath. The resulting errors included unresolved `sound`, `AudioSystem`, `AudioFormat`, and the reported `Function invocation 'format(...)' expected`. APK assembly had succeeded; unit tests/lint were skipped after test compilation failed.
- Commit `466dc474c93d5d968c45019714e6cf32eba627a4` replaces java.desktop WAV decoding with a bounded RIFF/WAVE PCM16 mono reader and linearly resamples to 16 kHz.
- CI #159, run `46714665338`, exact SHA `466dc474c93d5d968c45019714e6cf32eba627a4`, completed successfully: Debug APK build/ABI validation and the ordinary unit-test/lint task passed. Artifacts: `jarvis-debug-apk` ID `15522229481` (ZIP 170,814,266 bytes; digest `c3b22b63ece65092b4415c5e508ae7fd530889c72b4a07b7ed88bbd8eff3a477`); `test-and-lint-reports` ID `15523134722`; `screenshots` ID `15523892837`.
- **Critical test-coverage distinction:** CI #159 did NOT execute real Persian model inference. Workflow `.github/workflows/ci.yml` gates fixture setup and `./gradlew testDebugUnitTest -PrealPersian` on a push commit message containing `[real-persian-asr]`. Commit `466dc474` did not contain that marker; job steps 17–19 (fixture setup, real Zipformer inference, dedicated report upload) were skipped. Thus #159 proves the corrected test source compiles and ordinary tests/lint pass, but it does not prove that the real model downloaded, loaded, or transcribed speech.

### Corrective action taken

- Updated `docs/PERSIAN_SPEECH_ENGINE.md` to document the real-model CI execution gate and the distinction between ordinary green CI and actual inference.
- Created commit `f781813eb127eb603fb2879ba5c93723cb390625` with message `test: execute pinned Persian Zipformer inference [real-persian-asr]` on the same canonical branch. This activated CI #160, run `46717834157`, exact head SHA `f781813eb127eb603fb2879ba5c93723cb390625`. At the latest live poll, job `build` was still in progress at `Install pinned Android native toolchain`; the real ASR steps had not yet started. Do not infer the result before the run completes.

### Stage-one classification

- **Implemented in source:** pinned Persian Zipformer assets, SHA-256 integrity checks, offline recognizer wrapper, bounded utterance decoding path, and opt-in real-model integration test with a pinned Persian WAV sample.
- **CI-verified:** compile fix for the real test, Debug APK build, ordinary unit tests and lint in #159.
- **Not yet CI-verified:** actual Linux JNI inference using the pinned Persian model; pending the workflow triggered by commit `f781813`.
- **Not device-verified:** download/load/transcription on Poco X5 Pro, recognition quality, latency, memory, thermals, microphone capture, Tiny-Ava synthesis/playback and end-to-end voice conversation.

### Next action

- Inspect the push workflow triggered by `f781813eb127eb603fb2879ba5c93723cb390625`. Confirm that fixture setup and real Zipformer inference actually ran (not skipped), inspect the dedicated test report and transcription output, and fix any native/model/runtime failures. Only after CI real inference succeeds should the remaining device validation be scheduled. Preserve the existing installed app and its data.

## 27. Real Persian ASR CI storage-probe correction — 2026-12-01

### CI #160 result and exact failure

- CI #160, run `46717834157`, commit `f781813eb127eb603fb2879ba5c93723cb390625`, successfully built and uploaded Debug APK (artifact ID `15526965104`, 170,814,268 bytes; SHA-256 `e47edbc579ddf0f5275002a2802c92d8a89b11dbdd9095bcccee8aa40eb500f6`).
- Real Persian test fixture setup succeeded: the Linux sherpa-onnx 2.0.1 JNI jar and pinned Persian WAV were downloaded and checksum/size-validated.
- The real inference test then failed before downloading/loading the ASR model. Exact report: `Not enough free storage for the Persian model. Need at least 143 MB including a safety reserve; 0 MB is available.` Stack points to `ModelDownloader.requireAvailableStorage` / `downloadPersianAsr` under Robolectric. Robolectric's fake `StatFs` returned zero; this is a test-environment storage-probe issue, not evidence of model/native inference failure. The test did not reach model download, recognizer load, or transcription. Dedicated report artifact ID `15526406529` (9,255 bytes; SHA-256 `8f944b5e66c2e1c7eed1202eb25aeaa579aeeb6b7627f6493f0cbbc52be6c0f8`). CI #160 overall failed; Unit tests/Lint were skipped because the opt-in inference task failed.

### Source correction committed

- Commit `9aef142ea6ee91b37d6ba0a5f8a5c924943eea17`, message `test: inject CI storage capacity for real Persian ASR [real-persian-asr]`, modifies `ModelDownloader.downloadPersianAsr` to retain the production StatFs check while providing an internal injectable available-storage probe for deterministic integration tests.
- `PersianRealEngineTest` now supplies 512 MiB to the storage probe. It still uses the real downloader, real pinned model files, SHA-256 checks, native JNI library, and inference path; only the Robolectric free-space report is substituted. Production app callers continue to use actual `StatFs.availableBytes`.
- CI #161, run `46718747531`, was triggered by this commit. Its actual model download, native load, transcription, unit-test/lint, and artifact results must be checked before claiming success.

### Current evidence classification

- **Verified:** Native runtime cache restoration/validation; Debug APK build; real ASR test fixtures downloaded and integrity-checked.
- **Not yet verified:** Persian model download in app storage, SHA validation in the integration run, native recognizer loading, real transcription and expected Persian phrase checks.
- **Not device-verified:** Poco X5 Pro ASR, TTS audio quality/playback, latency, memory, thermals and end-to-end voice conversation.

### Next action

Inspect CI #161 run `46718747531`. Confirm that the storage-probe failure is resolved and that the integration test reaches the actual Zipformer load/transcription assertions. Download and inspect the dedicated report artifact and extract `PERSIAN_ASR_RESULT` and elapsed time from the test logs/report. If the run passes, continue with real Tiny-Ava TTS validation; then schedule the required Poco X5 Pro device checks. Do not install or uninstall APKs without a data/signature migration plan.


## 28. Real Persian ASR inference reached; transcript-quality failure isolated — 2026-12-01

### Live branch and workflow state

- Canonical branch: `persian-support`; latest source commit remains `fc520676a78c9c50e8d20d51ba30967e21af5040` (`chore: keep continuity docs out of app build CI`). This commit changes only `.github/workflows/ci.yml` path-ignore entries; no app source changed.
- CI #161: [run 46718747531](https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46718747531), failed during the earlier real-ASR test attempt. See Section 27.
- CI #162: [run 46719879960](https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46719879960), exact source SHA `fec25220d6fb67e67088e2868e9b3fa9caf69815`, failed in the real-ASR integration test at `PersianRealEngineTest.kt:191`. Fixture setup, SHA-256-verified model download, native recognizer load and transcription all completed. The failure is an actual transcript-content mismatch, not a storage, download, JNI-load or compilation failure.
- CI #163: [run 46720955215](https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46720955215), head `fc520676a78c9c50e8d20d51ba30967e21af5040`, was still `in_progress` at the time of this checkpoint. Because its commit message does not contain `[real-persian-asr]`, the dedicated fixture and real-inference steps were skipped; this run cannot validate ASR inference. It is running the ordinary unit-test/lint path.

### Exact CI #162 inference evidence

- Dedicated report artifact: `real-persian-asr-test-report`, artifact ID `15527087266`; the XML report was downloaded and inspected.
- The model loaded and decoded the pinned 12.12-second, 16 kHz mono IEEE-float WAV. Actual decode time reported: **208 ms** in the CI Linux test environment (not a Poco benchmark).
- Exact output: `شکلات داغ در حد سانداره‌ای بلژیکی از آبیگاه گران‌قیمت ولی آنیمون باشند`.
- The pinned model card's sample reference/output is: `شکلات داغ در حد استانداردهای بلژیکی است آبمیوه‌ها گران‌قیمت ولی عالی می‌باشند` (see https://huggingface.co/ramin-mahmoodi/persian-zipformer-asr).
- The current assertion requires the exact words `شکلات`, `بلژیکی`, `آبمیوه`, and `گران`. It fails on `آبمیوه`, which was decoded as `آبیگاه`; other parts of the sentence also differ materially from the model card reference. Do not weaken or remove this assertion just to turn CI green.
- The result proves the pinned model files can download, pass SHA-256 verification, load in sherpa-onnx and produce Persian text through Jarvis's Kotlin wrapper. It does **not** yet prove acceptable recognition accuracy. The 208 ms timing is CI-only and must not be presented as device latency.

### Engineering diagnosis and next action

1. Keep the failing reference-based test intact while diagnosing the accuracy gap.
2. Compare Jarvis's Kotlin inference configuration and WAV/sample handling against the model author's pinned `transcribe.py` and exact sherpa-onnx runtime/API version. Jarvis currently uses sherpa-onnx Android AAR 1.13.8, `modified_beam_search`, `max_active_paths=4`, `numThreads=3`; the model card documents the same decoder method/path count but its reference execution environment may differ.
3. Check sample decoding and waveform scaling, exact API argument semantics, model/token compatibility and post-processing. Establish a reproducible baseline against the upstream reference before changing model parameters or upgrading sherpa.
4. If justified by evidence, test controlled alternatives (including a supported sherpa runtime upgrade or decoding parameters) against the same pinned fixture and reference transcript. Preserve the baseline output and compare normalized CER/WER; never replace real recognition with a mock or a permissive nonblank-only assertion.
5. After a source fix, trigger the opt-in workflow with `[real-persian-asr]` in the commit message, wait for the real-inference step to execute, inspect its exact-run XML/log output, and only then record pass/fail. CI #163 is not that run.
6. Once Linux real-inference quality is accepted, continue with the separate Tiny-Ava TTS inference test and then Poco X5 Pro device validation. No APK installation, uninstall or data clearing without the signing/data migration plan.

### Current classification

- **Source implemented:** pinned Persian Zipformer model, integrity checks, offline recognizer and real-model CI integration harness.
- **CI verified:** fixture setup; SHA-256-verified model download; native recognizer load; actual transcription returned Persian text.
- **CI acceptance:** **failed** because transcript quality does not match the pinned sample reference.
- **Device verified:** none; Poco X5 Pro ASR and end-to-end voice remain untested.



### Follow-up: CI #163 closed — 2026-12-01

- CI #163 [run 46720955215](https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46720955215) completed with conclusion **success** for source SHA `fc520676a78c9c50e8d20d51ba30967e21af5040`.
- Debug APK build/ABI validation and ordinary `testDebugUnitTest` + lint passed; artifacts: `jarvis-debug-apk` ID `15525864276`, `test-and-lint-reports` ID `15524739713`, `screenshots` ID `15524594967`.
- The dedicated real Persian ASR fixture/inference/report steps were **skipped** because the commit did not include the `[real-persian-asr]` gate marker. Therefore CI #163 is a general build/test pass only and does not resolve the transcript-quality failure in #162.
- This checkpoint was recorded in documentation-only commit `9cdce6141761aa2e3c7806c26c94756b49bc7b68`; the canonical branch head is now this SHA. Application source remains unchanged from `fec25220` (ASR test/runtime source) plus the workflow-only path-ignore commit `fc520676`.


## 29. Controlled ASR decoder-thread alignment experiment — 2026-12-01

- Source commit `4687a80fc05b2a96ec86e8f3c388fe010b939dd0`: changed `PersianAsrModel.NUM_THREADS` from 3 to 4, matching the pinned upstream inference script's default `num_threads=4`.
- Follow-up test commit `baa7019c3eede72ef070e7fae879dd373f808f3b`: added a regression assertion that the configured ASR thread count remains 4. Both commits are on the same canonical `persian-support` branch; no other branch or repository was created.
- CI #164 for the intermediate source-only commit was cancelled when the follow-up test commit arrived. CI #165 [run 46722312082](https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46722312082), exact head SHA `baa7019c3eede72ef070e7fae879dd373f808f3b`, is the active validation run. At checkpoint time it was still `in_progress` during native toolchain setup. Do not start another app-code push while it runs.
- This is a controlled parity experiment, not yet a confirmed accuracy fix. Keep the reference-based real ASR test unchanged. After #165 finishes, inspect whether the dedicated real-inference steps ran, then compare its exact transcript and elapsed time against CI #162. If the output is still inaccurate, investigate waveform/input scaling and sherpa model/API behavior rather than loosening acceptance assertions.
- Current branch head at this checkpoint: `baa7019c3eede72ef070e7fae879dd373f808f3b`. This documentation checkpoint itself will be a docs-only commit and is excluded from app CI by the workflow's path filters.


## 30. Live recovery and Kotlin/Python ASR parity investigation — 2026-12-13

### Live repository and CI audit

- Re-read this file from the live canonical `persian-support` branch. The prior checkpoint stopped at CI #165; its recorded state was stale.
- GitHub branch head before this documentation update: `deab2b8183b1bdcf192e7bc6f822cf919c8f129d`.
- The live Actions runs endpoint reports 163 total workflow runs and latest visible Push run #165. No CI #166 or #167 is visible in the repository's current Actions response. Do not treat the user's earlier CI #167 reference as verified until its run URL/SHA appears in this repository.
- Current latest application/test change is the parity harness described below. No new Actions run has yet been returned for these API-created commits; this is **not** a CI pass. A genuine push/workflow execution is still required.

### Exact CI #165 result

- CI #165: [run 46722312082](https://github.com/mohammadtahasanaeiwork-ai/jarvis/actions/runs/46722312082), commit `baa7019c3eede72ef070e7fae879dd373f808f3b`, conclusion **failure**.
- Native runtime cache validation and Debug APK build/ABI validation succeeded. Real Persian test fixtures downloaded successfully.
- The real Persian Zipformer test executed and reached inference; it failed at `PersianRealEngineTest.kt:191` on transcript content. Unit tests/lint were skipped after this opt-in integration task failed.
- Exact report artifact: `real-persian-asr-test-report`, artifact ID `15527871928`, SHA-256 `0649cbee56f65b439d25a3f1fd1e3bff86036432277e06ab8a9d95fd4bc55b0e`.
- Exact raw/post-processed transcript from the report: `شکلات داغ در حد سانداره‌ای بلژیکی از آبیگاه گران‌قیمت ولی آنیمون باشند`.
- Decode time was 274 ms for the 12.12-second fixture on GitHub's Linux runner; this is not a Poco X5 Pro latency measurement.
- CI #165 confirms model download, SHA-256 verification, JNI model load and Persian text generation. It does **not** pass transcript-quality acceptance.

### Source changes committed for the next diagnostic run

- `a895c0ec3cc934718e8374d773f6c5f14e94aefc`: added a Kotlin/Python reference-parity harness to the same canonical branch.
- `774843830deb12ebc1b813fa6d6254621983e4ea` and `deab2b8183b1bdcf192e7bc6f822cf919c8f129d`: pinned and robustly checked the Python sherpa package version.
- Changed files:
  - `app/src/test/java/com/jarvis/assistant/PersianRealEngineTest.kt`: copies the verified model files into the CI fixture directory, saves the Kotlin-decoded Float32 waveform, and records raw Kotlin/JNI inference separately from the app's Persian typography post-processor.
  - `.github/workflows/ci.yml`: installs `sherpa-onnx==2.0.1` and runs the parity diagnostic even when the Kotlin integration assertion fails.
  - `scripts/verify-real-persian-asr-parity.py`: checks sample waveform parity against Python soundfile, runs the same pinned model/config through Python sherpa, compares raw Kotlin/Python output, and checks the published reference words.
- These source changes are **not CI-verified yet**. The GitHub Actions read endpoint has not returned a run for these commits; do not claim that the diagnostic compiles or passes.

### Evidence-based next action

1. Trigger a genuine Push CI for the current canonical head so the new parity harness runs. If the GitHub App API write did not emit a Push event, use the repository's normal authenticated Git push or Actions UI; do not create another long-lived branch.
2. Inspect the Python/Kotlin parity result:
   - If decoded waveforms differ, fix the WAV parser/conversion.
   - If waveforms match but raw transcripts differ, inspect Kotlin/JNI configuration or runtime binding.
   - If both engines agree but both miss the published sample transcript, investigate the pinned model revision/runtime and compare the exact upstream inference environment before changing the model or acceptance criteria.
3. Keep the reference-based ASR quality assertion intact. Do not weaken it to make CI green.
4. After the ASR root cause is fixed and real inference passes, add the separate real Tiny-Ava TTS inference test, then proceed to Poco X5 Pro device validation.
5. No physical-device ASR/TTS, Qwen inference, clean install, release signing/update, accessibility or background-stability validation is newly established by this session.

### Current evidence classification

- **Implemented in source:** pinned Persian Zipformer downloader/integrity path, utterance-level Kotlin recognizer, and new dual-runtime parity diagnostic.
- **CI verified:** CI #165 downloaded and verified the model, loaded JNI and produced Persian text.
- **CI acceptance:** failed transcript-quality assertion in #165.
- **Parity harness:** committed, awaiting a genuine CI run.
- **Device verified:** none for the Persian real-model ASR/TTS path.


## 31. Manual real-ASR workflow dispatch option — 2026-12-13

- Added `workflow_dispatch.inputs.run_real_persian_asr` (default false) to `.github/workflows/ci.yml`. When explicitly enabled, the manual workflow run executes the same pinned fixture setup, Python sherpa 2.0.1 installation, real Kotlin Zipformer inference, Kotlin/Python waveform and transcript parity diagnostic, and report upload used by the push-gated test.
- `clean_native` remains false by default; the parity run should restore the verified native runtime cache and must not trigger an unnecessary llama.cpp rebuild.
- Attempted to dispatch the workflow through the authenticated GitHub browser profile. The browser automation did **not** start: its TinyFish wallet returned an insufficient-balance refusal (balance `-$1.72`). No workflow run was created by that attempt.
- The user can either restore the browser-automation wallet using the checkout link supplied in the conversation and ask for the dispatch to be retried, or manually open the repository's Actions > CI workflow, select branch `persian-support`, set `run_real_persian_asr=true`, leave `clean_native=false`, and click **Run workflow**.
- As of this check, GitHub's Actions API still returns CI #165 as the latest visible run. Do not assign a CI #166/#167 result to the parity harness until a run URL and exact head SHA are visible.
- Latest source/workflow change before this docs update: `9ff9e9ee3f04a450d290946d85940aa86b3063af` (`ci: allow manual real Persian ASR validation`). The manual trigger itself is committed but not executed.
- **Next action:** execute the manual real-ASR workflow on `persian-support` with `run_real_persian_asr=true` and `clean_native=false`; inspect its waveform delta, raw Python/Kotlin outputs, XML report, then fix the actual mismatch without weakening the model-card assertion.
