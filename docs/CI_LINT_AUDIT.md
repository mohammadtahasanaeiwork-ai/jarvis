# CI Lint audit

## Baseline

CI #142 (2026-12-01) completed successfully with 289 unit tests and 29 Lint warnings, zero Lint errors. The report was downloaded from the run artifact and reviewed.

## Remediation in progress

The follow-up cleanup addresses the warning classes at their source:

- Localized model status and detail text; locale-aware number formatting.
- Count-sensitive backup messages converted to Android plurals in English, Persian and Hindi.
- Explicit Android 12+ backup/data-transfer exclusions.
- Screenshot accessibility attribute scoped to Android 11+.
- API-level guard for the microphone foreground-service type.
- Accessibility-aware outside-touch handling for the floating island.
- Status-bar inset fallback no longer looks up private Android resources.
- Termux paths resolved from Termux's package context rather than hard-coded /data/data paths.
- Model downloads use StorageManager allocatable-space checks and allocation, rather than File.usableSpace.
- Cached sherpa-onnx AARs are SHA-256 verified before Gradle consumes them.
- Unused resources removed, adaptive launcher resources moved to the non-versioned anydpi folder, and the settings vector path simplified.
- AppCompat 1.8.0, Material 1.14.0 and AndroidX Test Core 1.7.0 updated. Core KTX is pinned at 1.16.0, which matches compileSdk 35; 1.19.1 requires AGP 9.1 and compileSdk 37, so that toolchain migration is deliberately deferred.

## Deliberate compatibility decision

OldTargetApi remains a deliberate release-level decision: the app keeps targetSdk 35 until the app has been exercised on an Android 16/API 36 device. The supported physical validation device is Android 14, and changing target SDK can alter background-service, notification and permission behavior. This warning is not suppressed.

StaticFieldLeak is narrowly annotated at the EmbeddedRuntime singleton field because the singleton stores only applicationContext; it never retains an Activity or Service context.

The final warning count and test result must be updated from the next successful CI artifact, not inferred from this plan.


## Verified native-build and APK baseline (CI #142)

Run #142 on `9bc8c86e0be65bb8008963fb33b5e8da98b0ee75` completed a clean source rebuild with `NATIVE_CLEAN_BUILD=true`. The cache restore was deliberately invalidated by the build script before compilation. All three native binaries passed provenance and ELF validation, and their SHA-256 digests were also confirmed byte-for-byte inside the exact-run APKs:

| ABI | Runtime SHA-256 | APK size | APK SHA-256 |
| --- | --- | ---: | --- |
| arm64-v8a | `84998fcdb3cfa64e408ca57e2a7cb819871d36628fde00ec968833258c795ba1` | 33,970,700 | `37d6a83c1cc287096f9af2137345090e15de51b44aa962e96e0a1fabfdcc3f7e` |
| armeabi-v7a | `f359b5a99740b8460c624801da83edd54649c920cd6f53a11a51a820a5079bf8` | 31,951,528 | `aa8d9f5c2f3eed293f851e09d5a0c571134c54ecddcc7a179ca97652a91dcbd0 ` |
| x86_64 | `21981793086e0ae32fd4ee204e959e4840a4d346dae73591f907a3c684d8cb10` | 36,374,910 | `f2fc25a4a89e6e195365be6873c2ad7e2af85fced7145c6d723ac920179be5e1` |

Universal APK: 70,682,580 bytes; SHA-256 `468b9f8b0a2e8d68bb56b48f77ba429caae77d5a9578671e32dbf31554898fb4`. Its three embedded llama-server binaries match the native runtime digests above. The ARM64 and ARMv7 split APKs were also inspected and match their respective architecture.

CI #142 reports artifact totals: 289 tests, 0 failures/errors/skips; Lint 29 warnings, 0 errors. The follow-up source/workflow remediation described above is newer than the tested SHA. The next push CI run is the acceptance gate for that remediation; do not infer a reduced warning count until its exact report artifact is parsed.
