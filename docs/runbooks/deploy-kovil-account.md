# Deploy KOVIL to the company AWS account

Target: **KOVIL** AWS account `088146583376` (never DODA's `007303174696`, which is deleted), region `ap-northeast-2`.
Stack: `infra/terraform/envs/kovil-prod`. Bootstrap: `infra/terraform/bootstrap` (`create_github_oidc_provider = false`: the account already has the GitHub OIDC provider).

Status: code-only. Nothing is created until the owner approves the cost table below and runs the go-live steps.
`terraform apply`, image pushes and deploys all need a manual dispatch plus the owner's approval in GitHub.

## Architecture (chosen)

```
client ──HTTPS──> Cloudflare (proxy, WAF, TLS) ──Tunnel (outbound from AWS)──> ECS Fargate task
                                                                                ├─ api         Spring Boot: HTTP + worker
                                                                                ├─ edge-tools  init: copies static busybox to a task volume, exits
                                                                                └─ cloudflared waits for app readiness, then joins the tunnel
                                                    task ──5432──> RDS PostgreSQL db.t4g.micro (private subnets)
                                                    task ──443───> SQS, S3 (gateway endpoint), Secrets Manager, Toss, SOLAPI ...
```

| Piece | Choice | Why |
|---|---|---|
| Compute | ONE ECS Fargate service, ARM64 (Graviton), 0.5 vCPU / 1 GB | ARM is the cheapest Fargate price. 0.5 vCPU is the smallest size that starts this Spring Boot image (40 scheduled jobs + HTTP) inside the health-check window; at 0.25 vCPU startup takes minutes and the CPU target keeps a second task running, which costs more than it saves. |
| Scaling | CPU target tracking 60%, min 1 / max 2 | Auto scaling with the lowest floor. Second task only while busy. |
| Worker | Runs **inside** the API task (`KOVIL_EVENTS_SQS_WORKER_ENABLED=true`) | The worker is the same image with `kovil.events.sqs.worker-enabled`. Every background job (outbox relay, payout/export/promo sweeps) claims rows with `FOR UPDATE SKIP LOCKED` plus a lease, so 1 or 2 copies are safe. Saves a second task, its public IP and its log key (~$13/mo). Split it out again (`application-worker.yml`) when queue volume needs it. |
| Ingress | Cloudflare Tunnel, no ALB (egress 7844 TCP/UDP to the Cloudflare edge) | The ALB was ~$34/mo (hour + LCU + 2 public IPv4) for one small service. The tunnel is free, needs no inbound port at all (task security group has **no** ingress rule), and Cloudflare already terminated TLS. `CF-Connecting-IP` still carries the client IP (Tomcat trusts it from localhost only). |
| Health | `cloudflared` health check probes app readiness every 15 s (300 s start period) | Without an ALB, ECS uses the container health check: a hung app gets its task replaced, a bad image trips the deployment circuit breaker (auto rollback). The connector joins the tunnel only after readiness answers (a shell loop, not an ECS dependency: Fargate caps dependency waits at 120 s, less than a cold JVM start), so a new task gets traffic only when ready. On scale-in/deploy it stops first and drains for 20 s, then the app shuts down gracefully. The cloudflared image is distroless, so it borrows a static busybox copied in by the `edge-tools` init container. |
| Network | Public subnets, public IPv4 per task (egress only), no NAT gateway | A NAT gateway is ~$43/mo before traffic. S3 goes through the free gateway endpoint. |
| DB | RDS PostgreSQL 17 `db.t4g.micro`, single-AZ, 20 GB gp3 (auto-grow to 50), 7-day backups, deletion protection | Smallest RDS. Single-AZ is the main availability trade-off (below). |
| Cache | None (`KOVIL_SCALE_VALKEY_ENABLED=false`) | App falls back to the DB; ElastiCache is ~$12+/mo. |
| Encryption | ONE customer-managed KMS key for logs, RDS, S3, SQS, secrets | $1/key/mo plus $1 per rotation for the first two rotations: 1 key instead of 7 saves $6/mo now, $18/mo from year 3. |
| Secrets | `kovil/prod/app` (one JSON), `kovil/prod/tunnel-token`, RDS-managed master secret | $0.40 each. Env var names unchanged from `envs/prod`. Provider keys (Toss, SOLAPI, ...) move to the developer console when that lands; the JSON keeps platform keys (JWT, data key). |
| Queues | SQS notify + seller with DLQs | Inside the free tier. |
| Budget | Stack budget `kovil-prod-monthly`, $45/mo ex-VAT, `Project=KOVIL`-tagged cost only, alert on actual or forecast > 100% | Tagged baseline is $40.55 (the table minus the untagged public IPv4). The account also runs unmanaged workloads, so the owner's account-wide budgets (`kovil-monthly-cost` $200, `kovil-hard-stop` $250) cover the total. |

## Account guardrails (owner-managed, not in terraform)

- `kovil-cost-guardrail` (IAM policy): denies EC2 outside t4g nano-medium / t3(a) micro-medium, NAT gateways, ASG max or
  desired > 2, RDS other than db.t4g.micro/small, Aurora, ElastiCache other than cache.t4g.micro, EKS, OpenSearch,
  Redshift, SageMaker, reservations, Marketplace and compute outside ap-northeast-2. **Every IAM role terraform creates**
  (GitHub plan/apply/deploy/build roles in bootstrap, ECS execution and task roles, backup role) uses it as
  `permissions_boundary` (variable `permissions_boundary_arn`, default the KOVIL ARN). The apply role may create or
  re-bound stack roles only with that boundary and may never delete a boundary.
- **Blocker:** a permissions boundary only grants what it Allows. The policy is deny-only today, so as a boundary it would
  leave every role powerless. Terraform refuses to plan until the policy carries an Allow statement (postcondition on
  `data.aws_iam_policy.boundary`). Owner: add `{"Sid":"AllowEverythingElse","Effect":"Allow","Action":"*","Resource":"*"}`
  to the guardrail (it protects itself from new versions, so do it as the admin identity that is not bound by it).
- `kovil-cost-hard-stop` is the spend freeze. It denies creating or starting EC2, ECS services and tasks, RDS,
  ElastiCache, ALB, Lambda, CloudFront, S3 buckets, EIPs and volumes. **The account is frozen**:
  - The policy is attached permanently to the owner's user `eric`.
  - Terraform attaches it permanently to the GitHub apply role `kovil-github-infra-apply` (`freeze_policy_arn`).
    Neither can create billable resources outside the go-live window below.
  - Budget `kovil-hard-stop` ($250/mo actual, role `kovil-budgets-action`) also attaches it automatically.

  After bootstrap, add the deploy role to that budget action (owner, admin identity, inside the window):

  ```sh
  aws budgets describe-budget-actions-for-budget --account-id 088146583376 --budget-name kovil-hard-stop \
    --query 'Actions[].[ActionId,Definition]'
  aws budgets update-budget-action --account-id 088146583376 --budget-name kovil-hard-stop --action-id <ActionId> \
    --definition '{"IamActionDefinition":{"PolicyArn":"arn:aws:iam::088146583376:policy/kovil-cost-hard-stop","Users":["eric"],"Roles":["kovil-github-deploy-prod"]}}'
  ```

  Keep every existing `Users` entry. Re-run the describe call to confirm.
- The deploy role `kovil-github-deploy-prod` has only what an image update of the existing service needs:
  - `ecs:DescribeServices` and `ecs:DescribeTaskDefinition`.
  - `ecs:RegisterTaskDefinition`. A new revision is not a billable resource.
  - `ecs:UpdateService` on `service/kovil-prod/kovil-prod-api` only.
  - `iam:PassRole` of the stack's task roles to ECS, and ECR read.

  It has no CreateService, RunTask, StopTask, DeleteService or tagging. The build role can only push to ECR.
- ECS: Fargate 0.25-0.5 vCPU (`api_cpu` 256 or 512) and at most 2 tasks (`api_max_count` <= 2), enforced by variable validation.
- Unmanaged workloads in the same account (EC2 `kovil-prod-ec2-app` t3.medium, RDS `kovil-prod-mysql` db.t4g.small,
  ElastiCache `wjf-prod-valkey`, VPC `wjf-prod-vpc`): no name overlap with this stack (RDS `kovil-prod`, VPC `kovil-prod`,
  KMS `alias/kovil-prod`, ECR `kovil-api`, budget `kovil-prod-monthly`). The apply role's RDS grant names the stack's exact
  identifiers (not `kovil-prod-*`), and explicit Denies cover those resources, their snapshots, every EC2 instance and
  anything inside `wjf-prod-vpc` (`bootstrap` variables `protected_resource_arns`, `protected_vpc_arns`). Stack-named
  roles created outside terraform cannot be widened (policy changes need the boundary, trust changes need the
  `stack=kovil-prod` tag). Recommended for the owner: put the same protected-resource Denies into `kovil-cost-guardrail`,
  so they hold even if this policy changes.

Rejected:
- Keep the ALB (previous draft): +$34/mo; only adds request-count scaling and ALB 5xx alarms, which this size does not need.
- Separate worker service: +$13/mo; no isolation benefit at this volume.
- EC2 t4g.small + ASG: about the same price as one Fargate task, plus OS patching and an IPv4 per host.
- App Runner: active vCPU-hour price is well above Fargate ARM, and no sidecars (the tunnel would need its own host).
- Lightsail containers: no auto scaling.
- Aurora Serverless v2: 0.5 ACU minimum (~$50/mo) is more than db.t4g.micro.
- Fargate Spot for the second task: ARM Spot capacity is not guaranteed in Seoul; savings < $5/mo.
- Full `envs/prod` (multi-AZ RDS, Valkey, CloudFront, NAT): roughly $350+/mo.

## Monthly cost (USD, Seoul list prices, excl. 10% Korean VAT)

Unit prices from the AWS Price List files for ap-northeast-2 (the data behind aws.amazon.com/<service>/pricing), read 2026-12-13.
730 hours per month.

| # | Line | Unit price (Seoul) | Quantity | USD/mo |
|---|---|---|---|---|
| 1 | Fargate ARM vCPU | $0.03725 / vCPU-h | 0.5 vCPU x 730 h | 13.60 |
| 2 | Fargate ARM memory | $0.00409 / GB-h | 1 GB x 730 h | 2.99 |
| 3 | Fargate ephemeral storage | $0.000127 / GB-h above 20 GB | 20 GB (included) | 0.00 |
| 4 | Public IPv4 (task, egress) | $0.005 / h | 1 x 730 h | 3.65 |
| 5 | RDS db.t4g.micro PostgreSQL, single-AZ | $0.025 / h | 730 h | 18.25 |
| 6 | RDS gp3 storage | $0.131 / GB-mo | 20 GB | 2.62 |
| 7 | RDS backups (7 days) | free up to DB size | <= 20 GB | 0.00 |
| 8 | RDS Performance Insights (7-day) | free tier | 1 | 0.00 |
| 9 | KMS customer key | $1 / key-mo (+$1 per rotation, first two) | 1 | 1.00 |
| 10 | Secrets Manager | $0.40 / secret-mo | 3 | 1.20 |
| 11 | CloudWatch Logs ingest | $0.76 / GB above 5 GB free | ~3 GB | 0.00 |
| 12 | CloudWatch Logs storage (30 days) | $0.0314 / GB-mo | ~3 GB | 0.09 |
| 13 | CloudWatch alarms (target tracking, 2) | $0.10 / alarm above 10 free | 2 | 0.00 |
| 14 | S3 media (Standard) | $0.025 / GB-mo | ~10 GB + requests | 0.35 |
| 15 | ECR image storage (30 images kept) | $0.10 / GB-mo | ~4.5 GB | 0.45 |
| 16 | SQS (notify, seller, DLQs) | $0.40 / M requests above 1 M free | < 1 M | 0.00 |
| 17 | Data transfer out to Cloudflare | $0.126 / GB above 100 GB free | < 100 GB | 0.00 |
| 18 | S3 gateway endpoint, VPC, subnets, SGs | free | | 0.00 |
| 19 | AWS Budgets | free | 1 | 0.00 |
| 20 | Cloudflare Free plan + Tunnel | free | | 0.00 |
| | **Always-on baseline** | | | **44.20** |
| | Baseline incl. 10% VAT | | | 48.62 |
| E | **Existing, not managed by this stack** (EC2 `kovil-prod-ec2-app` t3.medium, RDS `kovil-prod-mysql`, ElastiCache `wjf-prod-valkey`; owner's figure) | | | ~105 |
| | Account total at baseline (stack + existing) | | | ~149 (~164 incl. VAT) |

Scale-out: the second task adds lines 1+2+4 = **$0.0277/h** ($20.23/mo if it ran all month). Ceiling with 2 tasks all month: **$64.43** ex-VAT (account total ~$169, ~$186 incl. VAT: below the $250 hard stop).

Variable costs to watch: RDS t4g burst credits ($0.075/vCPU-h only if the DB stays above its 10% CPU baseline), logs above 5 GB/mo, egress above 100 GB/mo (media should go through Cloudflare cache), KMS rotation (+$1/mo in year 2, +$2 from year 3).

Previous draft for comparison (ALB + separate worker + 7 keys): ~$89/mo. This stack is about half.

Outside the AWS bill: Apple Developer Program $99/yr; Google Play developer account $25 one-time; Expo EAS free tier (paid plan only if builds exceed it); domain renewal.

## Availability trade-offs (owner accepts explicitly)

- RDS single-AZ: a DB host failure means point-in-time restore (RTO ~30-60 min). Multi-AZ adds $18.25/mo.
- One task at the floor: a task replacement (deploy, health failure) keeps serving because deploys start the new task first (min 100% / max 200%); an AZ outage stops the API until ECS places the task in the other AZ (minutes).
- Cloudflare is the only way in. If Cloudflare is down the API is down (same as before, the ALB also admitted only Cloudflare).
- No CloudWatch alarms beyond scaling and the budget. Add RDS CPU/storage and DLQ-depth alarms before public launch if wanted (~$0.10 each above the free 10).

## Go-live checklist

The agent makes no AWS calls that change anything. Every step below is the owner's, with the owner present.

### Company / owner must do before go-live

In every console that has an account or organization switcher (AWS, Apple, Google Play, Expo, Cloudflare), **select KOVIL, not DODA**, before creating or changing anything.

1. AWS account `088146583376` (KOVIL): root MFA, admin user `eric` (the one-time bootstrap identity), and a billing alert email (company mailbox).
2. Add the unconditional Allow statement to `kovil-cost-guardrail` (Account guardrails, above). Terraform will not plan until then.
3. Billing console > Cost allocation tags: activate `Project`. The stack budget filters on `Project=KOVIL`, and activation can take up to 24 h.
4. Cloudflare (KOVIL account):
   - Confirm the domain zone, and give the zone id and account id.
   - Create an API token scoped to that account with **Account > Cloudflare Tunnel: Edit** and **Zone > DNS: Edit** for the zone.
5. Provide the third-party credentials through the secret store or developer console, never in chat: Toss (needs the signed Toss Payments contract), SOLAPI, Turnstile, Delivery Tracker, juso, and the Expo access token.
6. GitHub repo variables and secrets. Nothing account-specific is committed.
   - Variables: `AWS_ACCOUNT_ID=088146583376`, `AWS_REGION=ap-northeast-2`, `TFSTATE_BUCKET=kovil-tfstate-088146583376`,
     `ECS_CLUSTER_KOVIL=kovil-prod`, `ECR_REPOSITORY=kovil-api`, `KOVIL_API_BASE_URL=https://api.<domain>`, `TURNSTILE_SITE_KEY`.
   - Secrets: `CLOUDFLARE_API_TOKEN`, and `KOVIL_PROD_LOCAL_TFVARS` with `domain_name`, `cloudflare_account_id`,
     `cloudflare_zone_id` and `alert_emails`.
   - The role ARNs come from bootstrap (window step 4).
   - Leave `KOVIL_DEPLOY_ENABLED` unset.
   - Replace or delete the DODA-era values still in the repo settings (`docs/store/company-account-blockers.md`).
7. GitHub environments `infrastructure` and `production`, each with the owner as required reviewer.
8. Store accounts and the Expo transfer: see `docs/store/company-account-blockers.md`.

### Go-live window (owner present, in this order)

1. **Cost approval in chat.** The agent posts the filled-in template below, and the owner replies "approved" to that exact list. Nothing else counts as approval. A changed list needs a new approval.
2. **Unfreeze:** `aws iam detach-user-policy --user-name eric --policy-arn arn:aws:iam::088146583376:policy/kovil-cost-hard-stop`
   (profile `kovil`). The guardrail stays attached and bounds every role.
3. **Bootstrap** as `eric`: `scripts/deploy-first-time.sh` (review the plan and answer `y`; it also sets the role repo vars). It creates:
   - the tfstate bucket;
   - the plan, apply, deploy and build roles, all with the guardrail boundary, and the apply role with the freeze policy;
   - the ECR repository `kovil-api`.

   The GitHub OIDC provider already exists.
4. Set the repo vars `AWS_PLAN_ROLE_ARN`, `AWS_APPLY_ROLE_ARN`, `AWS_DEPLOY_ROLE_ARN` and `AWS_BUILD_ROLE_ARN` from the bootstrap outputs. Add the deploy role to the `kovil-hard-stop` budget action (Account guardrails, above).
5. **Image:** Actions > `build` > Run workflow on `main` (ECR push only). Note the digest from the step summary.
6. **Stack** as `eric`, locally (the GitHub apply role is frozen):

   ```sh
   cd infra/terraform/envs/kovil-prod
   terraform init -backend-config=bucket=kovil-tfstate-088146583376
   terraform plan -var-file=kovil-prod.tfvars -var-file=kovil-prod.local.tfvars \
     -var aws_account_id=088146583376 -var api_image=sha256:<digest> -out=tfplan
   terraform apply tfplan
   ```

   Before `apply`, check the plan's resource list against the approved template, line by line.
7. Fill Secrets Manager `kovil/prod/app` (the keys are listed in `envs/kovil-prod/secrets.tf`). Set `app_secrets_ready = true` in the local tfvars and in `KOVIL_PROD_LOCAL_TFVARS`, then plan and apply again. This registers the revision that reads the keys.
8. **Re-freeze immediately:** `aws iam attach-user-policy --user-name eric --policy-arn arn:aws:iam::088146583376:policy/kovil-cost-hard-stop`.
   Confirm with `aws iam list-attached-user-policies --user-name eric`.
9. **Deploy.** This is allowed while frozen, because it only updates the existing service. Set `KOVIL_DEPLOY_ENABLED=true`, then Actions > `deploy-kovil-account` > Run workflow with the digest, and approve on `production`. The workflow:
   - verifies the cosign signature and SBOM;
   - checks that ci and codeql passed on that commit;
   - rolls the service (circuit breaker);
   - smoke-tests `https://api.<domain>/actuator/health/readiness` and `/v1/categories`, rolling back on failure.
10. Point the web apps' `KOVIL_API_BASE_URL` at `https://api.<domain>`, and check that the budget email arrives.
11. Mobile store builds are a separate approval (`docs/store/`).

Any later infrastructure change (new resource, size change, scaling limit) repeats steps 1, 2, 6 and 8. The `infra-apply` workflow can still apply changes the freeze allows (IAM, log retention, alarms), but nothing billable.

### Cost-approval template (posted in chat at window step 1)

```text
KOVIL go-live cost approval: AWS account 088146583376 (KOVIL), ap-northeast-2, prices excl. 10% VAT, 730 h/month
Plan: commit <sha>, image sha256:<digest>

New resources (terraform envs/kovil-prod + bootstrap)       USD/month
 1 ECS Fargate ARM task kovil-prod-api, 0.5 vCPU / 1 GB         16.59
 2 Public IPv4 for that task (egress only)                       3.65
 3 RDS PostgreSQL kovil-prod, db.t4g.micro, single-AZ           18.25
 4 RDS gp3 storage 20 GB (+7-day backups, free up to 20 GB)      2.62
 5 KMS key alias/kovil-prod                                      1.00
 6 Secrets Manager: app, tunnel-token, RDS master (3)            1.20
 7 CloudWatch Logs (~3 GB ingest free, 30-day storage)           0.09
 8 S3 media bucket (~10 GB)                                      0.35
 9 ECR kovil-api (30 images kept)                                0.45
10 SQS notify + seller + DLQs, VPC, subnets, SGs, S3 endpoint,
   IAM roles, budget, Cloudflare tunnel + DNS                    0.00
   Baseline                                                     44.20  (48.62 incl. VAT)
   Scale-out: 2nd task (lines 1+2) only while CPU > 60 %       +20.23 max (ceiling 64.43)

Existing, not changed (owner's figure)                         ~105
   EC2 kovil-prod-ec2-app, RDS kovil-prod-mysql, ElastiCache wjf-prod-valkey
Account total at baseline                                     ~149  (~164 incl. VAT)

Budgets: kovil-prod-monthly $45 (tagged stack cost), kovil-monthly-cost $200, kovil-hard-stop $250 (freeze)
Limits: Fargate 0.25-0.5 vCPU, max 2 tasks, db.t4g.micro/small, no NAT, no ALB
Reply "approved" to unfreeze, apply and re-freeze.
```

Terraform changes to the task definition (env vars, sidecar images, memory) register a new revision but do not roll the service (`ignore_changes`); the next `deploy-kovil-account` run starts from the newest revision of the family and swaps only the `api` image, so it ships them.

Rollback: re-run `deploy-kovil-account` with the previous digest (`deploy-rollback.md`). DB restore: `db-restore.md`.
