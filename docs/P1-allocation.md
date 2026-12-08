# P1 Core backend · build allocation

Binding inputs: `00-decisions.md` (ADR-002/003/004/009/010/012/019/039/041), `03-architecture.md` §9 (schema), §10 (API), §11 (modules), `04-platform.md` §13, `05-roadmap.md` P1 exit, `backlog.yaml` E01–E03. Contract: `packages/api/openapi.yaml` v0.2.0 (46 paths, 51 operations).

## 1. Migrations

Baseline V1–V6 (prior art) is applied and is never edited. New work starts at V7 (ADR-003).

| Migration | Owner | Content |
|---|---|---|
| `V7__identity.sql` | auth+user | Expand `users` (nullable `phone`, `email_bidx`, `email_enc`, names, `country_code`, status `LOCKED`). New `identity` (provider, subject, secret_hash), `user_role` (multi-role grants, granted_by), `consent`. Reshape `otp_codes` (target kind, blind-index target, purpose, HMAC hash, attempts, 5 min TTL). `refresh_tokens` gets reuse detection via `family`. |
| `V8__rbac_audit_settings.sql` | audit+system+rbac | `permission`, `role_permission` (seeded from ADR-012 matrix, repeatable `R__` seed or versioned insert). `audit_log` expand: `seq`, `actor_role`, `target_type`, `target_id`, `request_id`, `before`, `after`; append-only trigger (UPDATE/DELETE raise); monthly partition job. `change_request` (24 h cooldown). `system_settings` keeps `critical`; seed critical keys. |
| `V9__seller_catalog.sql` | seller+catalog | `seller_application` (REQUESTED, VERIFYING, APPROVED, REJECTED). `seller_profiles` expand: encrypted reg no and sales reg no, kyc_status, tier, payout_status. `categories`: keep `names` jsonb. `products`: drop/re-add status CHECK to add `TAKEN_DOWN`, add `version`. New `product_variant` (size, color, stock). `size_chart` rows. |

Each migration starts with `SET lock_timeout = '3s'`. Indexes on existing tables use `CREATE INDEX CONCURRENTLY` in a non-transactional migration (§9.9).

Blocking decisions for the lead (not resolved here):
1. **Key type.** ADR-003/§9.8 require UUIDv7 PKs. V1 uses `BIGINT GENERATED ALWAYS AS IDENTITY` for `users`, `products`, `categories`, `seller_profiles`, `audit_log`. Two options: (a) keep BIGINT internally and expose UUID `public_id` columns (smallest diff, deviates from §9.8); (b) new UUID tables and retire the baseline in a later contract step (matches §9.8, more work). Recommendation: (a) for P1, record it as an ADR amendment. The API stays UUID either way.
2. **Phone as the only user key.** V1 `users.phone` is `NOT NULL UNIQUE` and blocks email-only foreigners (ADR-009). V7 relaxes it.
3. **Plaintext PII in baseline.** `otp_codes.phone`, `users.phone`, `seller_profiles.biz_reg_no` are plaintext. ADR-039 and T03-02 require envelope encryption plus blind index. Expand: add encrypted columns, backfill, drop plaintext in a later release.
4. **Status names.** Backlog F03-04 says DRAFT/REVIEW/ACTIVE/SUSPENDED. V1 CHECK and the console use DRAFT/PENDING_REVIEW/REJECTED/LIVE/PAUSED/DELISTED (+TAKEN_DOWN). Contract uses the V1+console set.

## 2. Java ownership

Existing modules: `auth`, `user`, `audit`, `system`, `seller`, `catalog`, `shared` (OPEN), plus `order`, `payment`, `settlement` (out of P1, untouched). Add `rbac` (new `package-info.java`, `@ApplicationModule`).

**Builder A: auth + user** (`com.kovil.auth`, `com.kovil.user`)
- Customer: password sign-up/sign-in (Argon2id, HIBP port), email/phone OTP (SOLAPI and SES behind ports, mock adapters), refresh rotation, logout, passkey stubs (flag `auth.passkey`, off).
- Staff login: `/v1/admin/auth/*`, `/v1/admin/me` (owned here).
- `/v1/me`, `/v1/me/locale`, `/v1/me/roles`, `/v1/me/permissions` (permission read via rbac port).
- `/v1/admin/users/{id}/status`.
- Also builds `shared/crypto` (AES-256-GCM envelope with KMS port, local env key validated at startup, HMAC blind index) and `shared/ratelimit` (Bucket4j on Caffeine, 429 problem). C consumes both. Build these first.

**Builder B: audit + system + rbac** (`com.kovil.audit`, `com.kovil.system`, `com.kovil.rbac`)
- `rbac`: `Role`, `Permission` constants, `PermissionEvaluator` (30 s cache), role grant/revoke endpoints `/v1/admin/users/{id}/roles` (guard rules: no self edit, ADMIN cannot grant ADMIN/DEVELOPER), deny-by-default config.
- `audit`: `AuditWriter` (append only, chainer job, verifier), `GET /v1/admin/audit-logs`.
- `system`: `GET/PUT /v1/admin/settings`, `/v1/admin/change-requests` (create, apply, cooldown, step-up stub 412), critical guard (DEVELOPER only).
- Depends on A for `user` lookups (`rbac` → `user` ports only).

**Builder C: seller + catalog** (`com.kovil.seller`, `com.kovil.catalog`)
- `seller`: `/v1/seller-applications` (create, `/me`), `/v1/seller/profile`, admin `/v1/admin/seller-applications/{id}/approve|reject`, `/v1/admin/sellers`. State machine REQUESTED→VERIFYING→APPROVED|REJECTED (guard + tests). `SellerRequestSubmitted` via outbox.
- `catalog`: `/v1/categories` (tree), `/v1/products` (cursor, filters), `/v1/categories/{slug}/products`, `/v1/products/{id}`, `/v1/seller/products` CRUD + `/submit`, admin `/v1/admin/products/review|{id}|{id}/approve|reject`. Status machine DRAFT→PENDING_REVIEW→LIVE|REJECTED, LIVE→PAUSED|DELISTED|TAKEN_DOWN; illegal transitions rejected.
- Admin endpoints live in the owning module (catalog owns `/v1/admin/products/**`, seller owns `/v1/admin/sellers*`). No cross-module admin facade, so no Modulith cycle.

Dependency direction (ADR-enforced via ArchUnit): `catalog`→`seller` (seller_id ownership, ports only); `rbac`→`user`; `auth`→`user`, `rbac`; `audit` takes no inbound deps except `shared`; `system`→`audit`. Everything depends on `shared`.

## 3. Shared types (placement)

Pre-existing: `shared/id/Ids` (UUIDv7), `shared/money/Krw` (long KRW). Build-order: the lead or builder A lands `shared` first, then A/B/C proceed in parallel.

| Type | Package | Owner |
|---|---|---|
| `Role` enum (DEVELOPER, ADMIN, STAFF, SELLER, CUSTOMER), `Permission` constants | `shared.security` | B (rbac) |
| `ProblemDetails` handler, `ErrorCode` constants (codes listed in openapi.yaml responses) | `shared.web` | A |
| `CursorPage<T>` + opaque cursor codec, `Limit` clamp (1–100) | `shared.web` | A |
| `FieldCipher`, `BlindIndex` ports + local adapter | `shared.crypto` | A |
| `RateLimiter` port, Bucket4j adapter | `shared.ratelimit` | A |
| `Clock` bean (testable OTP TTL) | `shared.time` | A |
| `Ids`, `Krw` | existing | none |

Everything JSON-facing: `Krw` serializes as a bare integer, IDs as UUID strings, dates as RFC 3339 UTC.

## 4. App-client changes needed

**apps/customer (`src/api`)**: auth paths already match the contract. Changes:
- `types.ts` `Session`: add `refreshToken: string | null`.
- `types.ts` `Role`: contract enum is wider (DEVELOPER|ADMIN|STAFF|SELLER|CUSTOMER). Widen or keep the narrow type and accept the superset.
- `catalog.ts` `NewProductDraft.category: string` → `categoryId: string` (UUID). Form must pick from `GET /v1/categories`.
- `Variant`: contract has `stock` and no `id` on drafts. Matches.
- `Product` shape matches `ProductDetail`. No change.
- `listProducts` filter params (`q`, `limit`) match; add `cursor` on pagination.

**apps/console (`src/api`)**:
- Audit: `/v1/admin/audit` → `/v1/admin/audit-logs`. Query `actor` → `actorId`; add `targetType`. `AuditEntry`: `actorId`, `target` → `targetType`/`targetId`, `createdAt` → `occurredAt`, `detail` → `before`/`after`.
- Users: `setRole` → `PUT /v1/admin/users/{id}/role` (atomic swap; replaced the old grant-then-revoke pair). Grant/revoke endpoints `/v1/admin/users/{id}/roles` remain. `AdminUser.role` → `roles[]`. `setStatus` `SUSPENDED` → `LOCKED`. `phone` → `phoneMasked`.
- Settings: `saveSetting` now may return 202 with a `ChangeRequest` for critical keys. Return type must be a union; the UI shows the cooldown. `SettingItem.value` is any JSON value, not string.
- `/v1/admin/me`: contract returns `roles[]` (console has `role`). Align.
- `ListingStatus` (console) ⊂ `ProductStatus`. Acceptable as a subset.
- Out of P1 (keep as mocks or feature-flag): `kpis`, `orders`, `campaigns`.

**apps/web (`lib/api.ts`)**: paths match after the contract addition. Shape changes:
- Summary: `name` → `title`; `imageUrl` → `thumbnailUrl`; add `brand`.
- Detail: `description` is not in the contract yet (add to `ProductDetail` or drop). `imageUrl` → `images[0]`. `inStock` is absent; derive from variants.
- `sizeChart: {headers, rows}` → `SizeRow[]` (`size`, `chestCm`, `waistCm`, `lengthCm`).
- `variants {id,label,priceKrw,inStock}` → `{id,size,color,stock}`.
- `seller {businessName, mailOrderNumber, businessRegNumber, ...}` → `{name, mailOrderNo, businessNo, ...}`.
- `fit` must be a non-null `Fit` enum.

## 5. Contract vs architecture §10.2 divergences

- OTP: `POST /v1/auth/otp/send` (§10.2) → split `/v1/auth/otp/email` and `/otp/phone` (app shape). Login: `/v1/auth/login` → `/v1/auth/password/sign-in`.
- Audit: backlog `/v1/audit-logs` vs §10.2 `/v1/admin/audit-logs`. Contract uses the admin path.
- Feature flags, seller payouts, cart, orders, ads, content: not in P1 contract.

## 6. Open risks

- `openapi.yaml` is 2198 lines, over the 800-line file rule. Split by tag into `$ref` fragments if the lint/drift tooling supports it. Left as one file for now.
- Passkey, Turnstile and SOLAPI are stubs. Real sends are P3.
- Admin `Idempotency-Key` on change-requests is optional in the contract; decide whether it is required.
