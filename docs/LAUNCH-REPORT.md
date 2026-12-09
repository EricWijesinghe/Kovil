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

## 2026-12-09 morning pass 2
Merge states verified with `gh pr view <n> --json state` (main at 37f0b05).

### Live URL health (curl, 2026-12-09)
| URL | HTTP |
|---|---|
| https://kovilstyle.com | 307 (redirect) |
| https://app.kovilstyle.com | 200 |
| https://console.kovilstyle.com | 200 |
| https://api.kovilstyle.com/actuator/health | 200 |

### Merged this pass (all verified MERGED)
#579 (migration-order shallow fetch fix), #577, #573, #578, #522, #574 (read replica, blank-URL falls back to writer), #549 (scale search; V9501 now plain `CREATE INDEX IF NOT EXISTS`, takes a SHARE lock on `orders` during build, revisit before prod; sold_qty filter fixed), #500 (seller sidebar white, budget raised to 3,201,000 B), #580 and #582 (k6 `kovil-stages`, results doc), #561, #565, #581, #583 (mobile CD fixes), #584 (C-59 refund inbox kind), #586 (C-05 guest cart merge, C-37 KR mobile; budget 3,203,000 B).
Closed as superseded by #576: #571, #575.
Non-required `playwright` was red on several of these (#549, #583, #584, #586, #522); not diagnosed. Main e2e state unconfirmed.

### Load test (run 48195422600, `docs/ops/load-test-2026-12-09.md`): INVALID
All requests returned fast non-success statuses; k6 error rate 100% in every stage. ALB RequestCount was 0 for 00:22-00:34 UTC and ECS/RDS CPU stayed idle, so traffic was blocked before origin (likely Cloudflare Bot Fight/WAF on the k6 UA or runner IP; unconfirmed, statuses not logged).
| Stage | RPS | p50 ms | p90 ms | p95 ms |
|---|---|---|---|---|
| stage20 | 39 | 5.7 | 6.6 | 8.8 |
| stage200 | 394 | 5.5 | 6.2 | 6.6 |
| stage1000 | 987 | 5.5 | 6.3 | 6.7 |
These are edge rejects, not origin latency. p99 not exported. Autoscaling (API min 2, max 10, CPU 60) not tuned: no valid origin load.

### Store build states
- Android: CD run 48198592330 succeeded (build and Play internal track submit). https://github.com/EricWijesinghe/Kovil/actions/runs/48198592330
- OTA channel prod: run 48199167969 succeeded.
- eas-secrets-sync: run 48146278870 succeeded (Firebase files and FCM key in EAS, all three environments).
- iOS TestFlight: BLOCKED. Run 48198592514 failed with "Distribution Certificate is not validated for non-interactive builds. Credentials are not set up."
- `expo-updates` not installed; store builds may not receive OTA. Separate PR needed (lockfile and native change).
- Nothing submitted for store review; no listings touched.

### MVP totals (recomputed from docs/spec/mvp-coverage.md on main, 133 stories)
| Status | Earlier audit | Now |
|---|---|---|
| Done | 3 | 6 |
| Partial | 93 | 94 |
| Missing | 37 | 33 |

Missing (33): C-24, C-27, C-29, C-33, C-51, C-57, C-74, S-02, S-03, S-07, S-08, S-09, S-10, S-12, S-20, S-21, S-22, S-23, S-24, S-26, S-31, S-34, S-35, A-08, A-09, A-10, A-12, A-13, A-18, A-20, A-21, A-23, A-24.
Gaps: C-50 Partial (+7 day coupon extension missing), C-57 not started, C-74 not started, C-05 return-to-screen after login missing.

### Open PRs left (16, gh pr list)
- #585 admin step-up on fee changes (A-08/A-09): open, merge decision pending.
- #478 splash/language picker and #475 c2 i18n keys: merge conflicts with main (#478 `apps/customer/app/index.tsx`, #475 `apps/customer/src/i18n/index.tsx`); need manual rebase.
- #484, #473: updated from main, ci green; not merged.
- #492 (backend red), #486 (terraform red), #516, #515, #513, #424, #419, #415, #412, #159 (dependabot): other checks red or stale.
- #158 release-please: left alone.

### Owner to-dos (new this pass)
- iOS: run `eas credentials -p ios` or one interactive `eas build -p ios` with Apple login, then `gh workflow run mobile-ios-cd.yml`. If it still fails, `EXPO_APPLE_TEAM_TYPE=INDIVIDUAL` may be wrong.
- Cloudflare: check Security Events for the k6 runner IP and `k6/*` UA; approve an allowlist, then re-run `mode=kovil-stages` (add p99 first).
- Decide on `expo-updates` PR.
- Review #549 index lock trade-off before prod if `orders` is large.
- Console dark shell: none found in live bundle (#500 was seller shell in apps/customer, now white); earlier note on dark sidebar is resolved.
- Earlier to-dos still stand (SNS confirm, provider keys, legal sign-off, store review, WAF decision, vCPU quota).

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

## 2026-12-09 improvement report
Source: company improvement report (spec in `docs/spec/improvement-report-2026-12-09.md`). Codes: 고 customer, 판 seller, 관 admin, 공 cross-role, 확 phase 2/3. Status verified with `gh pr view` at write time.

| Area | PR | Status | Covers |
|---|---|---|---|
| Spec, ADR-088..090, ops checklists | #588 | merged | translation, decisions, PG contract and seller onboarding checklists (관-06) |
| 고 sign-in | #591 | merged | 고-02 Kakao OIDC (Google/Apple shown disabled), 고-20 email after failed AlimTalk |
| 판 shipping | #589 | merged | 판-05 combined packing, 판-13/고-05 label CSV, courier runbook |
| 확 scope | #597 | merged | 확-01..09 ads removed; seller terms draft (판-09/10/11, 공-02, 고-19) |
| 고/관 checkout | #590 | open | 고-07 notice, 관-08 mail-order notice, 고-19 refund copy, 관-11 virtual account hidden |
| 고 address | #592 | open | courier memo chips, entrance code, foreign phone |
| 고 help | #593 | open | 고-13, 고-18 seller-not-responding ticket |
| 고 detail | #594 | open | seller info row, Measured badge, zero-review specs |
| 판 Excel | #595 | open | bulk registration, title rule, cosmetics fields |
| 관 benefits | #596 | open | 관-02, 관-07 benefits policy, first-purchase coupon, translation cost tile |
| 관/공 reviews | #598 | open | 관-10 report hold and appeal, 공-04 clawback, percent review points |

### Open and why
- #590: `js` home-route bundle budget fails on main itself (3208757 B vs 3203000); owner to raise budget or trim main.
- #593 (V9650) and #598 (V9660): `migration-order` fails because main already has V9690; both need renumbering to V9691+.
- #596 (V9670/9671): same migration-order risk once main moves past V9690; needs renumber.
- #592, #594, #595: checks still running at write time.
- `playwright` e2e fails on main too (pre-existing, not required).

### Skipped
- Google/Apple sign-in backends; Kakao not tested against a live app; app-install prompt; rate limits and openapi entries for new auth endpoints.
- 판-06 per-item status/waybill; 고-06 memo storage in CSV; 고-17 copy-pickup button; seller CSV UI button.
- 고-07 failure-reason list; 고-15 cosmetics notes; 고-16 three-currency prices (no FX source).
- 공-01 already present; OOTD 5% points (no order link); console audit panel for review holds.
- Benefits `dedupe` stored but not enforced; translation unit price defaults to 0.
- Ads DB tables and infra (`KOVIL_ADS_*`, Terraform) left in place; cleanup migration needs a number above main's max.
- Spec translation done from rendered page images; spot-check against the original. `service-plan-v2.md` line 16 still carries a personal name; remove.
- ADRs numbered 088-090 (065-067 were taken).
