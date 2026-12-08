# Load test results (scale-out)

Status: **pending**. Prod `https://api.kovilstyle.com/actuator/health` returned 503 at 2026-12-09 (polling). No runs executed yet.

## Method

- Profiles: `load/lib/config.js`. `launch2x` (2k rps), `launch10x` (10k rps), `launch100x` (100k rps steady), `ramp100x` (stepped 1k -> 100k rps).
- `ramp100x` aborts the run on `http_req_failed rate >= 2%` or `p(95) >= 1500 ms` (after 1 min warm-up).
- Steady profiles keep SLOs: browse/search p95 < 300 ms, error < 0.1 %.
- Watch CloudWatch during each step: ECS CPU/memory and task count, ALB 5xx and TargetResponseTime, RDS CPU/connections, Valkey CPU/evictions.
- Read-only browse/search only. Checkout stays disabled (`CHECKOUT_ENABLED` unset) until POST /v1/orders is contracted and payment is stubbed.

## Capacity caveat

100k rps cannot come from one k6 runner. Shard across runners (k6-operator or N cloud agents) and divide the rate per shard. Record the shard count in each result row.

## Results

| Step | Profile | Shards | Peak rps | p95 (ms) | Error % | ECS tasks min/max | RDS class | Pool max | Bottleneck | Verdict |
|------|---------|--------|----------|----------|---------|-------------------|-----------|----------|------------|---------|
| 2x   | launch2x | - | - | - | - | - | - | - | - | pending |
| 10x  | launch10x | - | - | - | - | - | - | - | - | pending |
| ramp | ramp100x | - | - | - | - | - | - | - | - | pending |
| 100x | launch100x | - | - | - | - | - | - | - | - | pending |

## Bottlenecks

- Pending first run.
