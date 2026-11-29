# Security, Storage and Release Signing

Status: Proposed security baseline; release key configuration remains unverified.

## Clean-install decision
The new build is a clean-start application. Data, settings, API keys and downloaded models from the previously installed build are not required to migrate. The old APK may use a different signing key; the new release identity is established independently. The new app must provide versioned backup/restore for data created by the new application.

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
Provider credentials currently live in app preferences. Before a public release, encrypt credentials at rest with Android Keystore, redact them from diagnostics and exclude them from backups by default. Do not store secrets in source, resources, BuildConfig, logs, crash reports or exported backups.

## Models and backups
Keep private data app-private unless explicitly exported. Validate model metadata, expected size and cryptographic digest. Use atomic writes and recoverable download state. Version the backup format and document its scope. Exclude credentials by default. Restore must reject path traversal, oversized entries and malformed content, and must be transactional or leave a recoverable pre-restore snapshot.

## Permissions and privacy
Request microphone/accessibility permissions only when needed and explain why. Wake Standby is opt-in and visibly represented. Never upload standby audio. Avoid broad storage permissions; use Android document picker for user exports. Accessibility actions remain limited to user-authorized workflows.

## Release verification
Build from reviewed commit; verify package ID, version, SDK and ABI; verify signature and certificate fingerprint; verify release is not debuggable and contains no test credentials; run static analysis and automated tests; install on a physical target device; record artifact checksum and commit.
