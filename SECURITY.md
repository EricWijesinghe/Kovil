# Security Policy

## Supported versions

Pre-launch: only `main` is supported. Versioned support starts at the first production release.

## Reporting a vulnerability

Do not open a public issue or PR for a vulnerability.

Report privately through GitHub: the repository's **Security** tab, then **Report a vulnerability** (private security advisory). Include:

- Affected component and path (e.g. `backend/`, `apps/console`)
- Reproduction steps or proof of concept
- Impact as you understand it, including any personal or payment data exposure

Response is best-effort: KOVIL is run by a solo maintainer. Confirmed issues are fixed before feature work.

If GitHub reporting is unavailable, email EricWijesinghe@hotmail.com with the subject `KOVIL security`.

## Patch path

Known-vulnerable dependencies are patched without waiting on a review: Dependabot security PRs (and patch/minor bumps) auto-merge once required checks pass. A nightly Trivy and OSV scan opens a `security` issue for fixable HIGH/CRITICAL findings. Decision record: `docs/00-decisions.md` (fast security patch path).

## Scope and rules

- Testing only against your own accounts and the local stack. No load, no spam, no access to other users' data.
- Do not include real personal data, card data, or secrets in reports. Redact them.
- Credentials found in the repository: report them the same way. They are rotated first, then removed from history.

## Secrets handling

Secrets live in AWS (Secrets Manager or SSM), never in the repo. CI uses GitHub OIDC with no static keys. Gitleaks runs on every PR and blocks leaks.
