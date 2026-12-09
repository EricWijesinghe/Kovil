const DAY_MS = 86_400_000;

/** Whole days from `now` until the effective instant, rounded up; 0 once it has started. */
export function daysUntil(effectiveFrom: string, now: number): number {
  return Math.max(0, Math.ceil((Date.parse(effectiveFrom) - now) / DAY_MS));
}
