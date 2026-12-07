# s4 console screens: wiring

Status: partial. Blocked on s3 framework (not in this worktree: no `SettingSpec` registry, no `/v1/me/capabilities`, no settings field renderer, no `apps/console/src/settings/` tree).

## Built (pure logic, no s3 dependency)
- `apps/console/src/settings/screens/contrast.ts`: WCAG AA badges per text/background pair (same maths as `packages/ui/test/contrast.test.mjs`), `canSave` gate.
- `apps/console/src/dashboard/widgetRegistry.ts`: widget registry, `visibleWidgets(capabilities)`, `resolveLayout(saved, capabilities)` for per-user saved layouts. Capability keys `dashboard.widget.<id>` are proposed, to be confirmed by the capability endpoint.
- `apps/console/src/health/checks.ts`: nine health checks, each with `controlKey` (setting it links to) or null (infra-only). `controlLink` returns `/settings?key=<key>`; route shape is a guess until s3 lands.
- i18n pending: `packages/i18n/locales/pending/s4-console-screens.{en,ko}.json`.
- Tests: `apps/console/src/settings/__tests__/screens/contrast.test.ts`, `apps/console/src/dashboard/widgetRegistry.test.ts`, `apps/console/src/health/checks.test.ts` (vitest; not run, no local npm install; logic verified with node strip-types).

## Not built (needs s3)
- Category screens (store, catalog, checkout, shipping, returns, promo, ads, notify, i18n, search, ai, trust, fraud, seller, data/obs).
- Theme live preview pane, Ctrl+K search, diff/confirm, schedule, history drawer.
- Dashboard page renderer and health page UI.
- Role-driven nav from capability endpoint.

## Routing
- Console router: none added in this slice (`apps/console/src/router.tsx` untouched).
