# EAS / store configuration for the two mobile apps

Both apps build in the **KOVIL Expo organization** (`KOVIL_EXPO_OWNER`) and ship from the KOVIL Apple team and KOVIL
Play account. Values marked _placeholder_ are set by the owner after the steps in `company-account-blockers.md`.

| | KOVIL (customer + seller) | KOVIL Manager (admin + staff) |
|---|---|---|
| Directory | `apps/customer` | `apps/manager` (being built by another agent) |
| Expo slug | `kovil` | `kovil-manager` |
| Display name | KOVIL | KOVIL Manager |
| Bundle id / package | `com.kovilstyle.app` | `com.kovilstyle.manager` _placeholder_ |
| Expo project id (repo var) | `EAS_PROJECT_ID` → `KOVIL_EAS_PROJECT_ID` | `KOVIL_MANAGER_EAS_PROJECT_ID` _placeholder_ |
| App Store Connect app id (repo var) | `KOVIL_ASC_APP_ID` _placeholder_ | `KOVIL_MANAGER_ASC_APP_ID` _placeholder_ |
| iOS distribution | App Store (public) | App Store **Unlisted** (or Apple Business Manager custom app); TestFlight internal until approved |
| Android distribution | Play: internal → closed → production | Signed **APK** (`preview` profile, `buildType: apk`) for staff devices; optional Play internal/private track |
| Default language | English | Korean |
| Icon | `apps/customer/assets/icon.png` (logo board, locked) | same logo-board mark; when `apps/manager` lands, add its icon, adaptive icon and splash to `scripts/logo-lock/manifest.json` |

## EAS build profiles (both apps use the same names)

| Profile | Use | Distribution | Channel |
|---|---|---|---|
| `development` | dev client | internal | `dev` |
| `preview` | staff/QA installs; Android **APK** | internal | `stg` |
| `production` | store builds; Android AAB, auto-increment build number | store | `prod` |
| `production-ci` | `production` with local iOS credentials (CI only) | store | `prod` |

`apps/manager/eas.json` should copy `apps/customer/eas.json` (profiles above, no `ascAppId` in the file) and its
`app.config.ts` should read `KOVIL_EAS_PROJECT_ID` and `KOVIL_EXPO_OWNER` the same way
(`apps/customer/src/config/appConfig.test.ts` shows the contract).

## Release (after the owner sets `KOVIL_MOBILE_RELEASE_ENABLED=true`)

Actions > `mobile-release` > `app` = `kovil` or `kovil-manager`, `profile`, `platform`, optional `submit`.
It refuses to run without the app's Expo project id var, `KOVIL_EXPO_OWNER`, and the app's `eas.json`.
Nothing builds or submits on push, tag or schedule.

Repo variables to set (KOVIL values only): `KOVIL_EXPO_OWNER`, `EAS_PROJECT_ID`, `KOVIL_MANAGER_EAS_PROJECT_ID`,
`KOVIL_ASC_APP_ID`, `KOVIL_MANAGER_ASC_APP_ID`, `KOVIL_APPLE_TEAM_ID`, `KOVIL_MOBILE_RELEASE_ENABLED`.
Secrets (KOVIL values only): `EXPO_TOKEN` (KOVIL org robot), `ASC_API_KEY_P8`/`ASC_KEY_ID`/`ASC_ISSUER_ID` (KOVIL team
key), `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON` (KOVIL Play), `FCM_SERVICE_ACCOUNT_JSON`, `APNS_AUTH_KEY_P8`, `APNS_KEY_ID`.
