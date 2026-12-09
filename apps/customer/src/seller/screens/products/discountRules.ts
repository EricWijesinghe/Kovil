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

const LOCAL_DATE_TIME = /^(\d{4})-(\d{2})-(\d{2})[ T](\d{2}):(\d{2})$/;

/**
 * Epoch ms for "YYYY-MM-DD HH:mm" in the seller's local time (the prototype format), or for any ISO
 * string. NaN when the text is neither or names a date that does not exist.
 */
export function parseDateTime(text: string): number {
  const value = text.trim();
  const m = LOCAL_DATE_TIME.exec(value);
  if (!m) return Date.parse(value);
  const [year, month, day, hour, minute] = m.slice(1).map(Number) as [number, number, number, number, number];
  const d = new Date(year, month - 1, day, hour, minute);
  const exists = d.getMonth() === month - 1 && d.getDate() === day && hour < 24 && minute < 60;
  return exists ? d.getTime() : Number.NaN;
}

/** Local "YYYY-MM-DD HH:mm", the same form the window fields accept. */
export function formatWhen(iso: string): string {
  const d = new Date(iso);
  const pad = (n: number) => String(n).padStart(2, "0");
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

/** ISO start and end for the request, or null when either is unparsable or the window is not forward. */
export function parseWindow(startsAt: string, endsAt: string, now: Date): { startsAt: string; endsAt: string } | null {
  const start = parseDateTime(startsAt);
  const end = parseDateTime(endsAt);
  if (Number.isNaN(start) || Number.isNaN(end) || end <= start || end <= now.getTime()) return null;
  return { startsAt: new Date(start).toISOString(), endsAt: new Date(end).toISOString() };
}
