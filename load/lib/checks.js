import { check } from 'k6';

// 2xx/3xx only; 429 is expected under flash-sale rate limits and is not an error here.
export function okOrThrottled(res, label) {
  return check(res, {
    [`${label} status not 5xx`]: (r) => r.status < 500,
    [`${label} status ok or 429`]: (r) => (r.status >= 200 && r.status < 400) || r.status === 429,
  });
}
