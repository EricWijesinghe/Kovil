# Store and account blockers (company / owner only)

Status 2026-12-13. Code is ready; everything below needs the owner or the company. Agents do not create store
records, run EAS builds, submit, or touch AWS.

**Every external console has an account/organization switcher that lists both DODA and KOVIL. Select KOVIL before
creating or changing anything** — App Store Connect / Apple Developer, Google Play Console, Google Cloud, Expo,
AWS (KOVIL account `088146583376`) and Cloudflare. Nothing may target DODA's Apple team `283BFNU8GR`, the `doda` Expo
organization, a personal Expo account, or DODA's AWS account `007303174696` (deleted).

## DODA-era values removed or disabled in the repo

| Was | Where | Now |
|---|---|---|
| App Store Connect app `6844697704` (DODA team) | `apps/customer/eas.json` `submit.*.ios.ascAppId` | Removed. iOS submit reads repo var `KOVIL_ASC_APP_ID` (KOVIL team's app id) and fails without it. |
| Expo project `5c3837a8-…` (personal `@ericwijesinghe`) | `apps/customer/app.config.ts` `extra.eas.projectId` | Removed. `KOVIL_EAS_PROJECT_ID` + `KOVIL_EXPO_OWNER` from the environment (KOVIL org); unset = no project. |
| iOS CD on every push to `main` (TestFlight, DODA team) | `mobile-ios-cd.yml` | Manual dispatch only, and only with `KOVIL_MOBILE_RELEASE_ENABLED=true`. |
| Android CD on every push to `main` (Play internal, DODA account) | `mobile-android-cd.yml` | Same. |
| OTA publish after every green `ci` on `main` | `mobile-ota.yml` | Same. |
| Daily Play rollout advance | `mobile-android-rollout.yml` | Schedule removed; same gate. |
| `expo-init`, `eas-secrets-sync`, `mobile-release` | workflows | Same gate. `mobile-release` takes `app: kovil | kovil-manager`. |

Still DODA-era in GitHub **settings** (owner replaces or deletes; agents cannot see secret values): secrets `EXPO_TOKEN`,
`ASC_API_KEY_P8`, `ASC_KEY_ID`, `ASC_ISSUER_ID`, `IOS_DIST_P12_BASE64`, `IOS_DIST_P12_PASSWORD`, `IOS_PROFILE_BASE64`,
`GOOGLE_PLAY_SERVICE_ACCOUNT_JSON`, `FCM_SERVICE_ACCOUNT_JSON`, `APNS_AUTH_KEY_P8`, `APNS_KEY_ID`, `PROD_LOCAL_TFVARS`,
`STG_LOCAL_TFVARS`; variables `EAS_PROJECT_ID`, `KOVIL_EAS_PROJECT_ID`, `KOVIL_APPLE_TEAM_ID`, `API_URL_PROD`,
`API_URL_STG`, `ECS_CLUSTER_PROD`, `ECS_CLUSTER_STG`, `ECS_SERVICE_PROD`, `ECS_SERVICE_STG`, `RUN_MIGRATIONS_STG`.
Treat every one as DODA's until replaced with a KOVIL value. Leave `KOVIL_MOBILE_RELEASE_ENABLED` unset until then.

## Blockers

| # | Item | Blocker | Owner action |
|---|---|---|---|
| 1 | Apple Developer Program (KOVIL company) | Organization enrolment needs a D-U-N-S number; can take weeks. $99/yr. | Enrol KOVIL now (longest lead time). |
| 2 | Bundle id `com.kovilstyle.app` | Registered in DODA's Apple team and DODA's Play account. Ids are global. | Option A (preferred): DODA transfers the app (App Store Connect "Transfer App" / Play "app transfer") to KOVIL. Option B: DODA deletes it, KOVIL registers it. Option C: new id (`BUNDLE_ID` in `app.config.ts`) and reset deep links, OAuth clients, push keys. Decide before any build. |
| 3 | KOVIL Manager bundle id | Not registered anywhere yet. | Register `com.kovilstyle.manager` (placeholder, see `eas-apps.md`) in the KOVIL team and KOVIL Play account. |
| 4 | App Store Connect records | None under KOVIL. | Create "KOVIL" and "KOVIL Manager" app records in the KOVIL team; put their Apple ids in `KOVIL_ASC_APP_ID` / `KOVIL_MANAGER_ASC_APP_ID`. Manager: request Unlisted distribution (or Apple Business Manager custom app). |
| 5 | Google Play Console (KOVIL) | New developer accounts need identity verification and, for personal accounts, closed testing with 12 testers for 14 days. $25 one-time. | Create an **organization** account for KOVIL (no 12-tester rule), then the two app records. |
| 6 | Expo | Project lives under a personal account; a `doda` org also exists. | Create the KOVIL Expo organization, transfer the `kovil` project into it (Expo dashboard > Project settings > Transfer) or create new projects `kovil` and `kovil-manager`; set `EAS_PROJECT_ID`, `KOVIL_MANAGER_EAS_PROJECT_ID`, `KOVIL_EXPO_OWNER`, and a KOVIL-org robot `EXPO_TOKEN`. |
| 7 | Signing | iOS dist cert/profile and Android upload key are DODA's or EAS-managed under the personal account. | Let EAS manage new credentials under the KOVIL org; replace or delete the `IOS_*` secrets. Keep the Android upload key only if the app is transferred (Option A). |
| 8 | Push | FCM project `kovil-cc558` and the APNs key are DODA-era. | New Firebase project under KOVIL's Google account, new APNs key in the KOVIL team; re-run `eas-secrets-sync`. |
| 9 | Payments | Toss Payments contract and live keys are not signed. Stores reject purchase flows that cannot complete. | Sign the Toss contract (KOVIL business), enter keys in the developer console. Review builds can use Toss test mode with a reviewer note. |
| 10 | Legal | Privacy policy and terms (`apps/web/content/legal.ts`) are drafts. Korean PIPA privacy policy, 통신판매업 신고, 전자상거래법 seller-info display. | Counsel sign-off, publish EN + KO at `/legal/privacy` and `/legal/terms`. |
| 11 | Contacts | Support email/phone, business registration info, DPO (개인정보 보호책임자). | Pick company mailbox and phone; fill them in the developer console branding card. |
| 12 | Reviewer access | Apple/Google need a working demo login. | Create a review customer account (and a review staff account for KOVIL Manager) in production. |

Blocked by the above, not by code: EAS production builds, `eas submit`, TestFlight, Play testing tracks, screenshots
upload, review submission.
