# Staging (stg) testing

Status: infra and web workflows are in PR #707 and the web-deploy-stg branch. Not live until the PR is merged and `infra-apply` runs for `stg`. Update this line when live.

## URLs

| App | URL | Notes |
|---|---|---|
| API | https://stg-api.kovilstyle.com | Health: `/actuator/health` (must return 200) |
| Customer app (PWA) | https://stg-app.kovilstyle.com | Customer build |
| Seller | https://stg-seller.kovilstyle.com | Same customer build; seller routes live in it (`apps/customer/app/(seller)`). `apps/seller` is not on main yet |
| Admin console | https://stg-console.kovilstyle.com | `apps/console` |

## Sign in

- Email OTP. The OTP goes to the test address, so the owner's inbox receives it.
- Test accounts (customer, seller, admin/owner, finance) are listed in the test-account sheet kept by the owner. Ask the owner for it. Do not paste credentials into chat, tickets or the repo.

## What is fake

- Money: no real money moves. Payouts use the mock payout provider (`kovil.payout.provider` defaults to `mock` on stg).
- Payments: stg has no real Toss secret key injected. A real card or Toss charge will not complete. Treat checkout as unverified until a Toss test key is added.
- Courier: the mock carrier adapter. A tracking number ending in `D` reports DELIVERED; any other number stays IN_TRANSIT.
- Identity keys (`kovil/stg/*` in Secrets Manager) are generated for staging only. Turnstile uses Cloudflare's always-pass test secret.
- Data: stg is for testing. Do not enter real customer data or real bank accounts.

## Infra (for ops)

- Account 007303174696, region ap-northeast-2. Everything is named `kovil-stg-*` and tagged `Project=KOVIL`, `env=stg`.
- One Fargate task (0.5 vCPU, 1 GB) in public subnets with public IPs, no NAT gateway. RDS `db.t4g.micro`, single AZ, 20 GB, 7-day backups.
- Budget alert at $75/month (`kovil-stg-monthly`) and alarms to the owner's alert address.
- Apply: `infra-apply` workflow, `env=stg` (manual dispatch). Values come from the `STG_LOCAL_TFVARS` secret.
