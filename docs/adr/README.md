# Architecture Decision Records

Decisions live in two layers. The binding spine is `docs/00-decisions.md`: it holds the ADR set for the whole project, and its status line marks it Accepted (T00-06). New decisions get a file here using `_template.md`, numbered after the spine (next free number, never reuse). A spine ADR superseded by a new file must link to it.

Numbering gap: ADR-013 to ADR-018 are not in the spine (roadmap C3, open question for the owner). Do not invent them.

| ADR | Title | Status | Record |
|---|---|---|---|
| ADR-001 | Modular monolith | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-001--modular-monolith) |
| ADR-002 | Backend stack | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-002--backend-stack) |
| ADR-003 | Persistence | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-003--persistence) |
| ADR-004 | API style | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-004--api-style) |
| ADR-005 | Customer + seller app (merged) | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-005--customer--seller-app-merged) |
| ADR-006 | Admin / staff / developer console | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-006--admin--staff--developer-console) |
| ADR-007 | Public website | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-007--public-website) |
| ADR-008 | Monorepo | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-008--monorepo) |
| ADR-009 | Auth — customers | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-009--auth--customers) |
| ADR-010 | Auth — staff and developer | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-010--auth--staff-and-developer) |
| ADR-011 | Identity and foreigners | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-011--identity-and-foreigners) |
| ADR-012 | RBAC and role hierarchy | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-012--rbac-and-role-hierarchy) |
| ADR-019 | Critical changes and solo founder | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-019--critical-changes-and-solo-founder) |
| ADR-020 | AWS compute | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-020--aws-compute) |
| ADR-021 | Edge and WAF | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-021--edge-and-waf) |
| ADR-022 | IaC | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-022--iac) |
| ADR-023 | AWS accounts | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-023--aws-accounts) |
| ADR-024 | Environments | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-024--environments) |
| ADR-025 | CI/CD | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-025--cicd) |
| ADR-026 | Supply chain and secrets | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-026--supply-chain-and-secrets) |
| ADR-027 | Observability | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-027--observability) |
| ADR-028 | Feature flags | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-028--feature-flags) |
| ADR-029 | i18n | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-029--i18n) |
| ADR-030 | Design system (Kovil Glass) | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-030--design-system-kovil-glass) |
| ADR-031 | Payments | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-031--payments) |
| ADR-032 | Settlement and payouts | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-032--settlement-and-payouts) |
| ADR-033 | Tax, receipts, and legal gates | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-033--tax-receipts-and-legal-gates) |
| ADR-034 | Notifications | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-034--notifications) |
| ADR-035 | Marketing HTML sandboxing | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-035--marketing-html-sandboxing) |
| ADR-036 | Ad platform | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-036--ad-platform) |
| ADR-037 | AI platform and residency | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-037--ai-platform-and-residency) |
| ADR-038 | Data residency | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-038--data-residency) |
| ADR-039 | Data protection, identity keys | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-039--data-protection-identity-keys) |
| ADR-040 | Backups and DR | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-040--backups-and-dr) |
| ADR-041 | Abuse, ATO, fraud | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-041--abuse-ato-fraud) |
| ADR-042 | Native modules | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-042--native-modules) |
| ADR-043 | Deep links and push | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-043--deep-links-and-push) |
| ADR-044 | Store release | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-044--store-release) |
| ADR-045 | Cost discipline | Accepted (spine) | [`00-decisions.md`](../00-decisions.md#adr-045--cost-discipline) |
