# infra

`terraform/`: modules (`modules/`), one-time account bootstrap (`bootstrap/`: state bucket, GitHub OIDC roles), and per-environment stacks (`envs/{dev,stg,uat,prod}`).

No `apply` path exists yet (T19-04 is owner-gated). Check with:
`terraform fmt -check -recursive` and, per env, `terraform init -backend=false && terraform validate`.
