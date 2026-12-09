// Shared k6 settings. SLO sources: docs/06-operations.md 22.5 (profiles) and 24.2 (SLOs).
export const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';

// Profile selects shape: smoke | baseline | launch. Override duration/rate via env only for local runs.
export const PROFILES = {
  smoke: { executor: 'constant-vus', vus: 5, duration: '2m' },
  baseline: { executor: 'constant-arrival-rate', rate: 200, timeUnit: '1s', duration: '30m', preAllocatedVUs: 100, maxVUs: 300 },
  launch: { executor: 'constant-arrival-rate', rate: 1000, timeUnit: '1s', duration: '15m', preAllocatedVUs: 400, maxVUs: 1500 },
  // Multiples of the launch (expected) rate. Read-only browse/search scenarios only; no payments.
  launch2x: { executor: 'constant-arrival-rate', rate: 2000, timeUnit: '1s', duration: '15m', preAllocatedVUs: 800, maxVUs: 3000 },
  launch10x: { executor: 'constant-arrival-rate', rate: 10000, timeUnit: '1s', duration: '15m', preAllocatedVUs: 4000, maxVUs: 12000 },
  // 100x = 100k rps across the whole fleet. One k6 runner cannot drive this; shard across runners (k6-operator or N cloud agents) and divide rate per shard.
  launch100x: { executor: 'constant-arrival-rate', rate: 100000, timeUnit: '1s', duration: '15m', preAllocatedVUs: 40000, maxVUs: 120000 },
  // Stage profiles (production load test, docs/ops/load-test-2026-12-09.md). Read-only browse flow, VU-based.
  stage20: { executor: 'constant-vus', vus: 20, duration: '2m' },
  stage200: { executor: 'constant-vus', vus: 200, duration: '3m' },
  stage1000: { executor: 'ramping-vus', startVUs: 0, stages: [{ target: 1000, duration: '5m' }], gracefulRampDown: '30s' },
  // Stepped ramp toward 100x. Stop rules are enforced by k6 abortOnFail thresholds (see RAMP_ABORT below).
  ramp100x: {
    executor: 'ramping-arrival-rate',
    startRate: 1000,
    timeUnit: '1s',
    preAllocatedVUs: 4000,
    maxVUs: 120000,
    stages: [
      { target: 2000, duration: '5m' },
      { target: 10000, duration: '5m' },
      { target: 20000, duration: '5m' },
      { target: 50000, duration: '10m' },
      { target: 100000, duration: '10m' },
      { target: 100000, duration: '10m' },
      { target: 0, duration: '2m' },
    ],
  },
};

// Stop rules from the load-test runbook: abort on error rate >2% or p95 >1.5s (after a 1 min warm-up window).
export const RAMP_ABORT = {
  http_req_failed: [{ threshold: 'rate<0.02', abortOnFail: true, delayAbortEval: '1m' }],
  http_req_duration: [{ threshold: 'p(95)<1500', abortOnFail: true, delayAbortEval: '1m' }],
};

export const PROFILE = __ENV.PROFILE || 'smoke';

// Browse p95 <300 ms, error <0.1 % (baseline). Search p95 <300 ms (T2 trigger). Checkout p95 <800 ms, error <0.5 % (ADR-027).
export const THRESHOLDS = {
  browse: { 'http_req_duration{name:browse}': ['p(95)<300'], 'http_req_failed{name:browse}': ['rate<0.001'] },
  search: { 'http_req_duration{name:search}': ['p(95)<300'], 'http_req_failed{name:search}': ['rate<0.001'] },
  checkout: { 'http_req_duration{name:checkout}': ['p(95)<800'], 'http_req_failed{name:checkout}': ['rate<0.005'] },
};

// Ramp profiles keep the 2%/1.5s stop rules instead of the steady-state SLOs above.
export const RAMP_THRESHOLDS = {
  browse: RAMP_ABORT,
  search: RAMP_ABORT,
};

export function scenario(name, exec) {
  return { ...PROFILES[PROFILE], exec, tags: { scenario: name } };
}

export function isRamp() {
  return PROFILE === 'ramp100x';
}
