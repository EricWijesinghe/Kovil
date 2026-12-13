# Deploy and rollback

> KOVIL account (2026-12-13): deploy and roll back with `deploy-kovil-account.yml` (manual dispatch, owner approval on
> `production`). Roll back = run it again with the previous good digest (the workflow summary of each build lists it).
> There is no ALB: health is the cloudflared container's readiness probe (300 s start period). Steps below that mention
> tfvars `api_image`, stg or target groups describe the old DODA-era stack.

Deploys are digest-pinned container images (`api_image` with `@sha256:` in each env tfvars) rolled out by ECS. The ECS service has a deployment circuit breaker with rollback enabled and `minimumHealthyPercent=100`, `maximumPercent=200`. Target group health check: `/actuator/health/readiness`, grace period 60 s.

## Before deploying to prod

- [ ] Change merged on `main` with CI green (including OpenAPI breaking-change gate, oasdiff).
- [ ] Migration rehearsed on a stg restore (see `db-restore.md`) if it touches `order`, `payment`, `ledger_entry`.
- [ ] Feature flags for risky paths default off.
- [ ] Not inside an error-budget freeze (`06-operations.md` 24.2) unless the change is a payment or security fix.
- [ ] `terraform plan` reviewed for `prod` with no unexpected destroy or replace.

## Deploy

1. Promote the same digest that passed stg. Never rebuild for prod.
2. Update `prod.tfvars` `api_image` to the new digest in a PR; apply only through the approved `infrastructure` environment (ADR-025). Do not apply from a laptop.
3. Watch for 15 min: ALB target 5xx, p95 latency, ECS deployment events, `observability` dashboard `kovil-prod`.

## Rollback

Fast path (under 5 min):

1. Set `api_image` back to the previous digest (the one in git history of `prod.tfvars`) and apply through the same approved path. Or, if the ECS circuit breaker tripped, it has already rolled back to the last healthy task set; verify with `aws ecs describe-services`.
2. Confirm the active task definition revision and image digest match the previous good release.

Database changes: schema migrations are forward-only and backward compatible (expand, then contract). Rolling back the image must not require a schema rollback. If it does, do not roll back the image; restore via `db-restore.md` only for data damage.

Mobile and web: roll back the client only through the store or CDN artifact, not by changing server contracts. Force-update is a last resort.

## After rollback

- Record the release, the digest, the symptom and the time in the incident note.
- Open a fix PR with a regression test. Do not redeploy the broken digest.
