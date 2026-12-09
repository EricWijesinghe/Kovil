import http from 'k6/http';
import { sleep } from 'k6';
import { BASE_URL, isRamp, RAMP_THRESHOLDS, scenario, THRESHOLDS } from './lib/config.js';
import { okOrThrottled } from './lib/checks.js';

export const options = {
  scenarios: { browse: scenario('browse', 'browse') },
  thresholds: isRamp() ? RAMP_THRESHOLDS.browse : THRESHOLDS.browse,
};

// Catalog browse: category list, then a category product page, then one product detail.
export function browse() {
  const cats = http.get(`${BASE_URL}/v1/categories`, { tags: { name: 'browse' } });
  okOrThrottled(cats, 'categories');
  let slug = 'tops';
  try {
    const body = cats.json();
    const first = Array.isArray(body) ? body[0]?.slug : undefined;
    if (first) slug = first;
  } catch (_) {
    // Non-JSON body (e.g. 429 page): keep fallback slug; the check above already recorded it.
  }
  const list = http.get(`${BASE_URL}/v1/categories/${slug}/products`, { tags: { name: 'browse' } });
  okOrThrottled(list, 'category products');
  sleep(1);
}
