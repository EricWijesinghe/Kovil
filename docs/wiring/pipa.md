# Wiring: pipa (com.kovil.privacy, V64)

Owner outside this slice must apply these. Not edited here: console router/Shell, customer `_layout`, security config, auth signup.

## Security config (permitAll, no bearer)
- `GET /v1/me/privacy/documents/current` (public signup list)
- `GET /v1/me/privacy/exports/*/download` (HMAC-signed link)

## Signup (auth module)
- Call `com.kovil.privacy.api.PrivacyApi#acceptAtSignup(long userId, Set<UUID> documentIds)` after account insert. Throws VALIDATION_FAILED unless every required current document is included.
- Signup UI must show `GET /v1/me/privacy/documents/current` with links to the 개인정보 처리방침.

## AI gate (ai module)
- Before any cross-region Bedrock Global call: `PrivacyApi#crossRegionAiAllowed()` must be true, else fail closed.

## Config (application-*.yml)
- `kovil.privacy.breach-runbook-url` (runbook link, returned in consent status)
- `kovil.privacy.export.storage=local` (dev/test only; no prod adapter, exports return 503 FEATURE_DISABLED)
- `kovil.privacy.export.signing-key` (required for any download; blank fails closed)
- `kovil.privacy.export.local-dir`, `kovil.privacy.export.poll-interval`, `kovil.privacy.purge-cron` (optional)

## Pending
- S3 export adapter (needs `aws-sdk s3` in build; `libs.aws.sdk.s3` now present in libs catalog, adapter not written).
- Locales: `packages/i18n/locales/pending/pipa.{en,ko}.json` (not written here).
- Per-subject retention window (currently 60 months for all; see DeletionService shortcut).
- Login-log (ACCESS_LOG 3 months) purge is owned by the audit/auth module; this slice records the rule only.
