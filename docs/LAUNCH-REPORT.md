# KOVIL launch report (2026-12-08, 22:40 UTC)

## Live now
- https://app.kovilstyle.com - 200
- https://console.kovilstyle.com - 200
- https://api.kovilstyle.com/actuator/health - 200 (`UP`); 503 until ~20:39 UTC, then 200 every 10-min check through 22:14
- https://kovilstyle.com - 307 (redirect, not followed in this check)

## Merged today (PRs merged since 13:00 UTC)
126 squash merges. Recent ones include scale plan (#546), k6 load profiles (#547), white-surface theme (#556), checkout quote with coupons and points (#454), auth email flows (#485), CI SLR fix (#541), and admin nav/fees/role-badge (#518, #510) plus console and customer fixes.

## Not merged / open (27 non-bot)
- #549 scale search: held. Must land after the db-scale PR with migration V9400 (no such PR is open). Branch uses V9500/V9501 and fails image-smoke.
- Conflicting with main (need owner-agent rebase): #475, #416, #415, #470, #525, #522, #516, #515, #513, #504, #502, #500, #499, #498, #496, #492, #486, #484, #478, #473, #440, #424, #419, #412, #400.
- Not reviewed in detail: #463, #159, #158 (release-please).

## Platform
- AWS prod: API, console and app reachable. Infra apply and prod bring-up were run by other agents; not re-verified here.
- CD: store CD PRs (#529, #493, #511) merged or in flight; #561 fail-soft CD until Firebase files are in EAS.
- Security: #543 status not re-checked; gitleaks/dependency-review fixed on stale branches via main merges.
- CI: main `ci` green on latest run. `readme-media` was red (missing curated shot from an older e2e run); re-dispatched against e2e run 48168058027.
- Observability: #486 (prod alarms, uptime, ECS logs) still open.
- Scale: plan #546 and k6 profiles #547 merged; load results not run in this pass.

## MVP coverage
Not computed. Requires cross-checking merged PRs against docs/spec/user-story-map.md, which this pass did not do.

## Phase 2
Not assessed in this pass.

## Owner to-do
- Confirm AWS SNS email subscription (pending confirmation).
- Toss / SOLAPI / juso keys via console Integrations now that the API is up.
- Developer bootstrap with escrow token G:/KOVIL-escrow/developer-bootstrap-token.txt.
- Privacy and terms legal sign-off before store review.
- Store screenshots and review submission.
- Cloudflare Pro WAF decision.
- Firebase APNs upload only if needed.
- AWS vCPU quota increase (pending).
