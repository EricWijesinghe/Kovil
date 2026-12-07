# s5 live propagation: wiring

Slice owner: s5. Migration: none (epoch lives in a `system_settings` row, key `live.epoch`).

## Backend (package `com.kovil.system.live`, controller `system/api/PublicConfigController`)

Endpoints:
- `GET /v1/config/public?audience=customer|console`: ETag (SHA-256 truncated), `Cache-Control: public, max-age=30`, `If-None-Match` gives 304. `console` needs `setting:read`, else 403.
- `GET /v1/config/stream?audience=...`: SSE, event `config`, `id` = epoch version, `data` = `{key, version}`. Filtered by audience allowlist (`LiveAudience`). `Last-Event-ID` replays a newer version on connect.

Required wiring outside this slice (not edited here, owned by other slices):
1. Every writer must call `ConfigEpoch.bump(key)` inside its own `@Transactional` method (it is `MANDATORY`, so it fails fast without a tx):
   - `system/SettingsService.update` after `settings.update(...)` (also for change-request apply path).
   - `system/FeatureFlagService.save` after `repository.upsert(...)`.
   - Any scheduled/rollback writer added by the control-center slice.
2. `backend/kovil-app/.../auth/internal/SecurityConfig.java` `PUBLIC_GET_ROUTES`: add `/v1/config/public` and `/v1/config/stream`. The controller carries `@PreAuthorize("permitAll()")`, but the URL rule must also allow anonymous GET.
3. Poll interval: `kovil.live.poll-ms` (default 1000). Propagation bound = poll interval plus commit time, well inside 2 s.
4. `system_settings` row `live.epoch` now exists at runtime and shows in `GET /v1/admin/settings`. Exclude it in that list if the admin UI should not show it.

Tests (no Docker): `ConfigStreamHubTest`, `EpochPropagationTest` (two instances sharing one store, 2 s bound, stream drop then replay), `PublicConfigServiceTest`. JDBC `JdbcEpochStore` is not covered by a test yet (needs Testcontainers).

## Client SDK (`packages/config/live`, export `@kovil/config/live`)

- `createLiveClient({baseUrl, audience, fetch?, createEventSource?, pollIntervalMs?, maxStreamFailures?, streamRetryEveryPolls?})`.
- Mode: stream (SSE) to polling (30 s) after 3 failures or a closed source. Retries the stream every 5 polls. `onopen` refetches to catch up.
- Hooks: `LiveProvider`, `useSetting(key, fallback)`, `useFlag(key, fallback)`, `useCapabilities()`.
- Tests: `packages/config/live/client.test.ts` (vitest; run it from a workspace that has vitest, the package has none).

## Customer web (`apps/web`)

- `apps/web/config/live.ts` exports `createWebLiveClient(apiBaseUrl)`. Mount in the root layout: `<LiveProvider client={createWebLiveClient(API_ORIGIN)}>` (client component). The origin must come from the app env.

## Customer app (`apps/customer`)

- `apps/customer/src/config/live.ts` exports `createAppLiveClient()`. Mount in `app/_layout.tsx` inside the root providers: `<LiveProvider client={liveClient}>`. React Native has no EventSource, so it polls (30 s, ETag).

## Console (`apps/console`, not in this slice's scope)

- Create the client with `audience: "console"` (needs a token for SSE, so pass the bearer via a fetch wrapper; `EventSource` cannot set headers, so use a short-lived stream ticket or the polling path for console v1).
- Mount `<LiveProvider>` in `apps/console/src/router.tsx` (or the Shell that wraps the routes).

## Known limits

- shortcut: no SSE heartbeat comment, proxies with idle timeouts may drop quiet streams, the client then polls, upgrade to a `: ping` every 25 s.
- shortcut: client refetches the whole public doc (small, ETag) rather than only changed keys.
- shortcut: flag allowlists are empty; add keys to `LiveAudience` when a flag is meant for clients.
