const KST_OFFSET_MS = 9 * 60 * 60 * 1000;
const HOUR_MS = 60 * 60 * 1000;

const pad = (n: number): string => String(n).padStart(2, "0");

/** Calendar day in Asia/Seoul (YYYY-MM-DD): the review queue's `day` parameter. */
export const kstDay = (date: Date): string => {
  const k = new Date(date.getTime() + KST_OFFSET_MS);
  return `${k.getUTCFullYear()}-${pad(k.getUTCMonth() + 1)}-${pad(k.getUTCDate())}`;
};

/** Short KST stamp "MM/DD HH:mm" for list rows (staff work in Korean time). */
export const kstStamp = (iso: string | null | undefined): string => {
  if (!iso) return "-";
  const t = Date.parse(iso);
  if (Number.isNaN(t)) return "-";
  const k = new Date(t + KST_OFFSET_MS);
  return `${pad(k.getUTCMonth() + 1)}/${pad(k.getUTCDate())} ${pad(k.getUTCHours())}:${pad(k.getUTCMinutes())}`;
};

/** Whole hours elapsed since `iso` (never negative). */
export const hoursSince = (iso: string, nowMs: number): number =>
  Math.max(0, Math.floor((nowMs - Date.parse(iso)) / HOUR_MS));

/** Oldest first, so the longest breach is handled first. */
export const oldestFirst = <T>(rows: readonly T[], at: (row: T) => string): T[] =>
  [...rows].sort((a, b) => at(a).localeCompare(at(b)));
