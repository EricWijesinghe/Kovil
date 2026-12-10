import type { SellerDay } from "../dashboard/dashboardApi";

/** Sales graph granularity (prototype s-sales: 일 · 주 · 월). */
export type SalesGranularity = "day" | "week" | "month";
export const SALES_GRANULARITIES: readonly SalesGranularity[] = ["day", "week", "month"];

/** Buckets shown per granularity: 14 days, 8 weeks, 6 months. */
const BUCKET_COUNT: Record<SalesGranularity, number> = { day: 14, week: 8, month: 6 };
const DAY_MS = 86_400_000;

export interface SalesBucket {
  /** ISO start of the bucket: the day, the Monday, or the first of the month. */
  start: string;
  gmvKrw: number;
  orders: number;
}

export interface SalesSummary {
  buckets: SalesBucket[];
  gmvKrw: number;
  orders: number;
  /** Payment amount before coupon and point discounts, as the analytics module reports it. */
  prevGmvKrw: number;
  /** Change against the equal-length period before it; null when that period had no sales. */
  gmvDeltaPct: number | null;
  averageOrderKrw: number | null;
}

const addDays = (iso: string, n: number): string =>
  new Date(Date.parse(`${iso}T00:00:00Z`) + n * DAY_MS).toISOString().slice(0, 10);

const addMonths = (firstOfMonth: string, n: number): string => {
  const [y, m] = firstOfMonth.split("-").map(Number) as [number, number];
  return new Date(Date.UTC(y, m - 1 + n, 1)).toISOString().slice(0, 10);
};

/** Start of the bucket that holds `iso`. Monday-based weeks, matching the Korean calendar. */
export function bucketStart(granularity: SalesGranularity, iso: string): string {
  if (granularity === "month") return `${iso.slice(0, 7)}-01`;
  if (granularity === "day") return iso;
  const weekday = new Date(Date.parse(`${iso}T00:00:00Z`)).getUTCDay();
  return addDays(iso, -((weekday + 6) % 7));
}

/** Ascending bucket starts, ending with the bucket that holds `today`. */
function bucketStarts(granularity: SalesGranularity, today: string, count: number): string[] {
  const last = bucketStart(granularity, today);
  return Array.from({ length: count }, (_, i) => {
    const offset = i - (count - 1);
    if (granularity === "month") return addMonths(last, offset);
    return addDays(last, granularity === "week" ? offset * 7 : offset);
  });
}

/** First day to request from analytics so the current and previous periods are both covered. */
export function salesFetchFrom(granularity: SalesGranularity, today: string): string {
  return bucketStarts(granularity, today, BUCKET_COUNT[granularity] * 2)[0] as string;
}

/** Axis label: MM-DD for days and weeks, YYYY-MM for months. */
export function bucketLabel(granularity: SalesGranularity, start: string): string {
  return granularity === "month" ? start.slice(0, 7) : start.slice(5);
}

/** Percent change, rounded to a whole percent. Null when the previous period had nothing to compare. */
export function deltaPercent(current: number, previous: number): number | null {
  return previous > 0 ? Math.round(((current - previous) / previous) * 100) : null;
}

/**
 * Buckets daily KPI rows for the selected granularity and sums the current period against the one before.
 * Days with no row count as zero, so every bucket is present.
 */
export function summarizeSales(daily: SellerDay[], granularity: SalesGranularity, today: string): SalesSummary {
  const count = BUCKET_COUNT[granularity];
  const starts = bucketStarts(granularity, today, count * 2);
  const totals = new Map<string, { gmvKrw: number; orders: number }>();
  for (const d of daily) {
    const key = bucketStart(granularity, d.day);
    const prior = totals.get(key) ?? { gmvKrw: 0, orders: 0 };
    totals.set(key, { gmvKrw: prior.gmvKrw + d.gmvKrw, orders: prior.orders + d.orders });
  }
  const sumOf = (keys: string[]) =>
    keys.reduce(
      (acc, key) => {
        const t = totals.get(key);
        return t ? { gmvKrw: acc.gmvKrw + t.gmvKrw, orders: acc.orders + t.orders } : acc;
      },
      { gmvKrw: 0, orders: 0 },
    );
  const current = sumOf(starts.slice(count));
  const previous = sumOf(starts.slice(0, count));
  const buckets = starts.slice(count).map((start) => ({ start, ...(totals.get(start) ?? { gmvKrw: 0, orders: 0 }) }));
  return {
    buckets,
    gmvKrw: current.gmvKrw,
    orders: current.orders,
    prevGmvKrw: previous.gmvKrw,
    gmvDeltaPct: deltaPercent(current.gmvKrw, previous.gmvKrw),
    averageOrderKrw: current.orders > 0 ? Math.round(current.gmvKrw / current.orders) : null,
  };
}
