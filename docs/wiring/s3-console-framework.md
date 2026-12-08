# Wiring: s3-console-framework slice

Framework only, no screens. Settings screens (s4 or console owner) compose these pieces.

## Files

- `apps/console/src/settings/schema/` types (`SettingSpec`, `KeyCapability`), client validators, `labelKey`/`helpKey`.
- `apps/console/src/settings/api/` typed client `createSettingsApi(api)` over the shared `ApiClient`, wire types.
- `apps/console/src/settings/framework/` `SchemaForm`, `FieldRenderer`, widgets (COLOR, CIDR_LIST, TEMPLATE), `DiffPreview`, `SaveBar`, `SchedulePicker`, `ScheduleList`, `HistoryDrawer`, `SettingsPalette` + `useCtrlK`, pure helpers (`searchSettings`, `changedEntries`, `isDangerous`, `validateApplyAt`). Barrel: `framework/index.ts`.
- Tests: `apps/console/src/settings/__tests__/framework/` (validators, danger gate, draft diff, schedule window, search, api client, per-type renderer, diff keyboard path). Harness is hand-rolled, no new dev dependency.

## Endpoints the client calls (s1 must confirm or rename)

| Method | Path | Source |
|---|---|---|
| GET | `/v1/me/capabilities` | spec 1.4 |
| GET | `/v1/admin/settings/registry` | assumed, spec 1.1 mirror |
| POST | `/v1/admin/settings/diff` | spec 1.6 |
| POST | `/v1/admin/settings/batch` | spec 1.3 group save |
| GET | `/v1/admin/settings/{key}/history` | spec 1.2 |
| POST | `/v1/admin/settings/{key}/rollback?to={v}` | spec 1.6 |
| GET, POST | `/v1/admin/settings/schedules` | spec 1.7 |
| POST | `/v1/admin/settings/schedules/{id}/cancel` | spec 1.7 |

Step-up: client sends `X-Step-Up-Token`. Existing `auth/stepUp.ts` expects 412 `STEP_UP_REQUIRED`, spec 1.4 says 403 `stepup_required`. Reconcile before wiring. Use `withStepUp` around `save`/`rollback`/`schedule`.

No OpenAPI written: this slice adds no server routes. s1 owns `docs/openapi-pending/` for the endpoints above.

## Shell / router

None. No route or NAV entries added here. The settings screen mounts `SettingsPalette` with `useCtrlK(toggle)` in the console shell (`ui/Shell.tsx`), once.

## i18n

- `packages/i18n/locales/pending/s3-console-framework.{en,ko}.json`: `cc.*` framework copy (errors, badges, diff, save bar, schedule, history, palette).
- Label and help copy per key comes from the registry owner under `cc.key.<key>` and `cc.help.<key>`. Missing copy shows the raw key.
- Pending files are not loaded by `apps/console/src/i18n/index.ts` until merged into `en.json` / `ko.json`.

## Styling

ADR-030 rev.3 white: `#FFFFFF` page, `#F5F5F7` grouped surfaces, ink `#1D1D1F`, secondary `#515157`, tertiary `#6E6E73`, saffron `#FFB547` CTA fill only, danger `#C0152F` (from `packages/ui/tokens.json`). Console does not depend on `@kovil/ui`, so tokens are hard-coded hex. Switch to the token package when the console adds the dependency.

## Open items

- Client-side danger direction for ENUM and list values uses choice index and length. Server `dangerDirection` on each `DiffEntry` is authoritative. Unordered changes (reset to null) fail closed to the confirm gate.
- Snapshot tests replaced by per-type DOM assertions so no `.snap` file is generated.
