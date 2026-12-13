# App Store Connect checklist

Every step runs in the **KOVIL** Apple Developer team and App Store Connect account (top-right account/team selector).
The DODA-era app record (bundle `com.kovilstyle.app` under team 283BFNU8GR) is not a target; if that bundle id is still
held by the DODA team, transfer the app or release the id first (see `company-account-blockers.md`).

| | KOVIL | KOVIL Manager |
|---|---|---|
| Bundle id | `com.kovilstyle.app` | `com.kovilstyle.manager` (placeholder until `apps/manager` lands) |
| SKU | `kovil-app` | `kovil-manager` |
| Repo var for the app id | `KOVIL_ASC_APP_ID` | `KOVIL_MANAGER_ASC_APP_ID` |

- [ ] KOVIL team selected; app record created (iOS, primary language English (U.S.), Korean localization added).
- [ ] App id copied into the repo var above (the iOS workflow refuses to run without it).
- [ ] App Information: name, subtitle, category Shopping (Manager: Business), privacy URL from `listing-en.md`.
- [ ] Version 1.0 metadata (EN and KO): promotional text, description, keywords, support and marketing URLs.
- [ ] Screenshots per `screenshots-spec.md`.
- [ ] App Privacy answers and age rating per `app-privacy-answers.md`.
- [ ] Review notes: demo buyer and seller accounts (Manager: a read-only staff account), Toss test-mode note.
- [ ] Build via `mobile-ios-cd.yml` (manual dispatch, needs `KOVIL_MOBILE_RELEASE_ENABLED=true`) to TestFlight first.
- [ ] Submit for review manually; release mode "manually release this version" for 1.0.
