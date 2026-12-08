# Load test runbook (k6, prod)

Issue #145 (F18-02). Workflow: `.github/workflows/load-test.yml`, `mode=target`, environment `infrastructure`.
Profiles in `load/lib/config.js`: `launch` = expected launch rate (1000 rps), `launch2x` = 2000 rps, `launch10x` = 10000 rps. All 15 min, constant arrival rate.
Scenarios: `browse.js`, `search.js` (read-only). Checkout is not run against prod (no real payments).
Thresholds: browse p95 < 300 ms, error < 0.1 %; search p95 < 300 ms, error < 0.1 %.

## Run

    gh workflow run load-test.yml -f mode=target -f profile=launch2x
    gh workflow run load-test.yml -f mode=target -f profile=launch10x

Pre-check: `LOAD_TEST_TARGET_URL` var must be `https://api.kovilstyle.com`. Watch ECS CPU and RDS connections in CloudWatch during the run.

## Results

| Date (UTC) | Profile | Run | Browse p95 | Browse err | Search p95 | Search err | ECS tasks max | RDS CPU max | Verdict |
|---|---|---|---|---|---|---|---|---|---|
| pending | launch2x | - | - | - | - | - | - | - | - |
| pending | launch10x | - | - | - | - | - | - | - | - |

## Tuning applied

- ECS autoscaling: target tracking CPU 60 %, min 2, max 10 (see infra/terraform, ECS service module).
- RDS / connection pool: pending results.
