# KOVIL · Docs index (pre-coding plan, rev.1, 2026-12-07)

Binding: `00-decisions.md` wins over every other file. Change = new ADR revision in 00. Style: `Assumption:` = unverified.

## Index and deliverable map

| File | Covers | Deliverables |
|---|---|---|
| `00-decisions.md` | Binding decision spine (45 at-a-glance rows, ADRs, rev.1 challenge log R1–R35, glossary, naming, owner-blocked items, assumptions register) | Spine (all) |
| `01-business.md` | Business, competitors, market, personas, open questions | 1 Executive Summary · 2 Business Analysis · 3 Competitor Analysis · 4 Market Analysis · 5 User Personas |
| `02-requirements.md` | Functional and non-functional requirements; UX principles (zigzag-derived) | 6 Functional Requirements · 7 Non-Functional Requirements · 6A UX analysis (extra) |
| `03-architecture.md` | System, database, API, service architecture | 8 Complete System Architecture · 9 Database Architecture · 10 API Architecture · 11 Service Architecture |
| `04-platform.md` | AWS, security (STRIDE, RBAC/ABAC, audit, ad sandbox), repo structure | 12 AWS Architecture · 13 Security Architecture (incl. marketing HTML sandboxing, ADR-035) · 14 Repository Structure |
| `05-roadmap.md` | Phases P0–P9, GitHub project, milestones M0–M9, epics, features, tasks, subtasks | 15 Development Roadmap · 16 GitHub Project Structure · 17 Milestones · 18 Epics · 19 Features · 20 Tasks · 21 Subtasks |
| `backlog.yaml` | Machine-readable backlog: 40 labels, 10 milestones, 136 issues (20 epics, 81 features, 35 tasks); validated | Feeds 16–21 |
| `06-operations.md` | QA, deployment, monitoring, backup, DR | 22 QA Strategy · 23 Deployment · 24 Monitoring · 25 Backup · 26 Disaster Recovery |
| `07-growth.md` | Marketing, SEO, seller and customer acquisition (incl. retention §30.3, referral, partner), revenue | 27 Marketing · 28 SEO · 29 Seller Acquisition · 30 Customer Acquisition + Retention · 31 Revenue · A1 Ad Platform Design (extra) · A2 Marketing Analytics (extra) · A3 AI Features Roadmap (extra) |
| `08-strategy.md` | Scaling, cost, risk, tech-debt prevention, future expansion, owner open questions | 32 Long-Term Scaling · 33 Cost Analysis · 34 Risk Analysis · 35 Technical Debt Prevention · 36 Future Expansion |

ID rule (rev.1): ADR ID = ADR heading number. At-a-glance row numbers are an index only (row 6 cache ≠ ADR-006 console). Rows 5–9 live in ADR-003. Section numbers 1–36 are the deliverable numbers; `A1–A3` and `6A` are extras.

## Plan in 10 lines

1. KOVIL: multi-vendor commerce for foreigners and newcomers in Korea; clothing first, then food, USIM/eSIM, daily goods, Korean-living services.
2. Backend: Java 21, Spring Boot 4.2 (4.1 fallback), Spring Modulith modular monolith, PostgreSQL 17 (RDS), JdbcClient + Flyway, no JPA.
3. Clients: one Expo SDK 58 customer app (seller = server-gated `(seller)` group); one React 19 console SPA (staff/admin/developer, PWA); public Next.js site on Cloudflare Workers.
4. Infra: AWS ap-northeast-2, ECS Fargate ARM64, Terraform, Cloudflare Pro edge; 3 accounts (mgmt, nonprod, prod); GitHub Actions with OIDC; envs dev/stg/uat/prod.
5. Money: Toss Payments (server-confirmed, amount-checked, webhook re-fetch); marketplace ledger; Toss 지급대행 payouts; KOVIL as 통신판매중개업자 (legal gate).
6. Identity: email/passkey/phone OTP; ES256 JWT; tiered L0–L2 eKYC; RRN never stored; envelope encryption for PII.
7. RBAC: DEVELOPER > ADMIN > STAFF > SELLER > CUSTOMER; critical settings DEVELOPER-only with 24 h cooldown.
8. Ads: `ads` module with seller-controlled bids and caps; marketing HTML in a sandboxed separate domain; partner campaigns with mandatory CPA cap.
9. Growth: ads, partner, referral, SEO and retention fund acquisition (commission LTV ~₩4.4k < CAC ₩8–15k); AI rollout P8 behind a residency gate.
10. Cost: nonprod ≤$150/mo, prod ≤$500/mo at launch incl. Valkey, $550 hard alarm; no billable resource without owner approval.

## Owner decisions needed (top, ordered by launch impact)

1. Legal gates: 통신판매업 신고, 사업자등록, tax adviser (agency model), 공정화법 status. Blocks M5 live sales.
2. Interim seller payout policy: L1 cap ₩1M/mo + manual document check until eKYC vendor contracted (R1). Choose eKYC vendor (paid).
3. Take rate: ≤5–6% all-in vs Toss PG ~3–4% leaves 2–3% net (R33). Confirm fee policy and PG rate.
4. Region-loss DR: encrypted Tokyo copy + 국외이전 disclosure, decided before first live payment (R21).
5. Buy domain + Cloudflare zone; separate registrable domain for `ads-usercontent` (R12).
6. Budget: prod ≤$500 incl. Valkey and 2 NAT; NAT count at launch (1 saves ~$35–45/mo, AZ risk); SNS SMS for P1 pages (R23).
7. Accounts (paid or gated): AWS mgmt bootstrap, Apple Developer ($99/yr), Google Play ($25), SOLAPI Basic (price unverified).
8. Launch seller scope: 사업자등록 businesses only, individuals after PARTIALLY_APPROVED (R19).
9. Targeting: nationality excluded as an ad targeting attribute despite the wedge (07 A1.2). Confirm.
10. Staff security: two DEVELOPER accounts, one hardware-key-only (A9). Staff token TTL 5 min (R11).
11. Verify: Boot 4.2 on Java 21 (A1); Titan v2 and Valkey in Seoul (A3, A4); Toss webhook dedupe header; juso eligibility; Sentry data residency; PIPA 접속기록 and retention periods.
12. Ops: 24/7 P1 coverage for a solo founder (SMS path, on-call policy).

## Top risks

1. Legal and payout blockers slip M5 (통신판매업, tax adviser, payout caps, 공정화법).
2. Unit economics: ads and partner channels must carry CAC; commission alone does not repay it.
3. Solo bus factor and 24/7 P1 coverage with 136 backlog issues.
4. PIPA cross-border exposure (Bedrock Global, Sentry, Cloudflare) and no in-Korea DR.
5. Cost and scale drift: Cloudflare Pro limits near 1M MAU, ISR and hreflang across SKUs × locales, NAT and Valkey fixed costs.

## Open verification (not checked against live sources)

Boot 4.2/Java 21; Bedrock Seoul availability (Titan v2); Valkey Seoul; SOLAPI per-message price; Toss webhook header; RN 0.88 with Expo SDK 58; statutory retention periods; 2027 lunar and seasonal dates.
