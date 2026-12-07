# KOVIL 05 · Roadmap, GitHub Ops, Backlog

Status: Draft v1 · Date: 2026-12-07 · Owner: founder (solo) · Binding input: `00-decisions.md` (ADR-001…045; no ADR contradicted)
Machine-readable companion: `G:/KOVIL/docs/backlog.yaml` (labels, milestones, issues with `key`/`parent`).
Cross-refs: business `01-business.md` · requirements `02-requirements.md` · architecture `03-architecture.md` · platform `04-platform.md` · operations `06-operations.md` · growth `07-growth.md` · strategy `08-strategy.md`.
Sources for scope: prior art `G:/kv-merge/docs/PLAN.md` §6 (phases 0–9), `docs/FEATURES.md` (E00–E29, build waves 1–5); research briefs (market §2–6, tech §1–7).

Conventions: `Assumption:` = unverified, re-check before the dependent ADR. Durations = calendar weeks for a solo founder + AI coding agents (~30 productive h/wk), Assumption. IDs: Phase `P#`, Milestone `M#`, Epic `E##`, Feature `F##-##`, Task `T##-##`, Subtask `T##-##.#`.

---

## 15. Development Roadmap

### 15.1 Phases

| Phase | Name | Milestone | Goal | Exit criteria (all required) | Weeks (Assumption) | Epics |
|---|---|---|---|---|---|---|
| P0 | Foundation | M0-foundation | Repo, toolchain, CI, local stack, governance | Monorepo builds in CI; `docker compose up` gives PG 17 + MinIO + Valkey + Toss/SOLAPI mocks; Flyway V1 applied in Testcontainers; gitleaks + CodeQL + Dependabot green; ADR set accepted | 2 | E00, E19 (local part) |
| P1 | Core backend | M1-core-backend | Identity, RBAC, audit, critical-settings guard, seller + catalog core | Auth JaCoCo ≥80 %; ArchUnit + Modulith `verify()` green; ADR-012/019 rules covered by tests (self-role-edit, ADMIN-cannot-grant, critical write denied); OpenAPI spec diff in CI | 4.5 | E01, E02, E03 |
| P2 | Design system + customer shell | M2-app-shell | Kovil Glass tokens, primitives, Expo shell, i18n scaffold | Tokens → CSS vars + RN theme in CI; reduce-motion and reduce-transparency honored; text contrast ≥4.5:1 report; RTL screen test (`ar`); shell runs on Android emulator and web; no `(seller)` chunk in customer bundle | 3.5 | E04 |
| P3 | Commerce core | M3-commerce-mvp | Cart, checkout, orders, Toss test-mode payments, notify | Confirm path amount-check and webhook-replay tests pass; stock reservation TTL 15 min proven; dev env deployed (owner gate) | 7 | E05, E06, E11 |
| P4 | Seller + settlement | M4-seller-settlement | Seller onboarding, product submit, console v1, ledger, payouts (test mode) | Ledger property test (journal sums to zero); two-step payout with step-up re-auth above ₩5M; seller identity block rendered pre-checkout; console role gates tested | 5.5 | E07, E08, E09, E10 |
| P5 | Launch MVP (clothing) | M5-launch-clothing | Returns, shipping, reviews, search v1, analytics events, staging/UAT, soft launch | Legal gates closed (ADR-033 table); restore drill passed (ADR-040); load test at 2× expected peak; go/no-go signed in issue `owner-gate` | 5 | E12, E16, E13(seed), E18(part) |
| P6 | Website + ads | M6-web-ads | Public SEO site, sandboxed partner HTML, ad platform | sitemap/JSON-LD/hreflang validated; ADR-035 CSP and sandbox tests pass; HireVisa-type partner campaign live as a `campaign` with `partner_id` | 4.5 | E14, E13 |
| P7 | Growth + newcomer | M7-growth-newcomer | Food, USIM/eSIM (legal review), referral, coupons, loyalty, email/push, 9 launch locales complete | Per-locale KPI: D30 ≥8 % (brief benchmark, Assumption); referral and coupon ledgers reconciled; legal memo for USIM resale | 8 (rolling) | E15, E05 ext, E11 ext |
| P8 | AI | M8-ai | Categorization, search rerank, recs, support (with consent), seller assistant | Residency checklist per feature (ADR-037); PII redaction tests; per-env token cap enforced | 6+ (rolling) | E17 |
| P9 | Scale + hardening | M9-scale-hardening | Pen test, PIPA review, load test at 10×, multi-AZ prod, ISMS-P readiness check | Pen-test findings High/Critical = 0 open; PIPA art. 28-8 register complete (ADR-038); 10× load test; prod PITR and AWS Budgets verified | rolling, before public GA | E18 |

Critical path (P0→P5, Assumption ~27.5 wk ≈ 6.5 months to soft launch): P1 identity/RBAC → P3 checkout/Toss → P4 ledger/payout → P5 legal gates. Legal and owner gates run in parallel (tax adviser, 통신판매업 신고, Toss live contract, SOLAPI sender number) and are the most likely schedule slip.

```mermaid
gantt
    title KOVIL phases to soft launch (start assumed 2027-01-11)
    dateFormat YYYY-MM-DD
    axisFormat %m/%d
    section Build
    P0 Foundation            :p0, 2027-01-11, 14d
    P1 Core backend          :p1, after p0, 32d
    P2 App shell             :p2, after p1, 25d
    P3 Commerce core         :p3, after p2, 49d
    P4 Seller + settlement   :p4, after p3, 39d
    P5 Launch MVP            :p5, after p4, 35d
    section After soft launch
    P6 Web + ads             :p6, after p5, 32d
    P7 Growth + newcomer     :p7, after p6, 56d
    P8 AI                    :p8, after p7, 42d
    section Gates
    Owner: accounts + SOLAPI :crit, og1, 2027-01-11, 21d
    Owner: tax adviser       :crit, og2, 2027-05-01, 45d
```

### 15.2 Phase detail (P0–P2 full, P3–P9 summary)

| Phase | Scope in / out | Key risks | Owner gates in phase |
|---|---|---|---|
| P0 | In: monorepo, CI, compose, ADR acceptance. Out: any cloud resource | Toolchain drift (Expo SDK 58 + RN 0.88 + Gradle) | None (local only) |
| P1 | In: auth (password, OTP mock, passkey stub), RBAC, audit, seller/catalog core. Out: real SOLAPI sends, eKYC | Argon2id memory on Fargate ARM64 sizing; OTP abuse | SOLAPI account (free) and sender-number ID check before real SMS (P3) |
| P2 | In: tokens, glass primitives, shell, mock-API screens. Out: real checkout | Glass perf on mid Android (Galaxy A-class, Assumption); blur layer budget | None |
| P3 | In: cart, checkout, Toss test keys, notify (SMS via SOLAPI test), dev env. Out: live payments | Toss contract needed for live keys; webhook 10 s SLA | AWS mgmt + nonprod accounts; domain + Cloudflare zone; Toss test keys (free) |
| P4 | In: seller KYC L1 + manual doc upload, ledger, payout test. Out: live payout | Individual sellers capped <10M KRW/week until PARTIALLY_APPROVED (brief); see Challenge C2 | eKYC L2 vendor (paid) optional at P4; Toss 지급대행 contract |
| P5 | In: returns, tracking, reviews, search v1, events, soft launch. Out: public marketing | Legal gates slip; carrier tracking vendor choice unverified | 통신판매업 신고, 사업자등록 (ADR-033), tax adviser (ADR-032), prod account before first real customer |
| P6 | In: web SEO, ads, sandbox. Out: AI ads optimizer (ADR-036) | OpenNext ISR (A2) fallback needed | Cloudflare Pro (ADR-021) before public web |
| P7 | In: newcomer categories, growth. Out: subscriptions (E15 later) | USIM resale legality | Legal review (owner) |
| P8 | In: AI features behind port. Out: self-hosted GPU | Bedrock Seoul = Global only (brief) | Consent copy and 국외이전 disclosure |
| P9 | In: hardening. Out: multi-region DR (ADR-038) | Scope creep into compliance | Pen-test vendor (paid), ISMS-P check |

### 15.3 Solo-founder capacity rules

| Rule | Value | Why |
|---|---|---|
| WIP limit per founder | 2 features in progress | Solo; context switching |
| Agent-eligible issues | `ai-agent-ok` label, ≤1 day, acceptance tests exist | Parallel agent work without review load |
| Review budget | 45 min/day founder review; security-critical paths (`auth`, `payment`, `settlement`) always human-reviewed | ADR-041 reviewer rule |
| Iteration | 2-week sprints; Monday planning, Friday demo to self | GitHub Projects iteration field |
| Scope cut order when behind | 1) P7 items 2) P2 motion polish 3) search facets 4) reviews photos. Never cut payment, ledger, RBAC, audit | Protects money and trust |

---

## 16. GitHub Project Structure

Single org-level Project v2 `KOVIL Delivery` on the public monorepo. Issues are created from `backlog.yaml` by a script (labels → milestones → issues → parent links via sub-issues). GitHub = ops center (issues, projects, milestones, labels, Actions).

### 16.1 Projects v2 fields

| Field | Type | Values | Used for |
|---|---|---|---|
| Status | Single select | Backlog, Ready, In progress, In review, Blocked (owner), Blocked (legal), Done | Board columns |
| Priority | Single select | P0, P1, P2, P3 | Sort |
| Phase | Single select | P0 … P9 | Roadmap grouping |
| Area | Single select | Mirrors `area:*` labels | Filtering |
| Size | Single select | XS (≤0.5 d), S (≤1 d), M (≤3 d), L (≤1 wk), XL (split) | Capacity |
| Estimate | Number | Days | Burndown |
| Iteration | Iteration | 2-week | Sprint board |
| Owner gate | Single select | None, Needs owner, Approved | Owner queue |
| Risk | Single select | Low, Med, High | Review depth |
| Start / Target | Date | — | Roadmap bars |
| Parent | Text | Epic/feature key | Hierarchy filter |
| ADR | Text | ADR-### | Traceability |

Automation (built-in workflows): item added → Status Backlog; PR opened → In review; PR merged or issue closed → Done; label `owner-gate` added → Owner gate = Needs owner, Status = Blocked (owner).

### 16.2 Views

| View | Layout | Filter / group | Purpose |
|---|---|---|---|
| Board | Board by Status | Current iteration | Daily execution |
| Roadmap | Roadmap by Target, grouped by Phase | All epics | Timeline |
| Backlog | Table | Status ≠ Done, sort Priority then Size | Grooming |
| Owner queue | Table | Owner gate = Needs owner | Owner decisions |
| Legal gates | Table | label `legal-gate` | ADR-033 items |
| Security | Table | label `type:security` or `area:security` | Security debt |
| Agent queue | Board | label `ai-agent-ok`, Status Ready | Agent pickup |
| By milestone | Table grouped by Milestone | Open | Milestone exit tracking |

### 16.3 Label taxonomy

Full name, hex colour, meaning. Names are exact (also in `backlog.yaml` `labels:`).

| Label | Colour | Meaning |
|---|---|---|
| `type:epic` | #3E4B9E | Epic (parent of features) |
| `type:feature` | #0075CA | Feature (parent of tasks) |
| `type:task` | #CFD3D7 | Task (unit of work, ≤3 d) |
| `type:spike` | #D4C5F9 | Time-boxed research |
| `type:bug` | #D73A4A | Defect |
| `type:adr` | #7F5AF0 | Decision record change |
| `type:docs` | #006B75 | Documentation only |
| `type:security` | #E11D21 | Security control or finding |
| `area:identity` | #5319E7 | auth, user, OTP, passkey |
| `area:rbac-audit` | #6F42C1 | roles, permissions, audit, critical settings |
| `area:catalog` | #0E8A16 | product, category, variant |
| `area:seller` | #2EA44F | seller onboarding, seller tools |
| `area:checkout` | #FBCA04 | cart, checkout |
| `area:order` | #FEF2C0 | order state machine, stock |
| `area:payment` | #E4B400 | Toss payments, webhooks |
| `area:settlement` | #B08800 | ledger, payouts, fees, reconciliation |
| `area:console` | #1D76DB | admin/staff/developer console |
| `area:customer-app` | #0052CC | Expo app |
| `area:web-seo` | #0969DA | public website, SEO |
| `area:design` | #BFD4F2 | Kovil Glass tokens, primitives |
| `area:i18n` | #C2E0C6 | locales, RTL |
| `area:ads` | #D93F0B | placements, campaigns, creatives, sandbox |
| `area:notify` | #A2EEEF | SMS, alimtalk, email, push, consent |
| `area:search` | #7057FF | FTS, filters, recs |
| `area:growth` | #F9D0C4 | referral, coupons, loyalty, email |
| `area:analytics` | #8957E5 | events, MVs, conversion |
| `area:ai` | #B60205 | AI platform and features |
| `area:infra` | #495057 | Terraform, AWS, Cloudflare, CI/CD |
| `area:security` | #E11D21 | hardening, pen test, supply chain |
| `area:legal` | #5C2D91 | e-commerce act, PIPA, tax |
| `prio:P0` | #B60205 | Must before next milestone exit |
| `prio:P1` | #D93F0B | Needed for milestone |
| `prio:P2` | #FBCA04 | Should |
| `prio:P3` | #C2E0C6 | Nice to have |
| `owner-gate` | #000000 | Needs owner action (purchase, legal, account). Never agent-executed |
| `blocked:owner` | #E99695 | Waiting on owner decision/purchase |
| `legal-gate` | #5C2D91 | Blocks launch until counsel/adviser sign-off |
| `risk:residency` | #F5A623 | Touches personal data leaving ap-northeast-2 (ADR-038) |
| `needs-adr` | #FFCC80 | Decision not recorded yet |
| `ai-agent-ok` | #7CC0FF | Agent may pick up (≤1 d, tests in acceptance) |

### 16.4 Issue and PR templates

| File | Purpose | Required fields |
|---|---|---|
| `.github/ISSUE_TEMPLATE/epic.yml` | Epic | Goal, features list, exit criteria, ADR refs |
| `.github/ISSUE_TEMPLATE/feature.yml` | Feature | User story, acceptance (Given/When/Then), parent epic |
| `.github/ISSUE_TEMPLATE/task.yml` | Task | Parent feature, subtasks checklist, size, tests to add |
| `.github/ISSUE_TEMPLATE/bug.yml` | Bug | Env, steps, expected, actual, severity, logs with requestId |
| `.github/ISSUE_TEMPLATE/spike.yml` | Spike | Question, time box, output doc path |
| `.github/ISSUE_TEMPLATE/owner-gate.yml` | Owner action | Action, cost (USD/KRW), blocks, deadline |
| `.github/ISSUE_TEMPLATE/legal.yml` | Legal/compliance gate | Law article, owner, adviser, decision needed |
| `.github/ISSUE_TEMPLATE/config.yml` | Routing | `blank_issues_enabled: false`; security reports → GitHub private advisory link |
| `.github/pull_request_template.md` | PR | Linked issue, ADR refs, test evidence, `risk:residency` checkbox, security-review checkbox for `auth/`, `payment/`, `settlement/` |
| `.github/CODEOWNERS` | Review routing | `backend/**/payment/**`, `**/settlement/**`, `**/auth/**`, `infra/**`, `.github/**` → founder (solo; Assumption) |

### 16.5 Workflows (`.github/workflows/`)

| Workflow | Trigger | Does | Gate |
|---|---|---|---|
| `ci.yml` | PR | lint, unit, ArchUnit, Testcontainers, OpenAPI diff (oasdiff), web/app tests | Required check |
| `codeql.yml` | PR + weekly | CodeQL java, js/ts, actions | Required check |
| `gitleaks.yml` | PR + push | secret scan | Required check |
| `dependency-review.yml` | PR | block vulnerable new deps | Required check |
| `build.yml` | push `main` | build image (ARM64), Trivy, Cosign sign, push ECR, CycloneDX SBOM | none |
| `deploy-dev.yml` | merge to `main` | OIDC → ECS dev, smoke `/actuator/health/readiness` | `dev` env |
| `deploy-stg.yml` | release tag `rc-*` | promote digest to stg | `stg` env |
| `deploy-uat.yml` | RC tag | ephemeral env via workspace, destroy job after sign-off | `uat` env |
| `deploy-prod.yml` | release tag | promote digest, auto-rollback on failed smoke | `prod` env, owner reviewer |
| `infra-plan.yml` | PR touching `infra/**` | `terraform plan` posted to PR | read-only role |
| `infra-apply.yml` | manual | `terraform apply` | `infrastructure` env, owner reviewer |
| `web-deploy.yml` | push `main` on `apps/web` | Cloudflare Pages/Workers deploy | `web` env |
| `mobile-release.yml` | tag `mobile-*` | EAS build/submit; EAS Update for JS-only | `mobile` env, owner reviewer |
| `openapi-publish.yml` | push `main` | publish spec + generate `packages/api` | none |
| `project-sync.yml` | issues/PR events | add to Project, set fields from labels | token secret |
| `release-drafter.yml` | push `main` | release notes from conventional commits | none |
| `stale.yml` | daily | label stale issues (no owner-gate) | none |
| `cost-check.yml` | weekly | AWS Budgets + Cost Explorer summary to Slack/Discord when set | read-only role |

### 16.6 Repository settings

| Setting | Value |
|---|---|
| Default branch | `main`, protected: 1 review (founder, Assumption), required checks, linear history, squash merge |
| Branch names | `feat/`, `fix/`, `chore/`, `docs/` + kebab (ADR-025) |
| Commits | Conventional commits (`feat(order): reserve stock on create`) |
| Actions | SHA-pinned; `permissions: contents: read` default; OIDC only |
| Environments | `dev`, `stg`, `uat`, `prod`, `infrastructure`, `mobile`, `web`; `prod`, `infrastructure`, `mobile` require reviewer (ADR-025 rev.1) |
| Secrets | GitHub secrets for CI only; runtime secrets in AWS Secrets Manager `kovil/{env}/…` (ADR-026) |
| Security | Secret scanning + push protection on; private vulnerability reporting on; Dependabot for `gradle`, `npm/pnpm`, `github-actions`, `docker` |

---

## 17. Milestones

Format `M{n}-{theme}` (ADR naming). Target dates = Assumption, start 2027-01-11, moves with owner gates.

| Milestone | Phase | Target (Assumption) | Exit criteria | Owner gate |
|---|---|---|---|---|
| M0-foundation | P0 | 2027-01-25 | Monorepo CI green; compose stack up; ADRs accepted | none |
| M1-core-backend | P1 | 2027-02-26 | Auth, RBAC, audit, catalog core; ArchUnit green | none |
| M2-app-shell | P2 | 2027-03-23 | Tokens, glass primitives, shell on Android emu + web; i18n ko/en | none |
| M3-commerce-mvp | P3 | 2027-05-11 | Cart → checkout → Toss test payment → order PAID; dev env | AWS accounts, domain, Toss test keys |
| M4-seller-settlement | P4 | 2027-06-19 | Seller onboarding; ledger; payout test; console v1 | Toss 지급대행 access |
| M5-launch-clothing | P5 | 2027-07-24 | Legal gates closed; soft launch go/no-go | 통신판매업, tax adviser, prod account |
| M6-web-ads | P6 | 2027-08-25 | Public SEO site live; ads + partner campaign | Cloudflare Pro |
| M7-growth-newcomer | P7 | 2027-Q4 (rolling) | Food + USIM/eSIM listings; referral, coupons | USIM legal memo |
| M8-ai | P8 | 2028-Q1 (rolling) | First 3 AI features with residency sign-off | Consent copy |
| M9-scale-hardening | P9 | 2028-Q2 (before public GA) | Pen test clean; PIPA review; 10× load test | Pen-test vendor (paid) |

---

## 18. Epics

Prior-art mapping: `kv-merge` FEATURES E00–E29 are rebased into the epics below (column "Prior"). Epic numbering here supersedes prior numbering.

| Epic | Title | Phase | Milestone | Prio | Size | Backend modules (ADR-001) | Prior | Owner gate |
|---|---|---|---|---|---|---|---|---|
| E00 | Foundations: monorepo, CI, governance | P0 | M0 | P0 | M | — | E00 (partial) | no |
| E19 | Infra and deploy (local → dev) | P0–P3 | M0, M3 | P0 | L | — | PLAN Phase 6 | yes (dev) |
| E01 | Identity and auth | P1 | M1 | P0 | L | auth, user, address | E24 partial | SOLAPI account |
| E02 | RBAC, audit, critical settings | P1 | M1 | P0 | M | auth, system, audit | PLAN Phase 1 | no |
| E03 | Catalog and seller core | P1 | M1 | P0 | L | seller, catalog | E09 partial | no |
| E04 | Design system and customer shell | P2 | M2 | P0 | L | — (app) | PLAN Phase 2 | no |
| E05 | Cart, checkout, orders | P3 | M3 | P0 | XL | cart, order, promo | E01 | Toss test keys |
| E06 | Payments (Toss) | P3 | M3 | P0 | M | payment, integration.toss | E02 | Toss live contract (P5) |
| E07 | Returns, refunds, buyer protection | P5 | M5 | P0 | L | order, payment | E12, E25 | no |
| E08 | Settlement, payouts, tax receipts | P4 | M4 | P0 | XL | settlement | E17 | tax adviser (P5) |
| E09 | Seller app area and dashboard | P4 | M4 | P1 | L | seller | E18, PLAN Phase 3 | no |
| E10 | Admin console | P4 | M4 | P0 | L | admin, audit | PLAN Phase 4 | no |
| E11 | Notifications and consent | P3 | M3 | P0 | M | notify, integration.solapi | E00 part, E16 | SOLAPI sender ID |
| E12 | Search, discovery, reviews | P5 | M5 | P1 | L | search, review | E08, E10 | no |
| E13 | Ad platform and sandbox | P6 | M6 | P1 | L | ads, content | E19, E20 | no |
| E14 | Public website and SEO | P6 | M6 | P1 | L | content (apps/web) | PLAN (none) | Cloudflare Pro |
| E15 | Growth: referral, coupons, loyalty | P7 | M7 | P1 | L | promo, review | E03, E04, E05 | no |
| E16 | Analytics and events | P5 | M5 | P1 | M | events (partitioned) | PLAN (none) | no |
| E17 | AI platform and features | P8 | M8 | P2 | XL | ai | E28 | Consent copy |
| E18 | Security, DR, hardening, launch readiness | P5–P9 | M5, M9 | P0 | L | — | PLAN Phase 9 | pen-test vendor |

Notes: E02 is pulled forward ahead of E01 polish because ADR-012/019 must hold before any admin write exists. E16 starts small in P5 (ADR-008 phase 1) so launch KPIs exist.

---

## 19. Features

Format: `F{epic}-{nn}` · size in brackets. P0–P2 epics fully decomposed (tasks in §20). P3+ at feature level.

### E00 Foundations (P0)
- F00-01 Monorepo and toolchain [S]
- F00-02 CI baseline and supply chain [M]
- F00-03 Governance: labels, milestones, Project, templates, ADR log [S]

### E19 Infra and deploy
- F19-01 Local env: docker compose, Flyway V1 [S] (P0)
- F19-02 Terraform scaffold, plan-only [M] (P0)
- F19-03 Dev env: accounts, OIDC, deploy-dev, budgets [L] (P3, owner gate)
- F19-04 stg, UAT (ephemeral), prod (Multi-AZ, PITR) [L] (P5)

### E01 Identity and auth (P1)
- F01-01 Password credentials and token service [M]
- F01-02 Phone and email OTP [M]
- F01-03 Abuse baseline: Turnstile, rate limits [S]

### E02 RBAC, audit, critical settings (P1)
- F02-01 Role and permission model [M]
- F02-02 Append-only audit log [S]
- F02-03 Critical settings and change_request [M]

### E03 Catalog and seller core (P1)
- F03-01 Seller grant request and identity record [M]
- F03-02 Categories and product status machine [M]
- F03-03 Money and id primitives, cursor pagination [S]

### E04 Design system and customer shell (P2)
- F04-01 Kovil Glass tokens [M]
- F04-02 Glass primitives and fallback chain [M]
- F04-03 i18n scaffold and RTL [S]
- F04-04 Expo shell and route groups [M]
- F04-05 Mock-API screens: home, category, product, cart [M]

### E05 Cart, checkout, orders (P3)
- F05-01 Server cart and multi-seller split [L]
- F05-02 Order state machine and stock reservation (TTL 15 min) [L]
- F05-03 Checkout UI and seller identity block [M]
- F05-04 Coupon/promo hook (preview contract) [S]

### E06 Payments (P3–P5)
- F06-01 payment_intent, confirm with amount check [M]
- F06-02 Webhook: signature verify, 200 ≤10 s, re-fetch [M]
- F06-03 Refund and cancel flows [M]
- F06-04 Payment methods (virtual account, easy pay) [M]

### E07 Returns, refunds, buyer protection (P5)
- F07-01 구매확정 and auto-release timer (N=7, A12) [S]
- F07-02 Return/exchange request and inspection [M]
- F07-03 Price-protection credit [S]

### E08 Settlement, payouts, tax (P4–P5)
- F08-01 Double-entry ledger and journal rules [L]
- F08-02 fee_policy versioned rows [S]
- F08-03 Payout create → approve (step-up above ₩5M) [M]
- F08-04 Toss 지급대행 integration, batches ≤100 [L]
- F08-05 Daily reconciliation vs Toss settlement [M]
- F08-06 Receipt issuance via agency model (blocked on adviser) [M]

### E09 Seller area (P4)
- F09-01 Seller onboarding wizard (L1 + manual docs) [M]
- F09-02 Product submit wizard and review status [M]
- F09-03 Seller dashboard: orders, payouts, ad spend (E18 prior) [M]

### E10 Admin console (P4)
- F10-01 Console shell: TanStack Router guards, PWA [M]
- F10-02 Product review queue [S]
- F10-03 Seller verification, payouts approval [M]
- F10-04 DEVELOPER: settings, flags, role grants, audit viewer [M]

### E11 Notifications and consent (P3)
- F11-01 Consent registry (정보성 vs 광고성) [S]
- F11-02 Outbox → SQS → channel workers, DLQ [M]
- F11-03 SOLAPI SMS/알림톡 adapter, templates per locale [M]
- F11-04 Expo Push and email (SES) [S]

### E12 Search, discovery, reviews (P5)
- F12-01 PG FTS + pg_trgm search v1, attribute filters [M]
- F12-02 Rule-based recommendations (co-view) [M]
- F12-03 Reviews: text, photo, verified purchase [M]

### E13 Ad platform and sandbox (P6)
- F13-01 Placements and campaigns, seller-set bids and caps [L]
- F13-02 Creative pipeline: sanitizer, versioning, review queue [M]
- F13-03 Sandbox serving on `ads-usercontent` domain, CSP [M]
- F13-04 Impression/click events, honest sponsored label [S]

### E14 Public website and SEO (P6)
- F14-01 apps/web Next.js, OpenNext on Workers [M]
- F14-02 Product/category ISR, purge on ProductChanged [M]
- F14-03 Blog, news, landing, campaign blocks [M]
- F14-04 sitemap, robots, JSON-LD, hreflang ×21 [S]
- F14-05 Universal/App Link files on kovil.<domain> [S]

### E15 Growth (P7)
- F15-01 Referral and welcome pack [M]
- F15-02 Coupons with stacking rules [L]
- F15-03 Points ledger, check-in, tiers [M]
- F15-04 Newcomer kit: food and daily goods categories [M]
- F15-05 USIM/eSIM partner listings (legal-gate) [M]

### E16 Analytics and events (P5)
- F16-01 events table, monthly partitions, first-party click IDs [M]
- F16-02 Materialized views for seller and ops KPIs [S]
- F16-03 Funnel dashboard in console [S]

### E17 AI platform (P8)
- F17-01 AiProvider port, Titan embeddings (Seoul), noop adapter [M]
- F17-02 PII redaction and prompt-hash logging [S]
- F17-03 Categorization (rules + embeddings) [M]
- F17-04 Search rerank [M]
- F17-05 Support assistant with consent [L]
- F17-06 Seller assistant [M]

### E18 Security, DR, hardening (P5–P9)
- F18-01 Restore drill runbook and first run [S]
- F18-02 Load test 2× (P5), 10× (P9) [M]
- F18-03 Pen test (paid) and fix bar [L]
- F18-04 PIPA register and 국외이전 disclosure [M]
- F18-05 ISMS-P readiness check [S]
- F18-06 SBOM, Cosign verify at deploy [S]

---

## 20. Tasks (P0–P2 full)

Size: XS ≤0.5 d, S ≤1 d, M ≤3 d, L ≤1 wk. `AI` = `ai-agent-ok` candidate.

| Task | Feature | Title | Size | AI | Acceptance (testable) |
|---|---|---|---|---|---|
| T00-01 | F00-01 | pnpm + Turborepo skeleton, Gradle multi-project | M | yes | `pnpm -r build` and `./gradlew build` green in CI |
| T00-02 | F00-01 | Pre-commit: gitleaks, formatter, commitlint | S | yes | Commit with fake key rejected; Conventional Commit enforced |
| T00-03 | F00-02 | ci.yml: lint, unit, ArchUnit, OpenAPI diff, CodeQL, dep-review | M | no | Required checks on `main`; PR with breaking `/v1` change fails |
| T00-04 | F00-02 | SHA pinning, Dependabot, CODEOWNERS, branch protection | S | yes | Settings verified by `gh api`; Dependabot PR opens |
| T00-05 | F00-03 | Labels, milestones, Project v2 created from backlog.yaml | S | yes | `gh label list` and milestone count equal yaml |
| T00-06 | F00-03 | ADR log and template; mark spine accepted | XS | yes | `docs/00-decisions.md` status = Accepted |
| T19-01 | F19-01 | docker compose: PG 17, MinIO, Valkey, Toss/SOLAPI mocks | M | yes | `docker compose up` healthy in <2 min on clean machine |
| T19-02 | F19-01 | Flyway V1 baseline + Testcontainers base class | S | yes | Migration applies on empty DB; re-run is no-op |
| T19-03 | F19-02 | Terraform modules skeleton (network, ecs-service, rds-postgres, s3-bucket, sqs-queue, edge-cloudflare, ci-oidc, budgets) | M | yes | `terraform validate` green; no apply path exists |
| T19-04 | F19-02 | infra-plan.yml and infra-apply.yml, disabled until owner gate | S | no | Apply job refuses without `infrastructure` env approval |
| T01-01 | F01-01 | Email+password, Argon2id (m=19 MiB, t=2, p=1), min 10 chars, HIBP k-anon | M | no | Hash params asserted; known breached password rejected (mock) |
| T01-02 | F01-01 | ES256 access JWT 15 min, JWKS, opaque refresh 30 d rotating, family revoke | L | no | Reused refresh revokes family (test); JWKS `kid` rotation test |
| T01-03 | F01-02 | OTP service: 6 digits, 5 min, 5 attempts, HMAC; SOLAPI behind port | M | no | 6th attempt locked; plaintext code never stored |
| T01-04 | F01-02 | Email OTP via SES port (mock locally) | S | yes | Same OTP rules as T01-03 tests pass |
| T01-05 | F01-03 | Turnstile verify on signup/OTP send; Bucket4j on Caffeine | M | no | 429 after limit per IP/account/phone; Turnstile failure → 403 |
| T01-06 | F01-03 | Passkey (WebAuthn) registration/login stub for staff MFA | M | no | Passkey ceremony test vectors pass; flag off by default |
| T02-01 | F02-01 | role_permission and user_role tables; deny-by-default; `@PreAuthorize` | M | no | Unlisted endpoint returns 403 in test |
| T02-02 | F02-01 | Guard rules: no self-role edit; ADMIN cannot grant ADMIN/DEVELOPER | S | no | Unit + integration tests for each rule |
| T02-03 | F02-02 | audit_log partitioned monthly, append-only trigger, writer with requestId | M | no | UPDATE/DELETE on audit_log raises; each privileged write logged |
| T02-04 | F02-02 | Audit read API (ADMIN read, DEVELOPER full) | S | yes | Role matrix test |
| T02-05 | F02-03 | system_settings.critical + change_request with 24 h cooldown | M | no | Apply before cooldown rejected; audit row created |
| T02-06 | F02-03 | DEVELOPER-only write path; step-up stub | S | no | ADMIN write to critical → 403 (test) |
| T03-01 | F03-01 | seller_profile and SELLER grant request state machine | M | no | Transitions REQUESTED→VERIFYING→APPROVED/REJECTED only |
| T03-02 | F03-01 | Identity fields (통신판매업 no, 사업자등록 no, rep, address) encrypted + blind index | M | no | Column ciphertext in DB; blind-index lookup works |
| T03-03 | F03-02 | categories tree with locale jsonb names | M | yes | Tree query returns ordered path; ko/en fallback tested |
| T03-04 | F03-02 | product + status machine DRAFT→REVIEW→ACTIVE→SUSPENDED | M | no | Illegal transition rejected |
| T03-05 | F03-03 | UUIDv7 generator, KRW BIGINT money type, cursor pagination helper | S | yes | Monotonic ids; limit>100 clamped; money never float |
| T03-06 | F03-02 | Flyway V2–V3 catalog migrations | S | yes | Migrations apply; expand/contract note in file header |
| T04-01 | F04-01 | tokens.json → Style Dictionary → CSS vars + RN theme | M | yes | Build emits both; diff CI check |
| T04-02 | F04-02 | GlassCard, GlassSheet, GlassTile, Price, Button, Chip | L | yes | Storybook-like snapshot tests; fallback chain selected by capability |
| T04-03 | F04-03 | packages/i18n: ICU, ko+en canonical, 21 scaffolds, fallback en→ko | M | yes | Missing key falls back; ICU plural test |
| T04-04 | F04-03 | RTL: logical CSS lint rule; `ar`/`ur` screen test | S | yes | Lint fails on `margin-left`; `ar` screen mirrors |
| T04-05 | F04-04 | apps/customer Expo SDK 58, Expo Router, (shop) and lazy (seller) groups | M | no | Customer bundle has no `(seller)` chunk (bundle test) |
| T04-06 | F04-05 | Home, category, product, cart screens on mock API via packages/api | L | yes | Screens render from generated client; no hard-coded data |
| T04-07 | F04-05 | Reduce-motion and reduce-transparency honored; spring motion via Reanimated 4 | M | no | Toggle test; frame-time check on emulator (Assumption: device) |

---

## 21. Subtasks (P0–P2 full)

Each subtask is one checklist line in `backlog.yaml` task bodies.

| Task | Subtasks |
|---|---|
| T00-01 | (1) root `pnpm-workspace.yaml` + `turbo.json` with remote cache off · (2) `apps/customer`, `apps/console`, `apps/web`, `packages/{ui,i18n,api,config}` stubs · (3) `backend/settings.gradle.kts` with Modulith modules from ADR-001 · (4) CI job per workspace |
| T00-02 | (1) gitleaks hook · (2) prettier/eslint presets in `packages/config` · (3) commitlint config |
| T00-03 | (1) lint+unit job · (2) ArchUnit + Modulith `verify()` job · (3) oasdiff job against `main` spec · (4) CodeQL + dependency-review + gitleaks jobs |
| T00-04 | (1) pin every action to SHA · (2) Dependabot for gradle, pnpm, github-actions, docker · (3) CODEOWNERS for payment/settlement/auth/infra · (4) branch protection via `gh api` |
| T00-05 | (1) `labels.yaml` from §16.3 · (2) milestones M0–M9 · (3) Project v2 fields and views from §16.1–16.2 (manual UI step noted) · (4) script creates issues from `backlog.yaml` |
| T00-06 | (1) status Accepted in spine · (2) `docs/adr/_template.md` · (3) ADR index |
| T19-01 | (1) compose services with healthchecks · (2) MinIO bucket `kovil-media-local` · (3) Toss and SOLAPI mock servers returning canned JSON · (4) `make up` target |
| T19-02 | (1) Testcontainers PG 17 base class · (2) V1 creates `event_publication` outbox and `audit_log` partition scaffold · (3) migration CI job |
| T19-03 | (1) modules per ADR-022 with variables, no defaults for account IDs · (2) `terraform validate` in CI · (3) tfvars for dev/stg/uat/prod keys only |
| T19-04 | (1) plan workflow read-only OIDC · (2) apply behind `infrastructure` env reviewer · (3) manual `workflow_dispatch` only |
| T01-01 | (1) Argon2id service with parameters in config · (2) password policy min 10 chars · (3) HIBP k-anon client behind port, mock in tests |
| T01-02 | (1) ES256 key from Secrets Manager (local: file) · (2) JWKS endpoint · (3) refresh table with `family_id`, reuse detection · (4) 15 min / 30 d TTLs in config |
| T01-03 | (1) OTP generator 6 digits · (2) HMAC-SHA256 storage · (3) attempts counter, 5 min TTL · (4) SOLAPI port + mock adapter |
| T01-04 | (1) SES port · (2) mock adapter writes to log with OTP redacted |
| T01-05 | (1) Turnstile server verify · (2) Bucket4j with Caffeine · (3) keys per IP, account, phone, endpoint · (4) 429 problem+json |
| T01-06 | (1) WebAuthn library evaluation (spike output) · (2) registration and assertion endpoints · (3) feature flag `auth.passkey` default off |
| T02-01 | (1) tables with FK to users · (2) seed matrix from ADR-012 · (3) `@PreAuthorize` helper · (4) deny-by-default filter test |
| T02-02 | (1) service-level check · (2) controller tests · (3) ArchUnit rule on role grant code path |
| T02-03 | (1) monthly partition creation job · (2) trigger rejects UPDATE/DELETE · (3) `AuditWriter` with actor, action, target, before, after, ip, ua, requestId |
| T02-04 | (1) `GET /v1/audit-logs` cursor paged · (2) role matrix test |
| T02-05 | (1) `critical` column · (2) `change_request` table · (3) cooldown check in service · (4) audit row on request and on apply |
| T02-06 | (1) DEVELOPER-only endpoint · (2) step-up stub returns 412 until passkey (flag) · (3) negative tests for ADMIN |
| T03-01 | (1) state table · (2) transition guard · (3) notification event `SellerRequestSubmitted` via outbox |
| T03-02 | (1) AES-256-GCM envelope with KMS data key port (local: static key from env, validated at start) · (2) blind index HMAC · (3) masked output DTO |
| T03-03 | (1) `category` and `category_name` tables · (2) recursive CTE path query · (3) ko/en fallback test |
| T03-04 | (1) status enum · (2) transition table · (3) review queue event |
| T03-05 | (1) UUIDv7 generator · (2) `Money` value type (Long KRW) · (3) cursor helper with max 100 |
| T03-06 | (1) V2 categories · (2) V3 products · (3) header comment with expand/contract note |
| T04-01 | (1) `tokens.json` with palette from ADR-030 · (2) Style Dictionary configs for web and RN · (3) diff check in CI |
| T04-02 | (1) primitives with props typed · (2) capability detector: expo-glass-effect → expo-blur → solid · (3) snapshot tests |
| T04-03 | (1) ICU runtime · (2) `ko.json`, `en.json`, 19 empty scaffolds · (3) fallback resolver test |
| T04-04 | (1) ESLint rule for physical properties · (2) RTL preview route · (3) `I18nManager` wrapper |
| T04-05 | (1) Expo Router layout with groups · (2) lazy import of seller stub · (3) bundle-analysis CI check |
| T04-06 | (1) generated client from `packages/api` · (2) four screens with loading and error states · (3) mock server contract tests |
| T04-07 | (1) reduce-motion query · (2) reduce-transparency query · (3) emulator frame-time sample recorded in issue |

---

## Challenges and open questions

| ID | Item | Type | Proposed handling |
|---|---|---|---|
| C1 | ADR-029 lists 21 locales for launch. Solo founder cannot translate 21 well by P2 | Challenge to ADR-029 | Follow spine: 21 scaffolds exist from P2. Full translation only for ko, en, zh-Hans, vi, th, uz, ru, ja, tl by P7; rest by ICU fallback to en. Assumption: machine translation (ai module) with review |
| C2 | ADR-032 individual sellers capped at 10M KRW/week until PARTIALLY_APPROVED; launch seller base is mostly small wholesalers | Challenge to ADR-032 | Launch with 사업자등록 sellers only (individuals via phone verification path later). Confirm with Toss before P4 |
| C3 | ADR numbering jumps 012 → 019 in spine (013–018 not written) | Open question | Owner to confirm whether 013–018 are merged into 009–012 or pending |
| C4 | Toss webhook dedupe header unverified (ADR-004 fallback) | Open question | Spike in P3; use `paymentKey+status+timestamp` fallback until checked |
| C5 | Bedrock in Seoul = Global only; Titan v2 in Seoul (A4) unverified | Open question | P8 spike gates ADR-037 implementation |
| C6 | Owner has no 통신판매업 / 사업자등록 / tax adviser / Apple-Google accounts | Blocker | Tracked as `owner-gate` + `legal-gate` issues; M5 cannot close without them |
| C7 | Spring Boot 4.2 Java 21 baseline (A1) | Open question | Verify in T00-01 before pinning Gradle plugin |
