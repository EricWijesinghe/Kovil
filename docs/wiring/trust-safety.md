# Wiring: trust-safety (V63)

Not wired by this slice. Merge agent or owning slices must do the following.

- Security config: `POST /v1/trust/takedowns` is public (`@PreAuthorize("permitAll()")`). Allow it unauthenticated in the security filter chain. Rate limit key: client address.
- Console router and Shell (owner: console slice): T&S queue screens, backed by `GET /v1/admin/trust/reports`, `GET /v1/admin/trust/takedowns`, and the decision POSTs. Staff need `trust:review:read`; decisions need `trust:sanction:write` (ADMIN only).
- Customer `_layout` (owner: customer slice): report entry point (`POST /v1/trust/reports`), counter-notice and appeal screens.
- Consumers of `com.kovil.trust.api`:
  - auth: call `TrustStatus.accountSuspended(userId)` at sign-in. Listen to `TrustEnforcementChanged` (kind ACCOUNT_SUSPENSION, active=true) to revoke refresh tokens.
  - catalog: call `TrustStatus.listingRemoved(productPublicId)` before showing or buying a product. Listen to LISTING_REMOVAL events to delist.
  - seller: call `TrustStatus.sellingSuspended(sellerId)` before accepting listings or orders.
- Notify: no event yet for sanction or takedown notices to the subject. Needs a notify listener; trust does not depend on notify.
- Scheduled restore: none. Counter-noticed listings restore only through the admin restore endpoint after `restore_after`. A job would need to call `TrustTakedownService.restore`.
