# First production deploy (KOVIL)

> **Superseded (2026-12-13).** This page describes the DODA-era `envs/prod` stack in the deleted DODA account.
> Go-live now targets the KOVIL company account only: follow `docs/runbooks/deploy-kovil-account.md`
> (`envs/kovil-prod`: frozen account, owner-present go-live window with itemised cost approval, then the manual
> `deploy-kovil-account` workflow). Kept for history.

Scope: production only, one AWS account (DODA-provided, ADR-046), domain `api.kovilstyle.com` (Cloudflare, ACM). Prod deploys and prod infra applies are automatic on `main` with guards (ADR-064); the first apply is run by the owner.

## Decisions for this deploy

| Topic | Choice | Why | Deviation |
|---|---|---|---|
| Account | `007303174696`, ap-northeast-2, shared with another project | Owner-provided facilities (ADR-046). The account id stays in the state bucket name `kovil-tfstate-007303174696` by owner decision, and in no other tracked file | ADR-023 multi-account deferred |
| Naming and tags | `kovil-*`, `kovil/prod/*`, tag `Project=KOVIL` on every resource | Separates KOVIL from the other project | none |
| VPC CIDRs | prod `10.20.0.0/16`, stg `10.30.0.0/16`, uat `10.60.0.0/16`, dev `10.10.0.0/16` | Checked against all VPCs in the account (`10.40/16`, `10.50/16`, `172.31/16`). No overlap | docs/04-platform.md 12.3 lists other ranges |
| Edge, no domain | CloudFront default `*.cloudfront.net` (HTTPS to clients) with a **VPC origin** to an **internal** ALB in private subnets. The ALB accepts the VPC CIDR and requires `X-Origin-Secret` | No internet hop to the origin. ACM cannot issue a publicly trusted cert for an ALB DNS name, so the leg inside the VPC stays HTTP until a domain exists | ADR-021 Cloudflare edge deferred |
| Edge, domain later | Set `domain_name`, `certificate_arn`, `cloudflare_zone_id`. ALB becomes internet-facing with a Cloudflare-only ingress; the cert makes the origin HTTPS | Same stack, no rebuild | none |
| Tasks | Fargate ARM64 in **private** subnets, no public IPs. Egress via one NAT gateway. S3 via gateway endpoint | No public IPs on tasks, so no ADR-020 amendment for tasks | ADR-020 says one NAT per AZ in prod; one NAT chosen (cost, see below) |
| Data | RDS PostgreSQL 17 `db.t4g.small` Multi-AZ, 100 GB gp3, PITR 35 d, deletion protection; AWS Backup daily, 35 d | Owner sizing; PITR per ADR-040 | ADR-045 table said `db.t4g.medium` |
| Cache | ElastiCache Valkey `cache.t4g.micro`, 1 node, TLS and at-rest encryption | Owner request. App does not reference a cache yet, so it is idle cost | none |
| Workers | ECS service `kovil-prod-worker` (outbox relay, SQS consumer), 1 task, same image, profile `worker,prod` | deploy-notes.md | none |
| Queues | `kovil-prod-notify-events` + DLQ `kovil-prod-notify-events-dlq`, `maxReceiveCount=6` | The code defines one SQS consumer, `notify` (`NotifyEventWiring`), and `EventExternalizer` fails startup without its queue. No other consumer, queue or property exists in `application*.yml` or `shared/events`. The other queues in docs/04-platform.md 12.7 have no code and are not created | docs 12.7 lists 9 queues; only 1 is in code |
| Budget | AWS Budgets `kovil-prod-monthly`, $650, filtered on `Project=KOVIL`, email at 50/80/100 % (actual) | ADR-045 with owner limit | account-wide billing alarms removed |
| Secrets | Empty containers at first; injected into ECS only when `app_secrets_ready = true` | A secret with no value stops the task from starting | none |

## Owner prerequisites

1. Sign in: `aws login` (profile `kovil`). Confirm the account id prints as `007303174696`.
2. Billing console > Cost allocation tags > activate **Project** (takes up to 24 h to show). Until then the budget reads $0.
3. Confirm the SNS and budget email subscriptions when they arrive.
4. Vendor accounts (owner gates, not code): Toss (test keys now, live later), SOLAPI (sender number, API key), Expo access token, juso confirm key, Turnstile (only with a domain or when enabled), Kakao AlimTalk templates.
5. A GitHub account with admin on this repo. The script sets variables and environments with `gh`. No reviewers are required on the `infrastructure` or `production` environments (ADR-064).

## Run order

Run from the repo root in Git Bash. Replace the placeholders.

```bash
aws login --profile kovil
export AWS_PROFILE=kovil
export KOVIL_AWS_ACCOUNT_ID=007303174696

# 1. identity check, bootstrap apply (prompt), GitHub vars and environments. Stops at the prod.local.tfvars step (expected).
scripts/deploy-first-time.sh --repo <owner>/<repo>

# 2. merge the PR to main. build.yml pushes kovil-api by sha tag. Get the digest:
aws ecr describe-images --repository-name kovil-api \
  --query 'sort_by(imageDetails,&imagePushedAt)[-1].imageDigest' --output text

# 3. create infra/terraform/envs/prod/prod.local.tfvars (gitignored):
#    alert_emails = ["owner@example.com"]
#    api_image    = "<account>.dkr.ecr.ap-northeast-2.amazonaws.com/kovil-api@sha256:<digest>"
#    (domain only:) domain_name = "example.com", certificate_arn = "arn:aws:acm:...", cloudflare_zone_id = "..."

# 4. prod plan and summary. Nothing is applied.
scripts/deploy-first-time.sh --repo <owner>/<repo>

# 5. apply the saved plan. From here on, infra-apply.yml auto-applies prod on main (ADR-064); no manual step.
scripts/deploy-first-time.sh --repo <owner>/<repo> --apply
```

Then fill the secrets (next section), set `app_secrets_ready = true` in `prod.local.tfvars`, and run steps 4 and 5 again. Tasks start only after that.

Smoke test: `curl -sS "$(terraform -chdir infra/terraform/envs/prod output -raw api_public_url)/actuator/health/readiness"` should return `UP` once tasks are healthy. Ops checks: [06-operations.md](06-operations.md).

Release path (ADR-064 superseded 2026-12-13): push to `main` runs ci and codeql, and build.yml builds, signs and attests the image. Nothing deploys automatically: `deploy-kovil-account.yml` (manual dispatch, owner approval) checks ci and codeql on that commit and rolls it out with the circuit breaker and a readiness plus catalog smoke test. Rollback to an older digest: run `deploy-kovil-account.yml` with that digest.

Prod `terraform.tfvars` for CI: the repo secret `PROD_LOCAL_TFVARS` holds the content of `prod.local.tfvars`. Update it when owner values change (`gh secret set PROD_LOCAL_TFVARS < prod.local.tfvars`).

## Secrets

Terraform creates these as empty containers in KMS key `kovil-prod-secrets`. The owner puts the values. Values never go into git, chat, or CI logs. Use `read -rs` or a password manager, not inline shell history.

| Secret (`kovil/prod/...`) | App env var | Source | How to fill |
|---|---|---|---|
| `toss-secret-key` | `KOVIL_TOSS_SECRET_KEY` | Toss developer console | test key first, live key at go-live (owner gate) |
| `toss-webhook-secret` | `KOVIL_TOSS_WEBHOOK_SECRET` | Toss webhook settings | copy |
| `toss-payout-secret-key` | `KOVIL_TOSS_PAYOUT_SECRET_KEY` | Toss payout (지급대행) | copy |
| `toss-payout-security-key` | `KOVIL_TOSS_PAYOUT_SECURITY_KEY` | Toss payout | copy, 64 hex |
| `solapi-api-key` | `SOLAPI_API_KEY` (confirm name) | SOLAPI console | copy |
| `solapi-api-secret` | `SOLAPI_API_SECRET` (confirm name) | SOLAPI console | copy |
| `turnstile-secret-key` | `TURNSTILE_SECRET_KEY` | Cloudflare Turnstile | copy (needs a site key; domain mode) |
| `jwt-jwk` | `KOVIL_JWT_JWK` | generated, JWK JSON private key | generate with the backend key tool; store the JSON |
| `data-key` | `KOVIL_DATA_KEY` | generated (ADR-039) | `openssl rand -hex 32`. **Keep a second copy offline. Losing it makes encrypted PII unreadable.** |
| `blind-index-key` | `KOVIL_BLIND_INDEX_KEY` | generated (ADR-039) | `openssl rand -hex 32`. Keep a second copy offline |
| `juso-confm-key` | `JUSO_CONFM_KEY` | juso (도로명주소) | copy |
| `web-revalidate-secret` | `KOVIL_WEB_REVALIDATE_SECRET` | generated | `openssl rand -hex 32`; same value in the web app |
| `expo-access-token` | `EXPO_ACCESS_TOKEN` (confirm name) | Expo | copy |
| `bedrock-config` | `KOVIL_AI_BEDROCK_CONFIG` (confirm format) | AWS Bedrock settings | JSON for the AI module |

Fill a generated value, for example the data key:

```bash
aws secretsmanager put-secret-value --secret-id kovil/prod/data-key --secret-string "$(openssl rand -hex 32)"
```

Fill a vendor value without putting it in shell history: copy it, then run `read -rs V; aws secretsmanager put-secret-value --secret-id kovil/prod/<name> --secret-string "$V"; unset V` and paste.

The DB password is not in this list. ECS reads it from the RDS-managed secret (`master_user_secret`). The origin secret (`kovil/prod/origin-secret`) is created by Terraform.

### data-key escrow (required)

`data-key` (`KOVIL_DATA_KEY`) encrypts phone, email, address and bank data (ADR-039). If it is lost, that data cannot be decrypted, and no backup restores it. Escrow it before the first real customer.

1. Generate once, on the owner's machine: `openssl rand -hex 32`. Put the value into Secrets Manager (above).
2. Copy the same value into the owner's password manager, as a secure note titled `KOVIL prod data-key (AWS kovil/prod/data-key)`, with the creation date.
3. Make a sealed offline copy: write the value on paper or a single file, put it in a sealed envelope or an encrypted USB kept off-site. Record the envelope location in the password manager. Do not email, chat or commit it.
4. Also escrow `blind-index-key`, the same way. Losing it breaks lookups.
5. Test the escrow once: read the value back from the password manager and compare its SHA-256 with the Secrets Manager value (`aws secretsmanager get-secret-value ... | sha256sum`). Do not print it.
6. Rotation is not supported: changing the key requires re-encrypting all PII columns. Any change is an ADR.

## Cost estimate (ap-northeast-2, list price, est.)

Estimate only. Check with the AWS Pricing Calculator before the budget is relied on.

| Item | $/mo |
|---|---|
| Fargate ARM64 (private subnets): API 2 x (1 vCPU, 2 GB), worker 1 x (0.5 vCPU, 1 GB) | ~80 |
| NAT gateway, 1 (AZ a), with ~20 GB/mo processed | ~35 |
| Public IPv4 for the NAT gateway only (tasks and ALB are private) | ~4 |
| ALB, internal, 1 LB, low LCU | ~22 |
| RDS PostgreSQL 17 `db.t4g.small` Multi-AZ, 100 GB gp3 x2, PI free tier | ~100 |
| AWS Backup, RDS daily 35 d (warm) | ~10 |
| ElastiCache Valkey `cache.t4g.micro` | ~12 |
| CloudFront (free tier covers launch traffic) + VPC origin | 0-5 |
| KMS customer keys (~8 x $1) | ~8 |
| Secrets Manager (~15 x $0.40) | ~6 |
| CloudWatch logs, alarms, dashboard | ~9 |
| S3 media, SQS, SNS, ECR, data transfer | ~8 |
| **Total, no domain** | **~300 (range 280-340)** |
| Cloudflare Pro, domain mode (ALB then public: +2 IPv4, ~$7) | +~32 |

Interface-endpoint alternative, computed and rejected: ECR API, ECR DKR, Secrets Manager, CloudWatch Logs, SQS and KMS, each $0.01/h per AZ across 2 AZs, is about $88/mo. It does not remove the NAT need, because Toss, SOLAPI, Expo, juso and Turnstile are internet APIs. Total would be about $120/mo or more, so one NAT gateway is cheaper. Cheaper still is a self-managed NAT instance (fck-nat, about $5/mo), rejected for prod because it needs patching and has no managed failover.

Budget thresholds at $650: 50 % = $325, 80 % = $520, 100 % = $650. The baseline is below the 50 % alert ($325). The tag filter keeps the other project's costs out of this number. ADR-045's $500 target is met.

## Account-wide permissions still open (risk)

The apply role is scoped by name or by tag where AWS supports it. Still account-wide:

- CloudFront and AWS Backup actions (no name-based ARN before create).
- `kms:CreateKey` only needs the `Project` request tag, so a key can be created but not changed unless tagged `KOVIL`.
- EC2 create calls are region-locked only.
- CloudWatch alarms and dashboards are scoped by name pattern across regions.

Review these when the stack moves to its own account.

## Known risks and gaps

1. **VPC-origin leg is HTTP** until a domain gives the ALB a publicly trusted cert. The hop is inside the VPC, and the ALB rejects requests without `X-Origin-Secret`.
2. **Single NAT gateway (AZ a)**: if that AZ fails, task egress to vendors fails. Accepted for launch. Adding a second NAT costs about $35/mo more.
3. **Migrations**: the app config has no Flyway setting in `application*.yml`. Confirm migrations run at startup, or set `RUN_MIGRATIONS_PROD=true` in GitHub variables before the first release.
4. **DB connection** uses `sslmode=verify-full` with `/etc/ssl/certs/rds-global-bundle.pem`. The image must include that bundle. Not checked here.
5. **App env names not verified**: `SOLAPI_API_KEY`, `SOLAPI_API_SECRET`, `EXPO_ACCESS_TOKEN`, `KOVIL_AI_BEDROCK_CONFIG`, `JUSO_BASE_URL`, and the juso URL. Confirm against the backend before filling.
6. **Secrets before ready**: with `app_secrets_ready = false`, the app starts without its keys and fails its readiness checks. Expected until the owner fills them.
7. **Master DB user**: the app connects as the RDS master user `kovil`. Create a least-privilege app role after first deploy.
8. **Terraform state** for bootstrap is local (`bootstrap/terraform.tfstate`). Back it up encrypted. Losing it orphans the OIDC roles and the ECR repo.
9. **Deletion protection** on the ALB and RDS blocks `terraform destroy` on purpose. Turn it off in a reviewed change first.
10. **Object Lock** (doc 12.5) is not enabled on media (needs bucket creation with it).
11. **No WAF** in the no-domain mode. Rate limits and bot control are in Cloudflare only (domain mode).
12. **Region loss**: RPO up to 24 h for a region loss (ADR-040). No cross-region copy until a 국외이전 disclosure exists.
13. **Other project**: shares quotas, IAM admins, and the account's billing. A DODA admin can change KOVIL resources.
14. The repo tracks the account id in the state bucket name (`kovil-tfstate-007303174696`), as the owner asked. Other files use the id from sts.

## Moving KOVIL to its own AWS account

Goal: a dedicated member account under DODA's AWS Organization. Terraform state does not move between accounts (ARNs change). The move is a fresh stack plus data copy.

1. **Create the member account** (DODA admin, Organizations). Keep the account id out of the repo except in the bucket name. Attach the SCPs in ADR-023 when the account exists.
2. **Bootstrap the new account** with the same script: `KOVIL_AWS_ACCOUNT_ID=<new id> scripts/deploy-first-time.sh --repo ...`. It creates a new state bucket, roles and ECR. Use `--profile` for the new account.
3. **Plan the new stack** with the same `prod.tfvars`. Keep the VPC CIDR if it does not overlap the new account's VPCs; it is a new VPC either way.
4. **Database**:
   - Share the source CMK to the new account (key policy: `kms:Decrypt`, `kms:CreateGrant`, `kms:DescribeKey` for the new account root). Quick route: make a snapshot, then `aws rds modify-db-snapshot-attribute --attribute-name restore --values-to-add <new-account-id>`.
   - In the new account, `aws rds copy-db-snapshot --source-db-snapshot-identifier <share ARN> --kms-key-id <new CMK>`. Copying re-encrypts with the new key.
   - Restore into the new stack's DB. Or, for a small DB, `pg_dump` over TLS and restore.
   - Verify row counts and checksums on `order`, `ledger_entry`, and `payment` (ADR-040).
5. **Media (S3)**: create a cross-account replication role or use `aws s3 sync` with a scoped role. The destination uses the new CMK (replication re-encrypts with the destination key).
6. **Secrets**: re-enter every `kovil/prod/*` value in the new account. **`data-key` and `blind-index-key` must keep their current values** or existing encrypted PII cannot be read. Transfer them through the owner's password manager, not chat.
7. **Images**: copy the digest, not a rebuild. Use `crane copy <src>@sha256:<d> <dst>` so the digest is unchanged. Then point `api_image` at it.
8. **Cutover**: freeze writes, final DB copy, switch the public endpoint (CloudFront origin or the Cloudflare CNAME, TTL <= 300 s, ADR-021), verify `readiness`, and keep the old stack read-only for the retention window.
9. **Retire the old resources** in the shared account, only after the window. Find them by tag, not by name:
   `aws resourcegroupstaggingapi get-resources --tag-filters Key=Project,Values=KOVIL`. Disable deletion protection in a reviewed change, take a final RDS snapshot, then destroy. Do not touch resources without the tag.
10. Update ADR-046 status to "superseded in part" and record the new account in the decisions log.
