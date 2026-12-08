# Wiring: seller-chunk (#170, #67, #73)

- ADR: `docs/00-decisions.md` ADR-012 Rev 2 (seller UI not in eager customer web chunk).
- Code: `apps/customer/src/seller/wizard/OnboardingWizard.tsx` lazy-loads `PayoutAccountForm`.
- Guard: `apps/customer/scripts/check-web-bundle-budget.mjs` warns on `sellerMoney.` in eager chunks (`sellerLeaks` in `web-bundle-budget.mjs`, tested in `web-bundle-budget.test.mjs`).

Open risk (unverified, needs CI bundle dump):
- `PayoutAccountForm` is still statically imported by the lazy `app/(seller)/money/payout-account` route, so Metro may keep it in a shared chunk (`__common`). If the warning fires in CI, restructure so one lazy route is the only importer (e.g. the bank step links to the payout-account route).
- Budget (3.2 MB) and the warning are not yet promoted to hard failure.
