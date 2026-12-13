# Store screenshots and graphics spec

Icon and splash are locked (see `scripts/logo-lock` and the `logo-lock` CI check). Do not regenerate them for the stores; upload the existing `apps/customer/assets/icon.png` (1024x1024).

## iOS (App Store Connect)

- Required sets: 6.9-inch iPhone (1320 x 2868 px, portrait) and 6.5-inch (1284 x 2778 px). Up to 10 per set, 3 minimum.
- iPad: only if the app declares iPad support (`app.config.ts` `supportsTablet`); otherwise none.
- Icon: 1024 x 1024 PNG, no alpha, no transparency, from `assets/icon.png`.

## Android (Google Play)

- Phone screenshots: 2 to 8, 16:9 or 9:16, each side 320 to 3840 px.
- Feature graphic: 1024 x 500 px (required for Play).
- High-res icon: 512 x 512 PNG, 32-bit, from `assets/icon.png`.

## Content to capture (both stores, same order)

1. Home / storefront. 2. Product detail (English copy). 3. Cart and checkout. 4. Order tracking. 5. Chat with seller. 6. Community.

Use demo data only. No real customer names, phone numbers or addresses. Korean-language screens are optional, and if used, add a Korean caption.
