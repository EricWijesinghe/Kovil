# Wiring: seller-chunk (#170, #67, #73)

- ADR: `docs/00-decisions.md` ADR-012 Rev 2 (seller UI not in eager customer web chunk).
- Rule: Metro hoists any module reached from 2+ lazy routes into `__common` (eager). So a seller module with `sellerMoney.` strings must have exactly one lazy importer.
- Root cause (#170): `PayoutAccountForm` was imported by the wizard bank step and the `money/payout-account` route; `money/logic.ts` (`kycKey`) was shared by three money routes.
- Fix: `PayoutAccountForm` is imported only by `app/(seller)/money/payout-account` (screen `screens/money/payout-account.tsx`). The wizard bank step pushes that route with `returnStep` and the screen `router.replace`s back to `onboarding/status?step=<next>`. `kycKey` lives in `ApplicationStatusCard.tsx`.
- Guard: `apps/customer/scripts/check-web-bundle-budget.mjs` fails the build on `sellerMoney.` in any eager chunk (`sellerLeaks` in `web-bundle-budget.mjs`, tested in `web-bundle-budget.test.mjs`).
- Layout gate lets applicants into `payout-account` for the bank step (server authz still answers 403 for non-sellers).
- Budget (3.2 MB) is unchanged.
