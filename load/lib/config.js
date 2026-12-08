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
};

export const PROFILE = __ENV.PROFILE || 'smoke';

// Browse p95 <300 ms, error <0.1 % (baseline). Search p95 <300 ms (T2 trigger). Checkout p95 <800 ms, error <0.5 % (ADR-027).
export const THRESHOLDS = {
  browse: { 'http_req_duration{name:browse}': ['p(95)<300'], 'http_req_failed{name:browse}': ['rate<0.001'] },
  search: { 'http_req_duration{name:search}': ['p(95)<300'], 'http_req_failed{name:search}': ['rate<0.001'] },
  checkout: { 'http_req_duration{name:checkout}': ['p(95)<800'], 'http_req_failed{name:checkout}': ['rate<0.005'] },
};

export function scenario(name, exec) {
  return { ...PROFILES[PROFILE], exec, tags: { scenario: name } };
}
