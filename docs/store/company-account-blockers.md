# Store blockers: moving KOVIL to company developer accounts

Status as of 2026-12-13. Code is ready; these items need the owner or the company. Agents do not create store records, run EAS builds or submit.

| Item | Current state (in repo) | Blocker | Action (owner) |
|---|---|---|---|
| Bundle id / package | `com.kovilstyle.app` (`apps/customer/app.config.ts:7`) | Registered in DODA's Apple team and Play Console. Bundle ids are global and cannot be moved between teams. | Option A (preferred): company Apple team registers `com.kovilstyle.app` after DODA releases it. Option B: new id, change `BUNDLE_ID`; reset deep links, OAuth redirects and push credentials. Decide before any build. |
| App Store Connect app | `submit.production.ios.ascAppId = 6844697704` (`apps/customer/eas.json`) | Owned by DODA's team. | Create app record under company team, then change `ascAppId`. Cannot be transferred by the agent. |
| Expo project | `extra.eas.projectId = 5c3837a8-...`, owner `@ericwijesinghe` | Project lives under a personal Expo account, not the company. | Transfer the project to the company Expo organization (Expo dashboard), or create a new one and update `projectId`. Re-run `eas init` only after owner sign-off. |
| Google Play app | package `com.kovilstyle.app`, track `internal` | Play Console app owned by DODA; DODA will remove it (memory note 2026-12-10). | Company Play Console: new app record (or transfer if Google allows). Upload the service account JSON as a secret, never into the repo. |
| Play service account | `submit.production.android.serviceAccountKeyPath = ./play-service-account.json` | File must not be in git; the company Play account needs a new key. | Create key in company Google Cloud project, store in CI secret. |
| iOS signing | `production-ci` uses `credentialsSource: local` | Distribution cert and provisioning profile belong to DODA's team. | Company team issues new cert/profile; use EAS-managed credentials under the company Expo account. |
| Apple Developer Program | not enrolled for company (inferred) | $99/yr, D-U-N-S for organization accounts (can take weeks). | Start enrollment now; it is the longest lead time. |
| Google Play developer | not confirmed | $25 one-time; identity verification for new accounts. | Create under the company. |
| Privacy policy / terms | `apps/web/content/legal.ts`, marked draft (backlog F08-06) | Counsel sign-off. Both stores reject missing or placeholder legal pages. | Counsel review, then publish at kovilstyle.com/en/legal/privacy and /terms. |
| Support email | not set in repo | Stores require a support contact. | Owner picks a company mailbox. |

Owner decision before any store step: which bundle id to use (Option A or B above). Everything else in `docs/store/` assumes Option A.

Blocked by the above, not by code: EAS production builds, `eas submit`, TestFlight, Play internal track, screenshots upload, review submission.
