# customer

KOVIL customer app: Expo SDK 58, Expo Router (ADR-011), one app with `(shop)`, `(auth)` and role-gated `(seller)` groups.

- `app/(shop)/(tabs)`: home (banner slot, categories, curated clothing feed), browse, cart (local), account (language picker, 21 locales).
- `app/(shop)/product/[id]`: variant and size picker, size chart, seller identity block, KRW price.
- `app/(shop)/search`: debounced keyword search.
- `app/(auth)`: password, email OTP (foreigners), phone OTP (KR mobile). Calls `src/api/auth.ts`.
- `app/(seller)`: redirects unless the session has the `SELLER` role. Dashboard, product list, create form with variants.

Data: `EXPO_PUBLIC_API_URL` selects the real API. Unset means mock data (`src/mock`).

Scripts: `pnpm start`, `pnpm test` (Vitest, pure logic), `pnpm typecheck`.
