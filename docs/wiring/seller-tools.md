# Wiring: seller-tools slice (#98, #99, #100, #183)

- Migration: `V89__seller_tools.sql` (seller_application_document table, permissions `ads:seller-manage`, `ads:seller-read` granted to SELLER).
- OnboardingWizard documents step (#98): upload path is built (`src/seller/wizard/sellerDocuments.ts`). It is inert until a host passes `pickDocument`. Needs `expo-document-picker` (not in package.json, lock update required, not installed in this worktree). Wire in `app/(seller)/onboarding/status.tsx`: `<OnboardingWizard pickDocument={pick} />`, where `pick` wraps the picker and returns `{uri,name,mimeType,size}` or null.
- Customer `_layout` and console router: no changes.
- i18n pending: `packages/i18n/locales/pending/seller-tools.{en,ko}.json`. The `sellerDash.kpi.adSpendSoon` key in en.json is now unused; drop at merge.
- OpenAPI pending: `docs/openapi-pending/seller-tools.yaml`.
- Ad spend KPI (#100) is lifetime `spentKrw` summed over `GET /v1/seller/ads/campaigns`, not range-scoped.
- Seller ad campaign management screens are not built (no acceptance criteria asked for them).
- Shortcut: seller campaign list is unpaged (max 100). Upgrade to cursor paging if a seller can exceed that.
