import http from 'k6/http';
import { sleep } from 'k6';
import { BASE_URL, isRamp, RAMP_THRESHOLDS, scenario, THRESHOLDS } from './lib/config.js';
import { okOrThrottled } from './lib/checks.js';

export const options = {
  scenarios: { search: scenario('search', 'search') },
  thresholds: isRamp() ? RAMP_THRESHOLDS.search : THRESHOLDS.search,
};

const TERMS = ['coat', 'sneakers', 'bag', 'knit', 'jeans', 'shirt'];

// Search runs on the catalog API; OpenSearch is only needed past T2 (ADR-003), so this measures PG FTS today.
export function search() {
  const q = TERMS[Math.floor(Math.random() * TERMS.length)];
  const res = http.get(`${BASE_URL}/v1/products?q=${encodeURIComponent(q)}`, { tags: { name: 'search' } });
  okOrThrottled(res, 'search');
  sleep(1);
}
