# Deploy KOVIL to the company AWS account

Target: account `088146583376`, region `ap-northeast-2`. Stack: `infra/terraform/envs/kovil-prod`. Bootstrap: `infra/terraform/bootstrap` (`create_github_oidc_provider = true`).

Status: code-only. Nothing is created until the owner approves the cost list below and runs the go-live steps.

## Architecture (chosen)

| Piece | Choice | Why |
|---|---|---|
| Compute | ECS Fargate, ARM64 (Graviton) | No servers to patch; ARM is the cheaper Fargate price. Image is already built for ARM64 (`ecs-service` module). |
| API | 0.5 vCPU / 1 GB, min 1 / max 2, CPU target 60% | Smallest size that starts the Spring Boot image with headroom. |
| Worker | 0.25 vCPU / 0.5 GB, min 1 / max 2, scales on notify queue depth | Outbox relay and jobs need the `worker` profile; it is a separate process in this codebase. |
| Network | Public subnets, public IPv4 per task, no NAT gateway | A single NAT gateway costs ~$33-43/mo before traffic. Task security groups allow inbound only from the ALB (API) and nothing (worker). |
| Edge | Cloudflare proxy -> ALB, Cloudflare-only ingress + origin-secret header | Same as today; Cloudflare free plan. |
| Load balancer | One internet-facing ALB | Needed for request-level health and CPU target tracking. |
| DB | RDS PostgreSQL `db.t4g.micro`, single-AZ, 20 GB gp3, 7-day backups, deletion protection | Smallest RDS. Single-AZ is the main availability trade-off (see below). |
| Cache | None (`KOVIL_SCALE_VALKEY_ENABLED=false`) | The app falls back to the DB; ElastiCache costs ~$12+/mo. |
| Secrets | One Secrets Manager JSON secret `kovil/prod/app` + RDS managed secret | ~$0.80/mo instead of ~$6 for 17 secrets. Env var names unchanged. |
| Queues | SQS notify + seller with DLQs | Free tier covers current volume. |

Rejected: EC2 ASG with t4g.small (no load balancer means no scale-out and an Elastic IP per host); App Runner (no scale-to-zero, similar cost); Lightsail containers (no auto scaling); Aurora Serverless v2 (0.5 ACU minimum costs more than db.t4g.micro); full `envs/prod` (multi-AZ RDS, Valkey, CloudFront, 2 NAT gateways: roughly $350+/mo).

Possible further savings (not done): drop the ALB and run `cloudflared` as a sidecar with Cloudflare Tunnel (~-$25/mo, loses ALB request-based scaling); Fargate Spot for the worker (~-$5/mo, interruptible).

## Monthly cost estimate (USD, always-on baseline = 1 API task + 1 worker task)

Estimates from approximate Seoul list prices, not a quote. Re-check each line in the AWS Pricing Calculator (region ap-northeast-2) before approval. Taxes excluded.

| Line | Basis | USD/mo |
|---|---|---|
| Fargate API, 0.5 vCPU + 1 GB, ARM64 | 730 h | ~18 |
| Fargate worker, 0.25 vCPU + 0.5 GB, ARM64 | 730 h | ~9 |
| Public IPv4, 2 tasks | $0.005/h each | ~7 |
| ALB (fixed hour + minimum LCU) | 730 h | ~25 |
| RDS db.t4g.micro PostgreSQL, single-AZ | 730 h | ~15 |
| RDS storage 20 GB gp3 | | ~3 |
| RDS automated backups (7 days, within DB size) | | 0 |
| KMS customer keys (secrets, logs, RDS, media, 2 SQS) | $1 each, 6 keys | ~6 |
| Secrets Manager (app JSON + RDS managed) | $0.40 each | ~1 |
| CloudWatch Logs (~3-5 GB/mo ingest, 14-day retention) | | ~4 |
| SQS (notify, seller, DLQs) | within free tier | ~0-1 |
| S3 media (low volume) | | ~1 |
| ECR image storage (~5 GB) | | ~1 |
| Data transfer out (first 100 GB free) | | ~0-3 |
| Budgets (1 budget, first 2 free) | | 0 |
| Cloudflare free plan | | 0 |
| **Baseline total** | | **~90 (range 80-100)** |

Scale-out cost, per extra task while running: API +~22 (Fargate + IP), worker +~13. Worst case (2 API + 2 worker, sustained): ~125.

Outside AWS (not in the AWS bill): Apple Developer Program $99/yr; Google Play developer account $25 one-time; Expo EAS plan if builds exceed the free tier.

**Budget note:** the earlier $50/mo budget in memory is below this baseline. Set `monthly_budget_usd` to 120 (the default in `envs/kovil-prod/variables.tf`) or the alert fires every month. Owner must confirm the number.

## Availability trade-offs (owner should accept explicitly)

- RDS is single-AZ: a DB host failure means restore from backup (RTO ~30-60 min). Multi-AZ adds ~$15/mo.
- Fargate tasks run in one or two AZs of the public subnets; an AZ outage can drop the API to the surviving AZ.
- No alarms module beyond the budget alert in this env. Add CloudWatch alarms (ALB 5xx, RDS CPU, DLQ depth) before public launch.

## Go-live checklist

### Owner / company must do (no AWS calls by the agent)

1. Confirm the baseline cost (~$90/mo) and budget threshold, in writing.
2. Create or confirm the company AWS account `088146583376` root/IAM admin. Enable MFA. Keep `wjf-cli` and other unrelated IAM users as they are; KOVIL resources are all `kovil-*` prefixed.
3. Confirm the domain (`kovilstyle.com` in Cloudflare) and Cloudflare zone id. Confirm Cloudflare plan (free is enough).
4. Apple: company Apple Developer account; transfer or re-create the app record for bundle id `com.kovilstyle.app`. Note DODA's team still holds it.
5. Google: company Play Console account; app record for the same package.
6. Expo: transfer or create the EAS project under the company account (currently `@ericwijesinghe/kovil`).
7. Provide the third-party secrets (Toss, SOLAPI, Turnstile, Delivery Tracker, juso, Expo, Bedrock config) to the owner's secret entry, not to chat.
8. Approve the cost list above in writing. Nothing is created before this.

### One click after approval (repo owner runs these)

1. Repo settings (GitHub variables and secrets; none of these are committed): `AWS_ACCOUNT_ID=088146583376`, `AWS_REGION=ap-northeast-2`, `TFSTATE_BUCKET=kovil-tfstate-088146583376`, `AWS_PLAN_ROLE_ARN`, `AWS_APPLY_ROLE_ARN`, `AWS_DEPLOY_ROLE_ARN` and `AWS_BUILD_ROLE_ARN` (bootstrap outputs; build needs the last one to push to ECR instead of GHCR), `ECS_CLUSTER_KOVIL` (`ecs_cluster` output), `ECR_REPOSITORY=kovil-api`, `KOVIL_API_BASE_URL=https://api.<domain>`, `TURNSTILE_SITE_KEY`. Secret `KOVIL_PROD_LOCAL_TFVARS` holds the real `domain_name`, `cloudflare_zone_id`, `alert_emails`, `monthly_budget_usd`. Leave `AWS_APPLY_ON_PUSH` and `KOVIL_DEPLOY_ENABLED` unset until step 4 and step 6.
2. Create the GitHub environments `infrastructure` and `production` with required reviewers (the owner).
3. Run bootstrap once with admin credentials for the company account: `scripts/deploy-first-time.sh` (bootstrap stack: tfstate bucket `kovil-tfstate-088146583376`, GitHub OIDC provider, plan/apply/deploy roles, ECR `kovil-api`). Copy its outputs into the repo variables in step 1.
4. Run `infra-apply` for `kovil-prod` by manual dispatch only (approval on `infrastructure`). Do not rely on the push-to-main trigger for this env. Expect ~30 resources to create, then the ECS services start only after step 5.
5. Fill the Secrets Manager JSON `kovil/prod/app` with the keys listed in `envs/kovil-prod/secrets.tf`. Then set `app_secrets_ready = true` in the local tfvars and re-run `infra-apply`.
6. Run `deploy-kovil-account` (added in the deploy PR; manual dispatch, approval on `production`). It pushes the image, runs DB migrations, then rolls the API and worker services.
7. Smoke test: `https://api.<domain>/actuator/health/readiness` returns 200. Check CloudWatch logs and the budget email.
8. Mobile: run the EAS production build and submit (see `docs/store/`). This is a separate approval.

Rollback: `deploy-rollback.md`. DB restore: `db-restore.md`.
