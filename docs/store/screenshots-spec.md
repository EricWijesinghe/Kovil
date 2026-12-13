# Store screenshots and graphics spec

The icon is the company logo board's icon (logo C, icon 1: black #111 square, "kovil" in #FF3E8A, "STYLE" in white).
It is locked by `scripts/logo-lock` and the `logo-lock` CI check. Do not redraw or regenerate it for the stores.

| Asset | KOVIL (`apps/customer`) | KOVIL Manager (`apps/manager`) |
|---|---|---|
| App Store icon, 1024 x 1024 RGB, no alpha | `assets/icon.png` | same artwork; add the file to the logo-lock manifest when the app lands |
| Play high-res icon, 512 x 512 | downscale of `assets/icon.png` | same |
| Android adaptive icon | `assets/adaptive-icon.png` on `#111111` | same |

## iOS (App Store Connect)

- Required: 6.9-inch iPhone (1320 x 2868, portrait). 6.5-inch (1284 x 2778) is accepted in place of it; one set is enough
  because App Store Connect scales it down. 3 to 10 per set.
- iPad: KOVIL declares `supportsTablet: true`, so a 13-inch iPad set (2064 x 2752) is required. Either capture it or set
  `supportsTablet: false` before the first submission. KOVIL Manager: phone only unless the app declares tablets.

## Android (Google Play)

- Phone screenshots: 2 to 8, 9:16 portrait, each side 320 to 3840 px (1080 x 1920 or larger recommended).
- Feature graphic: 1024 x 500 PNG or JPEG, no alpha: white background, logo header form centred (no tagline art).

## Design rules for every image (company design guide)

White content backgrounds, no glass, blur or drop shadows, captions in the guide's type scale, pink #FF3E8A only as accent.
Captions in English for the en-US listing and Korean for the ko-KR listing (texts in `listing-en.md` / `listing-ko.md`).

## Content to capture (same order in both stores)

KOVIL:
1. Home (stacked banners, ranking). 2. Product detail with the size guide. 3. Cart and checkout (Toss payment step).
4. Order tracking. 5. Chat with the seller (translated message visible). 6. OOTD community. 7. Seller center dashboard.

KOVIL Manager:
1. Operations dashboard. 2. Order and claim queue. 3. Seller review. 4. Customer support chat. 5. Audit log.

Use seeded demo data only: no real customer names, phone numbers, addresses or business numbers. Prices in USD for the
en-US set and KRW for the ko-KR set, commission and fees as in the spec (3%).
