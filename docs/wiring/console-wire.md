# Wiring: console-wire slice

Shared files this slice does not edit. Merge agent or console owner applies:

1. `apps/console/src/router.tsx`: import `TakedownQueueScreen` from `./trust/TakedownQueueScreen` and add
   `route("/trust/takedowns", TakedownQueueScreen),` directly after `route("/trust", TrustQueueScreen),`.
   Without it the takedown queue screen is unreachable.
2. `apps/console/src/auth/policy.ts` `SCREEN_MIN_ROLE`: add `trustTakedowns: "STAFF",` (read). Decision buttons are gated to ADMIN inside the screen.
   `ScreenKey` derives from this object, so step 3 fails typecheck until this is added.
3. `apps/console/src/ui/Shell.tsx` `NAV`: add
   `{ key: "trustTakedowns", to: "/trust/takedowns", label: "trust.takedowns.title" },` after the `trust` entry.
4. i18n: `packages/i18n/locales/pending/console-wire.{en,ko}.json` holds the trust/media/lookup keys that were missing from locales. Merge into `en.json` / `ko.json`. `trust.takedowns.title` is the nav label.
5. OpenAPI: `docs/openapi-pending/console-wire.yaml` lists contract gaps (sanction list GET, request bodies for report decision and sanction issue, response schemas). Fold into `packages/api/openapi.yaml`, then regenerate `packages/api/src/schema.ts`.
