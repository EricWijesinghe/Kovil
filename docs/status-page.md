# Status page plan

Status: plan only. Not built. Owner: founder (solo).

## Goal

Tell customers, sellers and partners about outages without a support queue flood. Honest, short, bilingual (ko first for ko locale, en for the rest; RTL locales follow the same content with locale direction, ADR-029/030).

## Scope

- Components shown: Storefront (web and app), Checkout and payments, Orders and shipping, Seller console, Search, Notifications (SMS/push/email).
- Not shown: internal jobs, admin console, reconciliation.
- Each component state: operational, degraded, partial outage, major outage, maintenance.

## Source of truth

- Automated: Cloudflare health checks and Playwright synthetic flows (every 15 min, GitHub Actions, `06-operations.md`) feed component state.
- Manual: founder sets state and writes the message following `incident-response.md` cadence.
- Hosting: Assumption: a hosted status page (for example a vendor-hosted status service or a static page on the edge). Pick one that does not add a new personal-data transfer (check the 국외이전 register, ADR-038) before adopting it.

## Build phases

1. Phase 0 (now): static page at `status.<domain>` on the edge, manually updated, linked from the footer and app About screen. Incidents are posted as dated entries.
2. Phase 1 (after stg go-live): component states from Cloudflare and synthetic checks. Auto-open an incident draft on a failed check; founder publishes.
3. Phase 2 (after GA): subscribe-by-email for status (no personal data beyond the address already collected; double opt-in), RSS feed, scheduled maintenance notices.

## Message rules

- Say what is affected, what the customer can do, and when the next update arrives.
- Never state root cause or vendor names (for example "payments provider") until confirmed. Never promise refunds or timing.
- Money safety phrase when relevant: "Your orders and payments are being checked."
- Update cadence as in `incident-response.md` (SEV1 30 min, SEV2 60 min). Resolve message at the end with a one-line summary.
- Accessibility: plain text status, not colour only; WCAG 2.2 AA contrast; reduce-motion respected; no glass effects that reduce contrast.

## Acceptance

- Status page reachable when the main app is down (separate origin).
- A test incident can be opened, updated and closed in under 5 minutes.
- Both ko and en texts present for every published notice.
