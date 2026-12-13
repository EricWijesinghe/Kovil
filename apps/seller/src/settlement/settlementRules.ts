import type { Tone } from "../ui/StatusDot";
import type { SalesDay } from "./settlementApi";

export type Granularity = "day" | "week" | "month";

/** Days of history per granularity: 14 daily bars, 12 weekly bars, 6 monthly bars. */
const WINDOW_DAYS: Readonly<Record<Granularity, number>> = { day: 14, week: 84, month: 183 };
const DAY_MS = 86_400_000;

export interface DateRange {
  readonly from: string;
  readonly to: string;
}

export interface SalesBucket {
  readonly key: string;
  readonly gmvKrw: number;
  readonly orders: number;
}

const pad = (n: number): string => String(n).padStart(2, "0");

/** Local calendar date as YYYY-MM-DD (the seller's day, not UTC). */
export const toIsoDate = (d: Date): string => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;

/** Pure UTC date arithmetic on YYYY-MM-DD strings, so DST never shifts a day. */
export function addDays(day: string, delta: number): string {
  return new Date(Date.parse(`${day}T00:00:00Z`) + delta * DAY_MS).toISOString().slice(0, 10);
}

export function rangeEndingOn(today: string, days: number): DateRange {
  return { from: addDays(today, -(days - 1)), to: today };
}

/** Sales window for a granularity, ending today. */
export const salesWindow = (granularity: Granularity, today: string): DateRange => rangeEndingOn(today, WINDOW_DAYS[granularity]);

/** Bucket label for a day: the day itself, its Monday (ISO week), or its YYYY-MM month. */
export function bucketKey(day: string, granularity: Granularity): string {
  if (granularity === "day") return day;
  if (granularity === "month") return day.slice(0, 7);
  const dow = new Date(`${day}T00:00:00Z`).getUTCDay();
  return addDays(day, -((dow + 6) % 7));
}

function eachDay({ from, to }: DateRange): string[] {
  const days: string[] = [];
  for (let day = from; day <= to; day = addDays(day, 1)) days.push(day);
  return days;
}

/** Folds the daily feed into buckets. Every day in the range is visited, so empty buckets appear as zeros. */
export function bucketSeries(daily: readonly SalesDay[], granularity: Granularity, range: DateRange): readonly SalesBucket[] {
  const byDay = new Map(daily.map((d) => [d.day, d] as const));
  const buckets = new Map<string, SalesBucket>();
  for (const day of eachDay(range)) {
    const key = bucketKey(day, granularity);
    const prev = buckets.get(key) ?? { key, gmvKrw: 0, orders: 0 };
    const hit = byDay.get(day);
    buckets.set(key, { key, gmvKrw: prev.gmvKrw + (hit?.gmvKrw ?? 0), orders: prev.orders + (hit?.orders ?? 0) });
  }
  return [...buckets.values()];
}

/** Bar height as a percentage of the largest bucket; 0 when every bucket is empty. */
export function barHeights(buckets: readonly SalesBucket[]): readonly number[] {
  const max = Math.max(0, ...buckets.map((b) => b.gmvKrw));
  return buckets.map((b) => (max === 0 ? 0 : Math.round((b.gmvKrw / max) * 100)));
}

/** Korean-grouped KRW amount with the won sign, as the prototype shows it. */
export const formatKrw = (krw: number): string => `₩${krw.toLocaleString("ko-KR")}`;

/** Basis points to a percent label: 300 -> "3", 340 -> "3.4". */
export const formatRateBp = (bp: number): string => String(Number((bp / 100).toFixed(2)));

/** expectedKrw includes already-released payable, so the still-scheduled part is the difference. Never negative. */
export const scheduledKrw = (expectedKrw: number, completedKrw: number): number => Math.max(0, expectedKrw - completedKrw);

/** Seller share of one line after refunds clawed back (payable = gross - commission - pgFee at order time). */
export const netLinePayable = (payableKrw: number, refundedPayableKrw: number): number => Math.max(0, payableKrw - refundedPayableKrw);

export type PayoutLabelKey = "settle.payoutPaid" | "settle.payoutSending" | "settle.payoutPending" | "settle.payoutFailed" | "settle.payoutRejected";

export interface PayoutLabel {
  readonly key: PayoutLabelKey;
  readonly tone: Tone;
}

/**
 * Payout row label from the backend status (PROPOSED, APPROVED, SENT, COMPLETED, FAILED, REJECTED).
 * COMPLETED is bank-confirmed; SENT is in flight. Both count toward the paid-out total.
 */
export function payoutLabel(status: string): PayoutLabel {
  switch (status) {
    case "COMPLETED":
      return { key: "settle.payoutPaid", tone: "green" };
    case "SENT":
      return { key: "settle.payoutSending", tone: "blue" };
    case "FAILED":
      return { key: "settle.payoutFailed", tone: "amber" };
    case "REJECTED":
      return { key: "settle.payoutRejected", tone: "grey" };
    default:
      return { key: "settle.payoutPending", tone: "default" };
  }
}
