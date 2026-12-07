# QA test strategy and runbook

Status: Draft v1 · Binding parents: `docs/06-operations.md` (22 test strategy, 24.2 SLOs, G1–G9 gates), `docs/04-platform.md` (13.12 sandbox, 5.x repo layout), ADR-026 (supply chain), ADR-035 (marketing HTML sandbox).

## 1. Layers and owners

| Layer | Tool | Where | Runs on | Gate |
|---|---|---|---|---|
| Backend unit, ArchUnit, Modulith, Testcontainers | JUnit 5, Testcontainers | `backend/` | PR (`ci.yml` backend job) | G1–G3 |
| Frontend unit and components | Vitest, Testing Library | `apps/*` | PR (`ci.yml` js job) | G3 |
| Web and console E2E | Playwright | `e2e/tests/{console,web,sandbox}` | PR smoke (`e2e.yml`), nightly full | G9 (RC: 100 % critical flows) |
| Sandbox escape (ADR-035) | Playwright | `e2e/tests/sandbox` | PR (`e2e.yml`) | Blocks merge |
| Accessibility | axe-core via `@axe-core/playwright` | `e2e/tests/web/a11y-smoke.spec.ts` | PR | 0 critical/serious per page |
| Mobile E2E | Maestro | `e2e/mobile/flows` | Nightly, RC (manual) | G9 |
| Load | k6 | `load/` | Weekly stg, pre-T1, RC (owner approves stg scale-up via `infrastructure` gate) | 22.5 pass criteria |
| DAST | OWASP ZAP baseline (`security/zap-rules.tsv`) | stg only | Weekly; full active scan before RC | High = block |
| Static and secrets | CodeQL, gitleaks (`.gitleaks.toml`), dependency-review | repo | PR | G5: 0 high, 0 leaks |

Synthetic probes (06 section 15) reuse the read-only Playwright flows against prod with test accounts only, every 15 min.

## 2. Quality gates

| Gate | When | Pass rule |
|---|---|---|
| G1–G3 | PR | Backend `./gradlew build` green (unit, ArchUnit, Modulith, Testcontainers); JS lint, typecheck, unit green |
| G5 | PR | CodeQL 0 high; gitleaks 0 findings; dependency-review 0 high |
| G9 | RC | 100 % critical flows pass in Playwright and Maestro; axe 0 critical/serious; screenshot diffs at 0.2 % threshold |
| Load | Pre-T1 and RC | Profiles in section 5; thresholds from `load/lib/config.js` |
| DAST | Weekly and RC | ZAP: no FAIL rule triggered; WARN items triaged within 14 days |

A failing gate blocks merge or release. Do not weaken a threshold or an expected result to pass; fix the implementation, unless the expectation is provably wrong, and then record why in the PR.

## 3. Running E2E locally (Windows + Git Bash, Docker not required)

Prerequisites: Node per `.node-version`, pnpm 10.12.1 (`packageManager`), `pnpm install` at the repo root once `pnpm-lock.yaml` exists. Do not run `npm install` inside `e2e/`.

```bash
# one-time: Chromium
pnpm --filter @kovil/e2e install-browsers

# build and serve the apps the way CI does
pnpm --filter @kovil/console build && pnpm --filter @kovil/console exec vite preview --port 4173 --strictPort &
pnpm --filter @kovil/web build && pnpm --filter @kovil/web exec next start --port 3000 &

# run
CONSOLE_BASE_URL=http://localhost:4173 WEB_BASE_URL=http://localhost:3000 pnpm --filter @kovil/e2e e2e
pnpm --filter @kovil/e2e e2e:sandbox        # escape tests only
ADS_SANDBOX_CREATIVE_URL=https://ads-usercontent.<domain>/creative/<id> pnpm --filter @kovil/e2e e2e:sandbox   # real origin headers
```

Reports: `e2e/playwright-report/` (HTML), traces on failure.

## 4. Mobile (Maestro)

Install Maestro CLI and run against a dev build on an Android emulator or iOS simulator:

```bash
maestro test -e APP_ID=com.kovil.app -e TEST_EMAIL=$E2E_EMAIL -e TEST_PASSWORD=$E2E_PASSWORD e2e/mobile/flows/sign-in.yaml
maestro test -e APP_ID=com.kovil.app -e SIZE=M e2e/mobile/flows/browse-to-cart.yaml
```

Test credentials come from the local environment or CI secrets, never from repo files. Selectors are English labels; verify them on device when a flow changes.

## 5. Load (k6)

Profiles and thresholds (docs/06 22.5, 24.2):

| Profile | Command | Pass |
|---|---|---|
| Smoke | `k6 run -e PROFILE=smoke load/browse.js` | 0 errors |
| Baseline | `k6 run -e PROFILE=baseline load/browse.js` and `load/search.js` | browse p95 <300 ms, error <0.1 %; search p95 <300 ms |
| Launch peak | `k6 run -e PROFILE=launch load/browse.js` | Checkout p95 <800 ms, error <0.5 % (once `CHECKOUT_ENABLED=1`) |

Set `BASE_URL` to a stg URL, never prod. Baseline and launch runs need a temporarily scaled stg and owner approval.

Checkout (`load/checkout.js`) is a stub: it does nothing until `CHECKOUT_ENABLED=1`, and the endpoint must exist in the OpenAPI contract first.

## 6. DAST (OWASP ZAP)

```bash
docker run --rm -v "$PWD/security:/zap/wrk:rw" ghcr.io/zaproxy/zaproxy:stable \
  zap-baseline.py -t https://stg.<domain> -c zap-rules.tsv -r zap-baseline.html -I
```

Run against stg only. Rule overrides live in `security/zap-rules.tsv`; every IGNORE needs a reason, an owner and an expiry.

## 7. Secrets

`gitleaks detect --config .gitleaks.toml` locally (lefthook pre-commit) and in CI. The allowlist covers fixtures only (`e2e/tests/sandbox/`, `.env.example`, `mocks/`). Do not widen it to `docs/` or source directories to silence a finding; rotate any real leak per ADR-026.

## 8. Adding a test

1. Name the journey and its gate (G-level) before writing it.
2. Critical flow: add a Playwright spec under the matching folder, plus a Maestro flow if mobile.
3. Logic: unit test first (TDD), E2E only for cross-app behaviour.
4. Sandbox changes: add a negative control so the test proves it can fail.

## 9. Known gaps

- Sandbox creative tests run against an inline `srcdoc` fixture until `ads-usercontent` is deployed; the real-origin header check runs only when `ADS_SANDBOX_CREATIVE_URL` is set.
- The XSS corpus for the server-side sanitizer is a backend test (owned by the ads module), not part of this suite.
- Maestro is not run on PRs. Visual regression for mobile is RC only (Assumption).
- Search and checkout load paths depend on endpoints not yet in the contract (OpenAPI owned by another workstream).
- Playwright and Maestro versions were not install-verified in this sandbox (no `pnpm install` run); verify on first CI run.
