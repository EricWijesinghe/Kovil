# manager

KOVIL Manager: the mobile app for ADMIN and STAFF (iOS, Android APK/AAB). Expo SDK 58, Expo Router, `@kovil/ui`.
Korean by default (English switch in More). Prototype admin styling on mobile: dark app bar with the red ADMIN chip,
white content, no glass, blur or shadows.

It calls the same staff API as `apps/console`, with the same role rules (`src/auth/policy.ts`; `policy.test.ts` fails
when it drifts from `apps/console/src/auth/policy.ts`). The server enforces every permission; the app only hides what a
role cannot use.

## Sections

| Section                                                                                   | Min role            | Endpoints                                                                      |
| ----------------------------------------------------------------------------------------- | ------------------- | ------------------------------------------------------------------------------ |
| Dashboard (today counts, 14-day sales and sign-ups)                                       | STAFF               | `GET /v1/admin/dashboard`                                                      |
| Seller applications and KYC (approve, reject with reason)                                 | STAFF               | `/v1/admin/seller-applications`                                                |
| Product review (registered/edited per KST day, approve, reject, delete with coded reason) | STAFF               | `/v1/admin/products/*`                                                         |
| Orders: tracking anomalies, order search and detail, order chat                           | STAFF               | `/v1/admin/orders*`, `/v1/admin/chat/orders/*`                                 |
| Help-request claims, discretionary refund request                                         | STAFF               | `/v1/admin/returns*`                                                           |
| Overdue chats (KOVIL 고객센터 joins and replies)                                          | STAFF               | `/v1/admin/chat/escalations*`                                                  |
| Reports: products, members, reviews, community posts                                      | STAFF               | `/v1/admin/trust/reports`, `/v1/admin/review-reports`, `/v1/admin/community/*` |
| Notices (consumer, seller)                                                                | STAFF               | `/v1/admin/notices` (backend lands with console PR #794)                       |
| Member search, support view, contact reveal (reason, audit, step-up)                      | STAFF, reveal ADMIN | `/v1/admin/users/*`                                                            |
| Points totals, member history, manual grant and reclaim                                   | STAFF               | `/v1/admin/points/*`                                                           |
| Coupons status, Stop                                                                      | ADMIN               | `/v1/admin/coupons*`                                                           |

Web-only (PC console): fees, settlement and payouts, discretionary refund approvals (the approve endpoint has no
server step-up yet, so it stays behind the console session), settings, feature flags, API keys and branding
(DEVELOPER), coupon creation and the points policy.

## Auth

Email, Turnstile (the shared web bridge page in a WebView, as in `apps/customer`), then TOTP (`/v1/admin/auth/*`).
Passkey-only accounts are told to enroll an authenticator on the PC console. The access token lives in memory only.
Every request carries `X-Kovil-Client: native`, so the server returns the staff refresh token in the body instead of
the browser cookie (the header is not in the CORS allowlist). The app keeps it in `expo-secure-store` with
`WHEN_UNLOCKED_THIS_DEVICE_ONLY`: Keychain on iOS (never in iCloud or computer backups), Keystore on Android (app backup
off). App start and 401s renew by sending it to `POST /v1/admin/auth/refresh`, and each rotation replaces the stored
token. No cookies are sent. Actions the server guards with step-up
answer `412 STEP_UP_REQUIRED`; the app asks for a TOTP code and retries once (`src/auth/stepUp.ts`, same contract as
the console).

## Push

The device registers its Expo push token through `POST /v1/me/push-tokens` once permission is granted (toggle in More),
and the icon badge shows open urgent work (overdue chats, help claims, reported posts). A tapped push opens only
allow-listed queue screens (`src/push/routes.ts`), including the push that cold-started the app. Sign-out revokes the
token and clears the badge. The app never prompts for permission unasked. Push stays off until the Manager has its own
EAS project id, and the backend does not send staff urgent pushes yet (the device side is ready for it).

Revealed member contact is kept in screen state only and cleared after 60 s, on blur and when the app leaves the
foreground. Android backup is off; release builds require https for both origins.

## Environment

- `EXPO_PUBLIC_API_URL`: staff API origin (release builds fail at config load without it).
- `EXPO_PUBLIC_WEB_ORIGIN`: web origin serving `/en/turnstile`.
- `KOVIL_EAS_PROJECT_ID`, `KOVIL_EXPO_OWNER`: the Manager's KOVIL-org Expo project and owner (`mobile-release` passes
  repo var `KOVIL_MANAGER_EAS_PROJECT_ID` as `KOVIL_EAS_PROJECT_ID`; see `docs/store/eas-apps.md`).
- `EXPO_PUBLIC_EAS_PROJECT_ID`: the same id as an EAS environment variable of the Manager project, for push tokens.

## Store identifiers (placeholder)

`com.kovilstyle.manager` (iOS bundle id and Android package, `app.config.ts`) is a placeholder until the KOVIL company
Apple and Google accounts exist. Confirm or change it before the first EAS build: it cannot change after a store
listing is created. `eas.json` has `development`, `preview` (internal, Android APK) and `production` (AAB) profiles.
No workflow builds or submits this app; EAS runs only when the owner starts it.

## Tests

`pnpm test` (Vitest, pure logic: policy parity, API client and renewal, step-up, sign-in flow, Turnstile bridge, form
and queue rules, i18n parity, push route allow-list) runs in CI with `typecheck` and `lint` through turbo.
`e2e/mobile/flows/manager-smoke.yaml` is the Maestro device smoke flow (nightly/RC, like the customer flows); its
selectors are checked in PR CI by `src/smokeFlow.test.ts`.
