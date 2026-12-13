# App Privacy (App Store) and Data safety (Google Play): draft answers

Draft from the product features in `docs/store/listing-en.md`. Each line must be checked against the code and the live privacy policy before it is entered in a console. Where the data flow is uncertain it is marked **verify**.

## Data types collected (customer app)

| Data | Why | Linked to user | Used for tracking | Source in product | Stores' category |
|---|---|---|---|---|---|
| Name, email | account, order emails, OTP delivery | Yes | No | sign-up / profile | Contact info |
| Phone number | SMS verification, delivery | Yes | No | sign-up / checkout | Contact info |
| Shipping address | delivery | Yes | No | checkout (juso address search) | Contact info / Location (coarse only if stored) |
| Purchase history, orders, returns | order tracking, support | Yes | No | orders, returns | Purchases |
| Payment details | Toss Payments handles card data (**verify**: KOVIL stores only transaction ids) | Yes | No | checkout | Financial info (payment info, if stored) |
| Chat messages with sellers | seller support | Yes | No | chat | User content / Messages |
| Community posts, photos | outfits, reviews | Yes | No | community | User content (photos) |
| Push token (Expo) | order and shipping notifications | Yes | No | notification permission | Device or other IDs |
| Crash and performance diagnostics | stability | No (**verify** Sentry or similar in use) | No | app | Diagnostics |
| Identifiers (user id) | account | Yes | No | backend | Identifiers |

Not collected as far as the repo shows (**verify** each): precise location, contacts, health, browsing history across other apps, advertising id. Turnstile (Cloudflare) runs on web forms; if the app shows it, list Cloudflare under data processors.

## App Store answers

- Data used to track you: **No** (no third-party ad SDK; **verify** no analytics SDK shares data with ad networks).
- Data linked to you: the rows marked Yes above.
- Privacy policy URL: https://kovilstyle.com/en/legal/privacy (draft, see company-account-blockers.md).
- Age rating: Shopping, no mature content; answer the questionnaire honestly (user-generated content: community and chat, so mark "User generated content: Yes").

## Google Play Data safety answers

- Data collected: the rows above. Data shared with third parties: payment processor (Toss), SMS (SOLAPI), address lookup (juso), push (Expo). These are service providers, so "shared" only where Play's definition applies (**verify**).
- Data encrypted in transit: Yes (HTTPS only).
- Users can request deletion: Yes, via account deletion (**verify** the in-app path exists; if not, add it before submission).
- Target audience: adults (18+). Not designed for children.
- Ads: No ads declared.

## Content rating and permissions to declare

- Camera and photo library (community photos, return evidence): declare with a purpose string on iOS (`NSPhotoLibraryUsageDescription`, `NSCameraUsageDescription`, check `app.config.ts` plugins).
- Notifications: declare.
- Location: **not requested** (confirm). Do not request it just for address input; juso lookup is text-based.
