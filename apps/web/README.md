# @kovil/web

Public website: Next.js App Router, deployed to Cloudflare Workers via OpenNext (ADR-007).

## Env (build and runtime, all public, no secrets)

| Name | Purpose |
|---|---|
| `NEXT_PUBLIC_API_BASE_URL` | API origin for product and category fetches (ISR 300 s) |
| `NEXT_PUBLIC_SITE_URL` | Canonical origin for metadata, sitemap, robots |
| `NEXT_PUBLIC_ADS_ORIGIN` | `https://ads-usercontent.<domain>`; campaign iframe host (ADR-035) |
| `NEXT_PUBLIC_MEDIA_ORIGIN` | Image host for `next/image` and CSP `img-src` |

## Scripts

- `pnpm --filter @kovil/web dev`: local dev server
- `pnpm --filter @kovil/web test`: Vitest unit and component tests
- `pnpm --filter @kovil/web preview` and `deploy`: OpenNext build for Workers

## Layout

- `app/[locale]/`: all public routes, locale-prefixed; middleware redirects bare paths
- `content/`: blog, news (structured blocks) and campaign records
- `config/security.ts`: CSP and security headers, wired in `next.config.ts`
- `public/.well-known/`: AASA and assetlinks placeholders (ADR-043), replace before release
- Consent gate: `lib/consent.ts` and `lib/analytics.ts` (no events before accept)
