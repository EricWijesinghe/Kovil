export const MIN_PERCENT = 1;
export const MAX_PERCENT = 90;

/** Mirrors PeriodDiscountRules on the server for the live preview; the server stays the authority. */
export function discountedPriceKrw(prePriceKrw: number, percent: number): number {
  return prePriceKrw - Math.floor((prePriceKrw * percent) / 100);
}

/** Pre-discount price as a whole KRW amount, or null (route params are absent during static export). */
export function parsePrePrice(input: string | undefined): number | null {
  const n = Number(input);
  return Number.isInteger(n) ? n : null;
}

/** Whole percent in 1..90, or null when the input is not one. */
export function parsePercent(input: string): number | null {
  const n = Number(input.trim());
  return Number.isInteger(n) && n >= MIN_PERCENT && n <= MAX_PERCENT ? n : null;
}

/** ISO start and end for the request, or null when either is unparsable or the window is not forward. */
export function parseWindow(startsAt: string, endsAt: string, now: Date): { startsAt: string; endsAt: string } | null {
  const start = Date.parse(startsAt);
  const end = Date.parse(endsAt);
  if (Number.isNaN(start) || Number.isNaN(end) || end <= start || end <= now.getTime()) return null;
  return { startsAt: new Date(start).toISOString(), endsAt: new Date(end).toISOString() };
}
