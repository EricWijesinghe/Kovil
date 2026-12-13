# App Privacy (App Store) and Data safety (Google Play) answers

Checked against the code on 2026-12-13 (`apps/customer`, backend modules). Re-check if an SDK or data flow changes.
No third-party analytics, crash or ad SDK is in either app; tracking = **No** for both.

## 1. KOVIL (customer + seller)

### Data collected

| Data (App Store type / Play type) | Purpose | Linked | Tracking | Where in the code |
|---|---|---|---|---|
| Name, email (Contact info) | account, sign-in (Google, Apple, email OTP), receipts | Yes | No | auth, user |
| Phone number (Contact info) | delivery contact, seller notifications (알림톡/SMS) | Yes | No | checkout, seller |
| Physical address (Contact info) | delivery | Yes | No | checkout (juso search) |
| Purchase history (Purchases) | orders, refunds, claims, points | Yes | No | order, payment, claim |
| Payment info (Financial info) | KOVIL stores only Toss payment keys and amounts, never card numbers | Yes | No | payment (Toss widget) |
| Bank account for refunds/payouts (Financial info) | bank-transfer refunds; seller payouts | Yes | No | payment, settlement (encrypted) |
| Messages (User content: emails or text messages / Messages) | buyer–seller chat, claims | Yes | No | chat |
| Photos (User content: photos) | chat photos, claim evidence, reviews, OOTD posts | Yes | No | `expo-image-picker` (library only) |
| Other user content | reviews, comments, size profile (height, usual size) | Yes | No | review, community, style quiz |
| User ID (Identifiers) | account | Yes | No | backend |
| Device ID: push token (Identifiers / Device or other IDs) | order, chat, delivery notifications | Yes | No | `expo-notifications` |
| Product interaction (Usage data / App interactions) | first-party recommendations and "recently viewed" | Yes | No | catalog, reco (no third party) |
| Seller business info (Other) | seller applications only: business registration, representative name | Yes | No | seller (encrypted at rest) |

Not collected: precise or coarse location, contacts, health, browsing history outside the app, advertising id,
audio (`RECORD_AUDIO` is blocked in `app.config.ts`), camera capture (picker uses the library only).

### App Store
- Data used to track you: **No**.
- Data linked to you: every row above. Data not linked to you: none.
- Age rating questionnaire: user-generated content **Yes** (chat, reviews, OOTD, with report/block and moderation);
  unrestricted web access No; gambling/contests No. Result: 12+.
- Sign in with Apple is offered with Google (guideline 4.8) — already in the app.
- Account deletion in the app (guideline 5.1.1(v)): Settings > Privacy > Delete account (`DeleteAccountSection`) → `/v1/me/privacy/deletion`; open orders or claims are listed as blockers first.

### Google Play Data safety
- Collected: rows above. **Shared** (Play definition, transfer to a third party): none for advertising; service
  providers that process on KOVIL's behalf are not "sharing": Toss Payments (payment), SOLAPI (SMS/알림톡), juso
  (address search), Expo/Apple/Google push, Cloudflare (Turnstile, CDN), AWS (hosting), the translation vendor
  once chosen (blocker in `company-account-blockers.md`).
- Encrypted in transit: **Yes** (HTTPS only).
- Deletion: **Yes**, in-app (above) and by request to the support email; URL for the Play form:
  https://kovilstyle.com/en/legal/privacy#delete (publish with the policy).
- Target audience: **16–17 and 18+**. The service allows 14+ (plan C-07/C-08); choosing "13–15" would put the app
  under Play's Families policy. Owner/counsel decide whether 14–15 year olds may use it at launch.
- Ads: **No**.

### Permissions and purpose strings
- Photo library (iOS `NSPhotoLibraryUsageDescription`): "Attach photos to chats, claims, reviews and posts."
- Notifications: asked after the first order (plan: 첫 주문 직후 알림 권한 요청).
- No location, contacts, camera or microphone permission.

## 2. KOVIL Manager (admin + staff)

| Data | Purpose | Linked | Tracking |
|---|---|---|---|
| Name, work email (Contact info) | staff account | Yes | No |
| User ID, role (Identifiers) | access control, audit log | Yes | No |
| Push token (Device ID) | queue alerts (chats, claims) | Yes | No |
| Audit actions (Usage data) | every admin action is logged (security requirement) | Yes | No |
| Customer data viewed (not collected from the staff member) | support work, masked by role | — | — |

- Tracking: **No**. Ads: **No**. Encrypted in transit: **Yes**. Deletion: staff accounts are deactivated by an admin;
  audit logs are retained per the privacy policy.
- Staff sign-in follows the console policy (TOTP step-up for sensitive actions). No camera, location, contacts or microphone.
- Target audience: 18+ (employees). App Store age rating 4+.
