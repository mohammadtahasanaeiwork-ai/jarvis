# Security, Storage and Release Signing

Status: Release pipeline hardened; signing secrets and on-device credential protection still require completion.

## Clean-install decision
The new build is a clean-start application. Data, settings, API keys and downloaded models from the previously installed build are not required to migrate. The old APK may use a different signing key; the new release identity is established independently. The new app provides versioned backup/restore for data created by the new application.

## Release signing
- Generate a dedicated release keystore outside the repository.
- Never commit the keystore, passwords, signing key material or encoded keystore.
- Store signing secrets only in GitHub Actions Secrets or an equivalent protected secret store.
- Restrict who can change workflows and release configuration.
- Pin and verify the expected signing certificate SHA-256 fingerprint.
- Keep the same release key for future updates to this application identity.
- Keep a secure offline backup and recovery copy of the keystore.
- A lost release key may prevent future in-place updates; plan recovery before first public release.

Current workflow references `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` and `RELEASE_SIGNER_SHA256`. Actual configured values cannot be verified from repository source. Branch protection is currently disabled.

## API credentials
Provider model keys, cloud TTS keys and the local runtime token are now encrypted at rest with AES-256-GCM using an Android Keystore key. Older plaintext preference values are migrated when read. Credentials are excluded from Jarvis backups; matching existing credentials are preserved during same-device restore. The automated test environment validates encryption format and migration; real Android Keystore behavior still requires physical-device validation. Redact credentials from diagnostics and crash reports. Do not store secrets in source, resources, BuildConfig, logs or exported backups.

## Backup format
Version 1 uses a ZIP archive with a manifest, schema version, app package ID and SHA-256 digest for each entry. It can contain app settings, routines, the SQLite memory/task database and optional model directories (`models`, `kokoro`, `kws`, `asr`). Provider API keys and runtime tokens are omitted. Restore validates paths, package ID, schema, entry count, total size, checksums and database integrity before applying data. Master Jarvis remains OFF after restore.

## Permissions and privacy
Request microphone/accessibility permissions only when needed and explain why. Wake Standby is opt-in and visibly represented. Never upload standby audio. Avoid broad storage permissions; use Android document picker for user exports. Accessibility actions remain limited to user-authorized workflows.

## Release verification
Build from reviewed commit; verify package ID, version, SDK and ABI; verify signature and certificate fingerprint; verify release is not debuggable and contains no test credentials; run static analysis and automated tests; install on a physical target device; record artifact checksum and commit.
