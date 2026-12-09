# A-15 / A-16 / A-17 console wiring

- Routes (apps/console/src/router.tsx): `/claims` (ClaimsScreen), `/forced-refunds` (ForcedRefundsScreen).
- Nav (apps/console/src/ui/Shell.tsx): `claims` (chat icon, claims.title), `forcedRefunds` (refund icon, forcedRefund.title).
- Dashboard widget `claims.mediation` now opens `/claims` (was `/support`).
- Chat escalation screen links to `/claims` for the help-request tab.
- i18n fragment: packages/i18n/locales/pending/admin-a15-a17-claims-orders.{en,ko}.json (merge agent folds into en/ko).
- Flyway: V10190__forced_refund_claims.sql (permissions admin:claim:mediate, finance:refund:approve).
