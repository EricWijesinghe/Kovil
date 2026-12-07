# privacy-ui wiring (wave 13)

Files outside this slice that need a one-line edit by the merge agent:

- `apps/customer/app/(shop)/(tabs)/profile.tsx` after line 32 (the `legal.title` button), add:
  `<Button label={t("privacy.title")} kind="glass" onPress={() => router.push("/(shop)/settings/privacy")} />`
- `apps/customer/app/(shop)/checkout.tsx` after `<PaymentMethodPicker ... />` (line 78), add:
  `<PaymentTrustLine />` and import it from `../../src/components/PaymentTrustLine`.
- Stack: no edit. `settings/privacy` is not declared in `(shop)/_layout.tsx` and uses the default route, as `settings/legal` does.

i18n: merge `packages/i18n/locales/pending/privacy-ui.{en,ko,zh-Hans,vi}.json` into the locale files. `payment` already exists top-level in en/ko, so deep-merge `payment.trust.line`. `privacy` is new. Non-en/ko keys are optional (runtime falls back to en).

OpenAPI: no new endpoints. Uses existing `/v1/me/privacy/{consents,acceptances,deletion,exports,exports/{id}}` and `/v1/me/consents/marketing` (PUT) plus `/v1/me/consents` (GET), all in `packages/api/openapi.yaml`. `docs/openapi-pending/privacy-ui.yaml` intentionally not created.

Backend gaps (not fixed here, owner: privacy module):
- `POST /v1/me/privacy/deletion` accepts `{confirm:true}` with no re-auth. The app gates it with a typed `DELETE` phrase only. Server-side step-up (recent login or `X-Step-Up-Token`) is the real re-auth; add it before launch.
- No `GET` for the caller's latest export. The app keeps the export id in memory only; reopening the screen loses it.
- No endpoint serves the current MARKETING notice version. `notifications/prefs.ts` falls back to `"1.0"` (existing shortcut).
