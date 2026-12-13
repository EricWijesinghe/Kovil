# KOVIL Control Center: spec

Status: draft, 2026-12-08. Owner: solo founder (DEVELOPER role).
Naming: the enum value `ADMIN` is shown as **Owner** (ko: 오너) and `DEVELOPER` as **Developer / Super User** in every user-facing surface; this spec keeps the enum names. See ADR-063.
Study basis: pattern study of a sibling product's control panel (patterns only, no code, copy or assets taken). KOVIL implements everything below from scratch.

## 0. Current surface (what exists)

- ADR-019: critical settings writable only by DEVELOPER, each change is a `change_request` with 24 h cooldown, audit alert.
- ADR-028: feature flags via OpenFeature, `feature_flag` table, 30 s cache, fields `key, enabled, rollout_pct, audience, critical`.
- Backend `com.kovil.system`: `Setting`, `SettingsService`, `SettingsRepository`, `CriticalGuard`, `ChangeRequestService`, `FeatureFlagService`, `FlagEvaluator`, `DbFeatureProvider`, controllers `SettingsController`, `ChangeRequestController`, `FeatureFlagController`.
- Migrations: `V81__control_center_settings.sql` (settings history, schedules), `V82__feature_check.sql`, `V84__dashboard_layout.sql` (per-user widget order). Main's highest is V83 (`V83__payment_retained.sql`).
- Gaps vs target: no typed spec registry, no group save, no history or rollback, no schedule, no diff preview, no live push, no settings search, no per-role dashboard.

## Implementation status (2026-12-08)

- s1 registry core, s3 console framework, s5 live propagation, s6 ops, s7 capabilities: done.
- s2 setting definitions: every §2 category except `dev` has registry rows (`dev` is action endpoints, not settings). Built: the fixed keys of §2.1-2.19 except the exceptions listed below. Consumers wired: `shipping.free_threshold_krw` drives catalog free-shipping filter (`CatalogQueryService.freeShipMin`, read per request). Ops kill switches (`checkout.enabled`, `ads.enabled`, `ai.enabled`, `app.min_version.*`, `app.force_update_mode`) now exist in the registry because `OpsKeys` already referenced them.
- s4 console: schema-driven category screens (`/settings/:group`), theme preview with WCAG gate, settings index with Ctrl+K and `?key=` deep links, system health (`GET /v1/admin/system/health`, only `db` probed, the rest report UNMEASURED), dashboard widget customisation (`GET/PUT /v1/me/dashboard/layout`).
- s5: `SettingWriter.write` (every stored-value write: save, group save, rollback, schedule apply) and `FeatureFlagService.save` bump the epoch in their transaction. `GET /v1/config/public` and `/v1/config/stream` are permitted anonymously at the filter chain (the controllers still check audience).
- s6 and s7: capability cells are now derived from the registry (`CapabilityCells`, served from `CapabilityController`), with dashboard widgets as `dashboard.widget.*` keys.

Not built (open):
- Registered families: `notify.template.<template>.<ko|en>`, `fraud.rule.<signal>.enabled` (and `.threshold` for count signals, wired into RiskRules), `fraud.rule.<signal>.weight` (scales base points), `ai.features.<feature>.enabled|budget_krw|model` (model is a slug: default, claude_opus, claude_haiku), `ai.price.<model>.input_krw_per_mtok|output_krw_per_mtok`. Not registered: `app.update_message.<locale>`, per-seller `seller.<id>.<key>` overrides.
- `checkout.deposit_percent` is meant to require `deposit_mode=percent`; `requires` is boolean-only, so it is not enforced.
- `notify.quiet_start/_end` are kept as legacy TEXT (`21:00`, read by `LiveAudience`); spec says INT 0-23.
- Legacy keys without spec rows are kept because live code reads them: `payments.enabled`, `sms.enabled`, `shipping.feeKrw`, `shipping.freeOverKrw` (duplicates of `shipping.base_fee_krw` / `free_threshold_krw`).
- AI gateway enforces `ai.enabled`, `ai.features.<feature>.enabled`, the pinned model, KRW prices per model, and the monthly caps (`ai.monthly_budget_krw` for the environment, `ai.features.<feature>.budget_krw` per feature). Anything off, unpriced or over budget returns empty so callers use their rule or template path. Cost is rounded up per call; `ai.hard_stop_on_budget=false` drops the caps but keeps recording spend.
- Brand colour gate: the defaults are the company brand: primary `#111111` (black), action `#FF3E8A` (KOVIL pink). A save that puts primary-on-white, white-on-primary or ink-on-action below 4.5:1 is rejected (`BrandContrast`, run from `SettingRules`).
- `dev.*` actions are endpoints, not registry rows. Integration status and Test connection: section 2.18.
- Health: measured now are db, outbox lag and queue depth, payment and SMS/email last-success age, heap/disk, AI budget burn in KRW (FAILED at 100% of the environment cap), one row per `@HeartbeatJob` (every `@Scheduled` method must carry it, enforced by `ScheduledJobsAnnotatedTest`), and per-queue SQS depth with DLQ depth when SQS is enabled on the worker. Alerts at `ai.budget_warn_pct` and 100% are logged by the gateway. UNMEASURED: valkey (disabled here), app version distribution (no telemetry), backup record, integration status.
- Locale keys `cc.key.*`/`cc.help.*` for the ~120 new settings are not yet written; labels fall back to the raw key.

## 1. Core model

### 1.1 Setting spec registry (single source of truth)

One Java registry (`SettingSpec`) and one TS mirror generated from it. Each spec:

| Field | Meaning |
|---|---|
| `key` | dot-namespaced, lowercase, e.g. `checkout.deposit_percent` |
| `group` | one of the categories in section 2 |
| `type` | `INT`, `DECIMAL`, `BOOL`, `TEXT`, `ENUM`, `JSON`, `MONEY_KRW`, `PERCENT`, `DURATION`, `SECRET_REF` (presence only) |
| `min`, `max` | numeric bounds, or `maxChars`, or `choices` |
| `default` | compiled default, owned by the server |
| `scope` | `GLOBAL`, `ENV_SEED`, `ROLE`, `SELLER`, `LOCALE`, `CATEGORY` |
| `editors` | minimum role set, e.g. `ADMIN`, `DEVELOPER` |
| `critical` | true = DEVELOPER only + change_request + step-up |
| `dangerDirection` | `UP`, `DOWN`, or `NONE`; confirm dialog only when moving that way |
| `tightenOnly` | optional: may move only one way from the compiled default (safety thresholds) |
| `applies` | `INSTANT`, `CACHE_TTL`, `REBUILD`, `RESTART` |
| `readOnly` | shown, not editable (e.g. infra-bound) |
| `requires` | optional feature switch or integration that must be on/verified |
| `order` | optional cross-field rule, e.g. `shipping.free_min < shipping.cap` |

Resolution chain: stored row, then env seed (when set), then compiled default. Each read reports `source` = `db | env | default`. A stored value that fails validation is logged and falls back to env or default, never crashes.

Null write = reset to env seed or default (server owns the default).

### 1.2 Storage

- `system_settings` (existing) extended, or a new `setting_value` table keyed by `key` with `value jsonb`, `updated_at`, `updated_by`, `version int`.
- `setting_history` (new): append-only row per changed key per save: `id, key, version, old jsonb, new jsonb, actor_id, actor_role, reason text, change_request_id nullable, created_at`. Same transaction as the write.
- `setting_schedule` (new): `id, key, value jsonb, apply_at timestamptz, created_by, status (PENDING|APPLIED|CANCELLED|FAILED), applied_at`.
- Migration: one file, `V81__control_center_settings.sql`, creates `setting_history` and `setting_schedule` and backfills `setting_history` from existing `system_settings` rows as version 1 if needed. Down path: drop the two tables; `system_settings` untouched.

### 1.3 Save semantics

- Group-level, all-or-nothing save. Validate every entry, then check `order` rules on the post-save effective state.
- One transaction with `SELECT ... FOR UPDATE` on the affected keys.
- Critical keys in the same group force the whole save through `change_request` (cooldown applies); non-critical keys in that group save immediately.
- Only changed keys are sent and written (diff on server).

### 1.4 Permission layers

1. Role: ADMIN edits non-critical; DEVELOPER edits all. Enforced on server, UI mirrors via capabilities endpoint.
2. Critical: `change_request` + 24 h cooldown (ADR-019). Rotation of compromised secret bypasses cooldown only with DEVELOPER step-up.
3. Step-up: fresh re-auth (password or passkey, 5 min window) for critical writes and dangerous-direction changes. Server answers `412 STEP_UP_REQUIRED` (the existing contract, `CriticalGuard.requireStepUp`); client prompts once, retries once with `X-Step-Up-Token`. Non-privileged actor gets `403 AUTH_FORBIDDEN` and is never prompted.
4. Lockout guard: auth-factor minimums cannot be raised above what the DEVELOPER holds on the current host.
5. Capability matrix: `GET /v1/me/capabilities` returns per-key `{read, write, step_up, change_request}` so the UI hides what the caller cannot do.

### 1.5 Live propagation

- Public read: `GET /v1/config/public` for customer/web/console-public keys. `Cache-Control: public, max-age=30` plus ETag.
- Server cache: in-process, 30 s TTL, invalidated on write. Multi-instance: add a version bump row (`settings_epoch`) that clients and instances check per request, so stale windows shrink to the poll interval.
- Push: SSE stream `GET /v1/config/stream` (authenticated per audience) emits `{key, version}` events. Clients refetch changed keys only. Falls back to 30 s polling when SSE fails.
- Feature flags (ADR-028) reuse the same stream channel.

### 1.6 Audit and rollback

- Every changed key writes `setting_history` plus the existing audit log row (`settings.update`, `{group, old, new, version}`), same transaction.
- Rollback: `POST /v1/admin/settings/{key}/rollback?to={version}`. Writes a new version (never deletes history). Critical keys go through change_request.
- Diff: server returns `{key, old, new, dangerDirection, critical, applies}` for a proposed save; UI shows the diff and requires confirm.

### 1.7 Scheduled changes

- `POST /v1/admin/settings/schedule` with `apply_at` (min 5 min ahead, max 30 days). Scheduler job (existing worker role) applies at `apply_at`, re-validates, writes history with `actor = scheduled:<creator>`.
- Dangerous or critical scheduled changes still need the change_request path at apply time.
- Cancel is always allowed.

### 1.8 Feature switches and kill switches

- `feature_flag` per ADR-028. Off = route 404 or UI row hidden, per flag policy.
- Self-test gate: enabling a flag is refused until the DEVELOPER has run a live check recorded in `feature_check` (`key, ran_at, ok, actor`). Examples: payments sandbox charge, SMS test send, push test, search index probe.
- Kill direction (turning a switch off) is never gated, from any host.

## 2. Categories and settings

Bounds are `min-max`; defaults in brackets. "Crit" = critical (DEVELOPER + change_request + step-up). "Dir" = dangerous direction. "Scope" as in 1.1.

### 2.1 Store and branding (`store`)
| Key | Type | Range [default] | Editor | Crit | Dir | Applies | Scope |
|---|---|---|---|---|---|---|---|
| `store.name` | TEXT | ≤60 [KOVIL] | ADMIN | no | none | CACHE_TTL | GLOBAL |
| `store.support_email` | TEXT email | [] | ADMIN | no | none | INSTANT | GLOBAL |
| `store.support_phone` | TEXT | ≤20 [] | ADMIN | no | none | INSTANT | GLOBAL |
| `brand.primary_color` | TEXT hex | #RRGGBB [#111111] | ADMIN | no | none | CACHE_TTL | GLOBAL |
| `brand.action_color` | TEXT hex | [#FF3E8A] | ADMIN | no | none | CACHE_TTL | GLOBAL |
| `brand.contrast_check` | BOOL | [true] | DEVELOPER | yes | none | INSTANT | GLOBAL |
| `brand.logo_asset_id` | REF | [] | ADMIN | no | none | CACHE_TTL | GLOBAL |
| `brand.theme_preset` | ENUM | plain [plain] (no glass: company design guide) | ADMIN | no | none | CACHE_TTL | GLOBAL |

Theme live preview: colour edits render in a sandboxed preview pane before save. Save refused if any text/background pair fails WCAG 2.2 AA (4.5:1 text, 3:1 UI), mirroring the contrast test in ADR-030.

### 2.2 Catalog and categories (`catalog`)
| Key | Type | Range [default] | Editor | Crit | Dir | Applies |
|---|---|---|---|---|---|---|
| `catalog.max_images_per_listing` | INT | 1-20 [10] | ADMIN | no | none | INSTANT |
| `catalog.max_variants` | INT | 1-500 [100] | ADMIN | no | none | INSTANT |
| `catalog.require_size_chart` | BOOL | [false] | ADMIN | no | none | INSTANT |
| `catalog.auto_hide_oos_days` | INT | 0-365 [0] | ADMIN | no | UP | INSTANT |
| `catalog.category_tree_version` | INT | read-only [1] | DEVELOPER | yes | none | REBUILD |

### 2.3 Checkout and payment providers (`checkout`)
| Key | Type | Range [default] | Editor | Crit | Dir | Applies | Requires |
|---|---|---|---|---|---|---|---|
| `checkout.enabled` | BOOL | [true] | DEVELOPER | yes | DOWN | INSTANT | kill switch |
| `checkout.payment_request_hours` | INT | 1-720 [48] | ADMIN | no | DOWN | INSTANT | |
| `checkout.deposit_mode` | ENUM | full / percent [full] | ADMIN | no | none | INSTANT | |
| `checkout.deposit_percent` | INT | 1-100 [10] | ADMIN | no | none | INSTANT | deposit_mode=percent |
| `checkout.guest_allowed` | BOOL | [true] | ADMIN | no | DOWN | INSTANT | |
| `checkout.min_order_krw` | MONEY_KRW | 0-1,000,000 [0] | ADMIN | no | UP | INSTANT | |
| `payments.provider.primary` | ENUM | toss / portone / other [portone] | DEVELOPER | yes | none | RESTART | provider verified |
| `payments.provider.fallback` | ENUM | none + same list [none] | DEVELOPER | yes | none | INSTANT | provider verified |
| `payments.webhook_secret_ref` | SECRET_REF | presence only | DEVELOPER | yes | none | RESTART | env/secret manager |
| `payments.auto_refund` | BOOL | [false] | DEVELOPER | yes | none | INSTANT | self-test |

Secret values never enter `setting_value`. `SECRET_REF` shows masked presence and "last rotated" only.

### 2.4 Shipping and carriers (`shipping`)
| Key | Type | Range [default] | Editor | Crit | Dir | Applies |
|---|---|---|---|---|---|---|
| `shipping.free_threshold_krw` | MONEY_KRW | 0-1,000,000 [50000] | ADMIN | no | UP | INSTANT |
| `shipping.base_fee_krw` | MONEY_KRW | 0-30,000 [3000] | ADMIN | no | UP | INSTANT |
| `shipping.island_surcharge_krw` | MONEY_KRW | 0-50,000 [5000] | ADMIN | no | UP | INSTANT |
| `shipping.carrier.primary` | ENUM | list of configured carriers [] | DEVELOPER | yes | none | INSTANT |
| `shipping.dispatch_cutoff_hour` | INT | 0-23 [14] | ADMIN | no | none | INSTANT |
| `shipping.dispatch_days` | JSON | weekday set [mon-fri] | ADMIN | no | none | INSTANT |

Ordering rule: `shipping.free_threshold_krw` must be ≥ 0; `island_surcharge` validated per region table, not per key.

### 2.5 Returns policy (`returns`)
| Key | Type | Range [default] | Editor | Crit | Dir | Applies |
|---|---|---|---|---|---|---|
| `returns.window_days` | INT | 0-90 [7] | ADMIN | no | DOWN | INSTANT |
| `returns.require_photo` | BOOL | [true] | ADMIN | no | DOWN | INSTANT |
| `returns.auto_approve_under_krw` | MONEY_KRW | 0-200,000 [0] | ADMIN | no | UP | INSTANT |
| `returns.return_fee_krw` | MONEY_KRW | 0-30,000 [3000] | ADMIN | no | UP | INSTANT |

Money reversal policy (ADR-MRP-1) governs ordering of cancel, return, points and coupon reversal; these keys only feed it.

### 2.6 Promotions, coupons, points (`promo`)
| Key | Type | Range [default] | Editor | Crit | Dir | Applies |
|---|---|---|---|---|---|---|
| `promo.max_discount_pct` | INT | 1-90 [50] | ADMIN | no | UP | INSTANT |
| `promo.stack_limit` | INT | 1-5 [2] | ADMIN | no | DOWN | INSTANT |
| `points.earn_pct` | INT | 0-10 [1] | ADMIN | no | UP | INSTANT |
| `points.max_redeem_pct_of_order` | INT | 0-100 [30] | ADMIN | no | UP | INSTANT |
| `points.adjust_max` | INT | 1-1,000,000 [100000] | DEVELOPER | yes | UP | INSTANT |
| `coupon.default_expiry_days` | INT | 1-365 [30] | ADMIN | no | none | INSTANT |

`tightenOnly` (UP is looser, DOWN is tighter): `promo.max_discount_pct` and `points.adjust_max` cannot exceed compiled default without DEVELOPER and change_request.

### 2.7 Ads and campaigns (`ads`)
| Key | Type | Range [default] | Editor | Crit | Dir | Applies | Requires |
|---|---|---|---|---|---|---|---|
| `ads.enabled` | BOOL | [false] | DEVELOPER | yes | DOWN | INSTANT | kill switch |
| `ads.daily_budget_krw` | MONEY_KRW | 0-5,000,000 [0] | ADMIN | no | UP | INSTANT | ads.enabled |
| `ads.freq_cap_per_week` | INT | 1-7 [2] | ADMIN | no | UP | INSTANT | |
| `ads.brand_safety_level` | ENUM | strict / standard [strict] | ADMIN | no | DOWN | INSTANT | |

### 2.8 Notifications (`notify`)
| Key | Type | Range [default] | Editor | Crit | Dir | Applies |
|---|---|---|---|---|---|---|
| `notify.channel.push` | BOOL | [true] | ADMIN | no | DOWN | INSTANT |
| `notify.channel.sms` | BOOL | [false] | DEVELOPER | yes | none | INSTANT |
| `notify.channel.email` | BOOL | [true] | ADMIN | no | DOWN | INSTANT |
| `notify.quiet_start` / `notify.quiet_end` | INT | 0-23 [22 / 8] | ADMIN | no | none | INSTANT |
| `notify.template.<id>` | TEXT | per template, ≤500 [default] | ADMIN | no | none | INSTANT |
| `notify.max_per_day` | INT | 1-20 [4] | ADMIN | no | UP | INSTANT |

Templates are versioned like settings (history per key). Template text is locale-scoped (`LOCALE` scope), fallback en then ko.

### 2.9 i18n and locales (`i18n`)
| Key | Type | Range [default] | Editor | Crit | Dir | Applies |
|---|---|---|---|---|---|---|
| `i18n.default_locale` | ENUM | ko / en [ko] | DEVELOPER | yes | none | CACHE_TTL |
| `i18n.enabled_locales` | JSON | subset of the 21 locales in ADR-029 [ko,en] | ADMIN | no | DOWN | CACHE_TTL |
| `i18n.fallback_chain` | JSON | [en,ko] | DEVELOPER | yes | none | CACHE_TTL |
| `i18n.mt_enabled` | BOOL | [false] | ADMIN | no | none | INSTANT |

Disabling a locale is a dangerous direction: UI confirm shows the number of UGC items that fall back.

### 2.10 Search and recommendations (`search`)
| Key | Type | Range [default] | Editor | Crit | Dir | Applies |
|---|---|---|---|---|---|---|
| `search.default_sort` | ENUM | relevance / new / price_asc / price_desc [relevance] | ADMIN | no | none | INSTANT |
| `search.synonym_set_version` | INT | read-only [1] | ADMIN | no | none | REBUILD |
| `search.boost.recency` | DECIMAL | 0.0-3.0 [1.0] | ADMIN | no | none | INSTANT |
| `search.boost.seller_quality` | DECIMAL | 0.0-3.0 [1.0] | ADMIN | no | none | INSTANT |
| `reco.enabled` | BOOL | [true] | ADMIN | no | DOWN | INSTANT |
| `reco.max_items` | INT | 4-60 [20] | ADMIN | no | none | INSTANT |

### 2.11 AI features and budgets (`ai`)
| Key | Type | Range [default] | Editor | Crit | Dir | Applies | Requires |
|---|---|---|---|---|---|---|---|
| `ai.enabled` | BOOL | [false] | DEVELOPER | yes | DOWN | INSTANT | kill switch |
| `ai.monthly_budget_krw` | MONEY_KRW | 0-2,000,000 [100000] | DEVELOPER | yes | UP | INSTANT | ai.enabled |
| `ai.per_user_daily_calls` | INT | 0-200 [20] | ADMIN | no | UP | INSTANT | |
| `ai.budget_warn_pct` | INT | 50-100 [80] | ADMIN | no | none | INSTANT | |
| `ai.hard_stop_on_budget` | BOOL | [true] | DEVELOPER | yes | DOWN | INSTANT | |
| `ai.features.<name>` | BOOL | per feature [false] | ADMIN | no | DOWN | INSTANT | ai.enabled |

Budget alerts fire at `ai.budget_warn_pct`; `hard_stop_on_budget` makes the `ai` module refuse calls past the cap.

### 2.12 Trust and safety thresholds (`trust`)
| Key | Type | Range [default] | Editor | Crit | Dir | Applies | tighten |
|---|---|---|---|---|---|---|---|
| `trust.review_report_threshold` | INT | 1-50 [3] | ADMIN | no | UP | INSTANT | UP-only |
| `trust.auto_hide_on_reports` | BOOL | [true] | ADMIN | no | DOWN | INSTANT | |
| `trust.listing_appeal_days` | INT | 1-30 [7] | ADMIN | no | DOWN | INSTANT | |
| `trust.seller_suspend_threshold` | INT | 1-100 [10] | DEVELOPER | yes | UP | INSTANT | UP-only |

### 2.13 Fraud rules (`fraud`)
| Key | Type | Range [default] | Editor | Crit | Dir | Applies |
|---|---|---|---|---|---|---|
| `fraud.velocity_orders_per_hour` | INT | 1-100 [10] | DEVELOPER | yes | UP | INSTANT |
| `fraud.new_account_hold_hours` | INT | 0-168 [24] | DEVELOPER | yes | DOWN | INSTANT |
| `fraud.block_mode` | ENUM | observe / review / block [review] | DEVELOPER | yes | DOWN | INSTANT |
| `fraud.rule.<id>.enabled` | BOOL | per rule [true] | DEVELOPER | yes | DOWN | INSTANT |
| `fraud.rule.<id>.weight` | DECIMAL | 0-10 [1.0] | DEVELOPER | yes | UP | INSTANT |
| `fraud.review_score` / `fraud.block_score` | INT | 1-100 [50] / [80] | DEVELOPER | yes | UP | INSTANT | block_score > review_score |

`fraud.block_mode` = `block` requires a fraud dry-run report from the last 7 days (self-test gate, 1.8).

### 2.14 Seller policies, fees, payouts (`seller`)
| Key | Type | Range [default] | Editor | Crit | Dir | Applies | Scope |
|---|---|---|---|---|---|---|---|
| `seller.commission_pct` | DECIMAL | 0-50 [10] | DEVELOPER | yes | UP | INSTANT | SELLER (override) |
| `seller.listing_fee_krw` | MONEY_KRW | 0-10,000 [0] | DEVELOPER | yes | UP | INSTANT | |
| `seller.payout_schedule` | ENUM | daily / weekly / monthly [weekly] | DEVELOPER | yes | none | INSTANT | |
| `seller.payout_min_krw` | MONEY_KRW | 0-1,000,000 [10000] | DEVELOPER | yes | UP | INSTANT | |
| `seller.payout_hold_days` | INT | 0-60 [7] | DEVELOPER | yes | DOWN | INSTANT | |
| `seller.verification_required` | BOOL | [true] | DEVELOPER | yes | DOWN | INSTANT | |

`seller.commission_pct` and `seller.payout_hold_days` support per-seller override rows (scope `SELLER`), each override is a `setting_value` row keyed `seller.<id>.<key>` and is always critical when raising a fee.

### 2.15 Security (`security`)
| Key | Type | Range [default] | Editor | Crit | Dir | Applies |
|---|---|---|---|---|---|---|
| `security.mfa_required_admin` | BOOL | [true] | DEVELOPER | yes | DOWN | INSTANT |
| `security.session_idle_minutes` | INT | 5-43200 [60] | DEVELOPER | yes | UP | INSTANT |
| `security.session_max_hours` | INT | 1-720 [168] | DEVELOPER | yes | UP | INSTANT |
| `security.ip_allowlist_console` | JSON | CIDR list [] | DEVELOPER | yes | UP | INSTANT |
| `security.rate_limit.auth_per_min` | INT | 5-200 [20] | DEVELOPER | yes | UP | RESTART |
| `security.rate_limit.api_per_min` | INT | 30-2000 [300] | DEVELOPER | yes | UP | RESTART |
| `security.password_min_len` | INT | 8-64 [10] | DEVELOPER | yes | UP | INSTANT |

Lockout guard (1.4) applies to any change that raises auth-factor minimums or sets `ip_allowlist_console` to exclude the caller's current IP.

### 2.16 Maintenance and kill switches (`ops`)
| Key | Type | Range [default] | Editor | Crit | Dir | Applies |
|---|---|---|---|---|---|---|
| `ops.maintenance_on` | BOOL | [false] | DEVELOPER | yes | none | INSTANT |
| `ops.maintenance_message` | TEXT | ≤200 [""] | DEVELOPER | yes | none | INSTANT |
| `ops.maintenance_allow_roles` | JSON | [DEVELOPER] | DEVELOPER | yes | UP | INSTANT |
| `ops.read_only_mode` | BOOL | [false] | DEVELOPER | yes | none | INSTANT |
| `ops.disabled_features` | JSON | feature keys [] | DEVELOPER | yes | none | INSTANT |

Maintenance and read-only are written to the public config (1.5) so clients show the banner without a restart.

### 2.17 App version gating and forced update (`app`)
| Key | Type | Range [default] | Editor | Crit | Dir | Applies |
|---|---|---|---|---|---|---|
| `app.min_version.customer_ios` / `_android` / `_web` | SEMVER | [1.0.0] | DEVELOPER | yes | UP | INSTANT |
| `app.latest_version.<platform>` | SEMVER | [1.0.0] | ADMIN | no | none | INSTANT |
| `app.update_message.<locale>` | TEXT | ≤200 [""] | ADMIN | no | none | CACHE_TTL |
| `app.force_update_mode` | ENUM | soft / hard [soft] | DEVELOPER | yes | UP | INSTANT |

Raising `min_version` is the dangerous direction: confirm shows the count of installs below the new floor (from client telemetry, see 2.19). Hard mode blocks the app shell with the update message and stays reachable for the update link only.

### 2.18 Integrations (`integrations`)

Implemented. Owner (DEVELOPER) sets provider credentials at runtime; no redeploy. ADMIN may view status and run Test connection, nothing else.

| Key | Type | Editor | Crit | Notes |
|---|---|---|---|---|
| `integrations.<vendor>.enabled` | BOOL, default true | DEVELOPER | yes | Kill switch. Off = dormant. Turning off is never gated (1.8). |
| `integrations.toss.mode` | ENUM test/live | DEVELOPER | yes | A DB-sourced Toss key must match the mode (`test_` vs `live_`). |
| `integrations.toss.client_key` | TEXT | DEVELOPER | yes | Public key, stored as a plain setting. |
| `integrations.toss.secret_key`, `.webhook_secret` | SECRET_REF | DEVELOPER | yes | Write-only. Change request only. |
| `integrations.solapi.api_key`, `.api_secret` | SECRET_REF | DEVELOPER | yes | Write-only. |
| `integrations.solapi.sender`, `.pf_id` | TEXT | DEVELOPER | yes | Sender number and Kakao channel pfId. |
| `integrations.solapi.template_codes` | JSON | DEVELOPER | yes | `{"ko.ORDER_SHIPPED": "KA01TP..."}`, consulted before the static notify config. |
| `integrations.juso.confm_key` | SECRET_REF | DEVELOPER | yes | Write-only. |
| `integrations.maps.kakao_api_key` | SECRET_REF | DEVELOPER | yes | Kakao Local REST key. No runtime consumer yet. |

Mechanics:
- Secrets are stored in `integration_secret` as AES-256-GCM envelopes (`FieldCipher`, data key from the configured DataKeyProvider). Plaintext exists only in memory for the request.
- A secret write is `POST /v1/admin/change-requests` with the plaintext value (empty string clears). The change request stores the envelope, never the plaintext. Apply needs the 24 h cooldown and step-up, as for every critical key.
- The API returns only `{set, last4, updatedAt, updatedBy}` for a secret. Audit rows and change-request responses carry `{"redacted": true}`.
- Adapters resolve control-center value first, env fallback second (`IntegrationCredentials` in `system.api`). Secret reads are cached 30 s and dropped on local apply. Other instances converge within the TTL.
- Status per vendor: `DORMANT` (disabled or unconfigured), `ERROR` (last Test connection failed), `ACTIVE`. An unset provider boots and stays dormant.
- Test connection: `POST /v1/admin/integrations/{vendor}/test`. One harmless call per provider: Toss looks up a random order id (NOT_FOUND means the key is accepted); SOLAPI reads `/cash/v1/balance`; juso runs one sample address search; Kakao Local runs one address search. The result is stored in `integration_status` with a fixed message. CI uses fakes, never real calls.
- SMS and AlimTalk use SOLAPI only while credentials exist. Without them, the `kovil.notify.*.provider` behaviour applies (`local` logs, otherwise fail closed).

Not done (follow-up): payout (`kovil.toss-payout`) and cash receipt (`kovil.cash-receipt`) still read env only. Customer app still takes its Toss client key from build config. Kakao Local has no geocoding consumer; Naver Maps is not supported.

### 2.19 Data retention, privacy, observability (`data`)
| Key | Type | Range [default] | Editor | Crit | Dir | Applies |
|---|---|---|---|---|---|---|
| `data.retention.logs_days` | INT | 7-730 [90] | DEVELOPER | yes | UP | INSTANT |
| `data.retention.orphan_upload_days` | INT | 7-365 [30] | ADMIN | no | UP | INSTANT |
| `data.retention.deleted_account_days` | INT | 30-1825 [365] | DEVELOPER | yes | UP | INSTANT |
| `data.privacy_officer` | TEXT | ≤80 [] | ADMIN | no | none | CACHE_TTL |
| `obs.alert_channels` | JSON | [] | ADMIN | no | none | INSTANT |
| `obs.error_rate_alert_pct` | DECIMAL | 0.1-50 [2.0] | ADMIN | no | UP | INSTANT |
| `obs.quiet_hours` | JSON | {start,end} [22-8] | ADMIN | no | none | INSTANT |
| `obs.install_version_report_enabled` | BOOL | [true] | DEVELOPER | yes | DOWN | INSTANT |

### 2.20 Developer tools (`dev`)
| Key / action | Editor | Crit | Notes |
|---|---|---|---|
| `dev.seed_demo` | DEVELOPER | yes | non-prod only, refused when `env=prod` |
| `dev.clear_demo` | DEVELOPER | yes | non-prod only |
| `dev.cache_flush` | DEVELOPER | no | records history |
| `dev.feature_check_run` | DEVELOPER | no | writes `feature_check` |
| `dev.export_settings` | DEVELOPER | no | JSON of non-secret settings, step-up |
| `dev.import_settings` | DEVELOPER | yes | dry-run diff first, change_request applies |

## 3. Role visibility matrix

| Actor | Sees | Edits |
|---|---|---|
| DEVELOPER | all groups, all keys, secret presence, history, schedules | all, critical via change_request |
| ADMIN | groups marked non-critical, read-only view of critical | non-critical with step-up on dangerous direction |
| SELLER | own seller overrides and payout settings (read-only except own payout method) | seller-scope self service only |
| Others | none | none |

Capability endpoint returns the matrix per key. Hidden rows are removed server-side (404 for route, not just UI).

## 4. Console experience

1. Global settings search: Ctrl+K palette indexes keys, labels, descriptions, and group names. Results open the field, not the group. Search returns only keys the caller can see.
2. Schema-driven forms: one renderer driven by the spec registry (type, bounds, enum choices, help text). No hand-written form per key except custom widgets (colour picker, CIDR list, template editor).
3. Diff preview and confirm: before any save, show old/new per changed key with `dangerDirection` badge. Dangerous direction requires typing the key name or the verb ("Lower checkout.payment_request_hours") on the button.
4. Scheduled changes: "apply at" picker on the save bar, list of pending schedules with cancel.
5. Version history and one-click rollback: per-key drawer lists `setting_history` with actor, time, old/new; rollback button creates a new version.
6. Per-role visibility: navigation and rows come from the capability endpoint, no client-side role checks.
7. Theme live preview: sandboxed preview of brand colours and the glass theme, with contrast badges per pair.
8. Dashboard widget customization: each role picks widgets from a registry (orders today, payouts due, AI budget, fraud queue, app versions below floor, system health). Layout saved per user, not global.
9. System health page: checks for DB, queue depth, outbox lag, payment webhook lag, SMS/push delivery rate, AI budget burn, app version distribution, last backup, and each integration status. Each check links to the setting that controls it.
10. Job state: list polls only while a job is running.

## 5. Live propagation and client SDK

- Shared package `packages/config` exposes `useSetting(key)`, `useFlag(key)`, `useCapabilities()`. Backed by the public config doc, SSE stream, and a 30 s poll fallback.
- Customer web, customer app, and console use the same hooks. Console also gets audience-scoped keys.
- Removing a flag (ADR-028, within 60 days of full rollout) is a lint rule on the registry, not a manual step.

## 6. Test and rollout checklist

- Registry unit tests: every key has type, default, bounds, scope, editors, and dangerDirection. Round-trip JSON schema.
- Contract test: capability matrix checked cell-by-cell against a fixture file.
- Integration: group save is all-or-nothing (rejected entry leaves zero rows changed). Critical key forces change_request. History row written in same transaction.
- Invalid stored value falls back to env then default, logged once.
- Scheduled apply: re-validation on apply, cancel path, critical path still needs change_request.
- SSE: version bump reaches client within 2 s on a two-instance test.
- Accessibility: every control has a label; dangerous-direction confirm is keyboard reachable; contrast tests stay green.

## 7. Out of scope for this spec

- Per-tenant or per-country overrides beyond `SELLER` and `LOCALE`.
- Custom roles beyond the current role model.
- Automatic rollback on error spike (noted as a follow-up in observability, not built here).

## 8. Owner-blocked items

- Second DEVELOPER account (break-glass, ADR-019) must exist before critical changes can be approved by a second person.
- Payment and SMS vendor purchases gate `integrations.*.verified`.
- Push delivery stats (2.19) need the push vendor chosen.
