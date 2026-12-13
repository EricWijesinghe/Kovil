# customer

KOVIL customer app: Expo SDK 58, Expo Router (ADR-011), one app with `(shop)`, `(auth)` and role-gated `seller` segment (URLs under /seller so they never shadow customer routes).

- `app/(shop)/(tabs)`: home (banner slot, categories, curated clothing feed), browse, cart (local), account (language picker, 21 locales).
- `app/(shop)/product/[id]`: variant and size picker, size chart, seller identity block, KRW price.
- `app/(shop)/search`: debounced keyword search.
- `app/(auth)`: password, email OTP (foreigners), phone OTP (KR mobile). Calls `src/api/auth.ts`.
- `app/seller`: seller mode, URLs under `/seller`; redirects unless the session has the `SELLER` role. Dashboard, product list, create form with variants.

Data: always the real API at `EXPO_PUBLIC_API_URL` (dev: the stg API URL). Release builds fail at config load without it.

Scripts: `pnpm start`, `pnpm test` (Vitest, pure logic), `pnpm typecheck`.
