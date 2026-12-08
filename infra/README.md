# infra

`terraform/`: modules (`modules/`), one-time account bootstrap (`bootstrap/`: state bucket, GitHub OIDC roles, ECR), and per-environment stacks (`envs/{dev,stg,uat,prod}`).

First production deploy: [docs/DEPLOY.md](../docs/DEPLOY.md), driven by `scripts/deploy-first-time.sh`. Prod apply runs only with `--apply` by the owner. CI plans on PRs and applies only through the `infrastructure` environment.

Check without AWS credentials:
`terraform fmt -check -recursive` and, per stack, `terraform init -backend=false && terraform validate`.
