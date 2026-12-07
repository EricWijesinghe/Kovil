# s6 ops kill switches: wiring

Owner slice: s6-ops-kill-switches. Backend only. Console shell and customer `_layout` must consume the items below.

## Required edits outside this slice

1. `auth/internal/SecurityConfig.apiFilterChain`
   - Add param `OpsSettingsReader ops` and call `http.addFilterAfter(new MaintenanceFilter(ops), BearerTokenAuthenticationFilter.class)`. Must run after bearer auth so roles are set. `MaintenanceFilter` is intentionally not a bean (avoids double registration).
   - Add to `PUBLIC_GET_ROUTES`: `/v1/config/ops`, `/v1/config/app-version`.
2. `system/api/PublicConfigController` (`GET /v1/config/public`): embed `OpsPublicView` (same shape as `GET /v1/config/ops`) so clients get the banner without a second call.
3. `Permissions`: `flag:read` and `flag:write` are reused for ops routes. Confirm they are DEVELOPER-only.
4. Client install telemetry: replace `ops.NoTelemetryInstallSource` with a real `InstallVersionSource`. Until then `installsBelowFloor` is `null` ("not measured").

## Endpoints

| Method | Path | Auth | Notes |
|---|---|---|---|
| GET | `/v1/config/ops` | public | banner, readOnly, disabledFeatures, minVersions, forceUpdateMode |
| GET | `/v1/config/app-version?platform=&version=` | public | verdict OK / SOFT_UPDATE / HARD_UPDATE |
| POST | `/v1/admin/ops/preview` | flag:read | body `{key, value}` returns confirm data |
| POST | `/v1/admin/ops/settings/{key}` | flag:write | body `{value, confirm}`; header `X-Step-Up-Token` for critical keys |
| POST | `/v1/admin/ops/feature-checks/{key}` | flag:write | runs the registered `FeatureSelfTest`, records `feature_check` |

## Behaviour

- Maintenance: 503 `MAINTENANCE` for callers without an allowed role. DEVELOPER is always allowed. Auth and health routes are exempt.
- Read-only: 503 `READ_ONLY` for non-GET requests except DEVELOPER.
- Hard floor: 426 `UPDATE_REQUIRED` when `X-Client-Platform` is a known platform and `X-Client-Version` is below `app.min_version.<platform>`. Missing version counts as below. Soft floor never blocks.
- Kill switches (`checkout.enabled`, `payments.enabled`, `ads.enabled`, `ai.enabled`, `notify.push.enabled`, `notify.alimtalk.enabled`, `sms.enabled`): turning off is applied directly, audited as `kill_switch.off`, no change request, no step-up, no confirm.
- Dangerous non-kill-off write without `confirm=true` returns 409 `CONFIRM_REQUIRED`.
- Enabling a feature flag (false to true, or new flag) returns 409 `FEATURE_CHECK_REQUIRED` until an `ok=true` `feature_check` row exists for the key. Disabling is never gated.
- `ops.disabled_features` makes `FeatureFlags.isEnabled` return false for listed keys.

## Migration

- `V78__feature_check.sql`: `feature_check(id, key, ran_at, ok, actor)` plus a partial index on ok rows. Seeds ops and kill-switch keys into `system_settings` with `ON CONFLICT DO NOTHING`. `V77` belongs to the settings slice.

## Known limits

- Maintenance and version gating trust the client headers. A client that omits `X-Client-Platform` bypasses the floor. Stronger option: a platform claim in the JWT.
- No self-test implementations are registered yet, so every enable is refused until a `FeatureSelfTest` bean exists.
