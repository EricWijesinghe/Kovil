# Contributing

Solo-founder repo. The rules below keep trunk-based history readable for future contributors.

## Branches

- Trunk-based on `main`. Short-lived branches, deleted after merge.
- Names: `feat/`, `fix/`, `chore/`, `docs/`, `ci/` plus kebab-case, e.g. `feat/seller-payouts`.
- Never push to `main` directly. Branch protection requires a PR and passing checks.

## Commits and PR titles

- Conventional Commits: `<type>: <description>`. Types: `feat`, `fix`, `refactor`, `docs`, `test`, `chore`, `perf`, `ci`.
- Subject 72 characters or fewer. Body explains why.
- PRs are squash-merged. The PR title becomes the commit subject, so it must follow the same format.
- Diff against the full base range, not the last commit.

## Checks

Required on `main`: `ci` (aggregates lint, backend, JS, terraform, openapi-diff, gitleaks, dependency-review) and `codeql`. Run locally before pushing:

- Backend: `cd backend && ./gradlew build` (Spotless, Error Prone, ArchUnit, Modulith verify, tests)
- JS: `pnpm turbo run lint typecheck test`
- Contract: change `packages/api/openapi.yaml` and regenerate the client; `/v1` breaking changes fail `openapi-diff`

Install the pre-commit hooks (gitleaks, formatter, commitlint) once they land in T00-02.

## Decisions

Anything that changes architecture, data, security, or cost needs an ADR in `docs/adr/` (template: `_template.md`). Link it from the PR.

## Review scope

`.github/CODEOWNERS` sets which paths need the owner's review (payment, settlement, auth, infra, `.github`). The owner cannot approve own PRs, so the CI gate and CODEOWNERS notifications are the review model for now.

## Labels, milestones, issues

Labels come from `.github/labels.yml`, synced by `labels-sync`. Issues and milestones come from `docs/backlog.yaml`, created by `scripts/seed-github.py`. Do not hand-create duplicates.
