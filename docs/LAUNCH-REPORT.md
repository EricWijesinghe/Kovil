# KOVIL launch report (2026-12-08, 22:40 UTC; morning pass 2026-12-09)

## Live now
- https://app.kovilstyle.com - 200 (checked 2026-12-09)
- https://console.kovilstyle.com - 200 (checked 2026-12-09)
- https://api.kovilstyle.com/actuator/health - 200 (`UP`); 503 until ~20:39 UTC, then 200 every 10-min check through 22:14
- https://kovilstyle.com - 307 redirect; 200 after following redirects (checked 2026-12-09)

## Merged today (PRs merged since 13:00 UTC)
126 squash merges. Recent ones include scale plan (#546), k6 load profiles (#547), white-surface theme (#556), checkout quote with coupons and points (#454), auth email flows (#485), CI SLR fix (#541), and admin nav/fees/role-badge (#518, #510) plus console and customer fixes.

## Morning pass (2026-12-09)
- Merged: #572 MVP coverage audit (docs only, required checks green).
- Merged 2026-12-08/09 (per owner notes): #496, #498, #499, #502, #504, #400, #576.
- Closed as superseded: #470 (by #519 EC2 ASG runners), #525 (by #519), #440 (by #576 / main seller coupons).
- Not merged, CI red on the PR:
  - #574 db-scale (`product_sales_count` + read-replica routing): `backend` fails to compile. `ReadReplicaConfig.java:8,25,31` cannot resolve `org.springframework.boot.autoconfigure.jdbc`. `migration-order` fails on `git fetch --depth=1` base diff. Needs a fix commit before merge.
  - #573 infra read replicas (`read_replica_count` default 0): `ci` and `migration-order` fail. `terraform` plan jobs pass for dev, stg, uat and prod.
  - #549 scale search: `backend`, `image-smoke`, `migration-order` fail. Depends on #574 and a base merge.
  - #577 (S2-12 duplicate): `migration-order` and `ci` fail.
- Open, green on required checks, not merged: #571, #575 (S2-12 settlement coupon duplicates of #576; owner to pick one or close). #522 (e2e flows CI wiring, `playwright` red, not required).
- Open, blocked on owner decision: #500 web bundle budget (home route +704 B over 3200000 B). See owner notes.
- Known CI gap: `migration-order` uses `git fetch --depth=1` on base and fails with "no merge base" on stale merge refs. Fix by merging main into the PR, or drop `--depth=1` in `.github/workflows/ci.yml`. Not changed in this pass.

## Open PRs (count from owner notes, not re-listed)
- Remaining open PRs include #574, #573, #549, #571, #575, #577, #522, #516, #515, #513, #510, #500, and others. CI queue on the shared self-hosted runner pool was saturated during this pass.

## Platform
- AWS prod: API, console and app reachable (checked 2026-12-09). Infra apply and prod bring-up were run by other agents; not re-verified here.
- CD: store CD PRs (#529, #493, #511) merged or in flight; #561 fail-soft CD until Firebase files are in EAS.
- Security: #543 status not re-checked; gitleaks/dependency-review fixed on stale branches via main merges.
- CI: main `ci` green on latest run. `readme-media` was red (missing curated shot from an older e2e run); re-dispatched against e2e run 48168058027.
- Observability: #486 (prod alarms, uptime, ECS logs) still open.

## MVP coverage (docs/spec/mvp-coverage.md, #572)
Presence-based audit of 133 stories (not runtime tests).

| Status | Baseline | This audit |
|---|---|---|
| Done | 0 | 3 (C-08, C-12, C-13) |
| Partial | 58 | 93 |
| Missing | 75 | 37 |

Missing (37): C-05, C-24, C-27, C-29, C-33, C-37, C-50, C-51, C-57, C-59, C-74, S-02, S-03, S-07, S-08, S-09, S-10, S-12, S-20, S-21, S-22, S-23, S-24, S-26, S-31, S-34, S-35, A-08, A-09, A-10, A-12, A-13, A-18, A-20, A-21, A-23, A-24.

## Load test
- k6 profiles merged (#547). No load run executed in this pass; no results to report.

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
- Pick one S2-12 PR (#571, #575) and close the rest.
- Decide #500 bundle budget (raise with perf reason, or split seller code). Sidebar is still dark, conflicts with white-background rule.
