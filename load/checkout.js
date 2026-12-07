// Checkout load is a STUB until POST /v1/orders and payment confirm are in the OpenAPI contract.
// Enable with CHECKOUT_ENABLED=1 once the endpoint exists. Thresholds: docs/06 24.2 (p95 <800 ms, error <0.5 %).
import http from 'k6/http';
import { sleep } from 'k6';
import { BASE_URL, scenario, THRESHOLDS } from './lib/config.js';
import { okOrThrottled } from './lib/checks.js';

const ENABLED = __ENV.CHECKOUT_ENABLED === '1';

export const options = {
  scenarios: ENABLED ? { checkout: scenario('checkout', 'checkout') } : {},
  thresholds: ENABLED ? THRESHOLDS.checkout : {},
};

export function checkout() {
  if (!ENABLED) return;
  // Placeholder: sign-in token and cart seeding go here once the flow is contracted.
  const res = http.post(`${BASE_URL}/v1/orders`, '{}', {
    headers: { 'Content-Type': 'application/json' },
    tags: { name: 'checkout' },
  });
  okOrThrottled(res, 'order create');
  sleep(1);
}
