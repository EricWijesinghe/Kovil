## What and why

<!-- Link the backlog key (e.g. T00-03) and any ADR. Title must be a Conventional Commit: <type>: <description> -->

## Checks
- [ ] Tests added or updated (`./gradlew build` in backend, `pnpm turbo run test` in JS)
- [ ] No secrets, keys, or personal data in the diff (gitleaks passes)
- [ ] New user-facing strings added to `packages/i18n` locales (en and ko at minimum)
- [ ] Role checks enforced server-side for any new endpoint
- [ ] OpenAPI change (`packages/api/openapi.yaml`) is non-breaking for `/v1`, or the break is recorded in an ADR
- [ ] Payment, settlement, auth, or infra change: security review requested (CODEOWNERS)
- [ ] Decision made here is recorded as an ADR in `docs/adr/`
