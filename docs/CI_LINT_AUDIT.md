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
