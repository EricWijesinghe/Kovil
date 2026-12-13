import type { SellerOrderCounts } from "./api";

/** Period filter of the order list (prototype 최근 7일 select). */
export const ORDER_PERIODS = ["7d", "30d", "90d", "all"] as const;
export type OrderPeriod = (typeof ORDER_PERIODS)[number];

const DAY_MS = 86_400_000;
const PERIOD_DAYS: Record<Exclude<OrderPeriod, "all">, number> = { "7d": 7, "30d": 30, "90d": 90 };
export const SEARCH_MAX_LENGTH = 100;

/** ISO start instant for the API `since` parameter; undefined for 전체. */
export function periodSince(period: OrderPeriod, now: Date): string | undefined {
  if (period === "all") return undefined;
  return new Date(now.getTime() - PERIOD_DAYS[period] * DAY_MS).toISOString();
}

/** Trimmed search text for the API `q` parameter; undefined when blank. Capped at the server limit. */
export function searchParam(text: string): string | undefined {
  const trimmed = text.trim();
  return trimmed === "" ? undefined : trimmed.slice(0, SEARCH_MAX_LENGTH);
}

const TAB_COUNT_KEY = {
  paid: "paid",
  invoice: "preparing",
  shipped: "shipped",
  delivered: "delivered",
  cancels: "cancelRequests",
} as const satisfies Record<string, keyof SellerOrderCounts>;

/** Badge number for an order tab; null while counts are loading or for an unknown tab. */
export function tabCount(counts: SellerOrderCounts | undefined, tab: string): number | null {
  if (!counts || !Object.hasOwn(TAB_COUNT_KEY, tab)) return null;
  return counts[TAB_COUNT_KEY[tab as keyof typeof TAB_COUNT_KEY]];
}

export type DueState = "overdue" | "today" | "later";

/** 발송 기한 urgency against now in KST calendar days: past due, due today, or later. */
export function dueState(dispatchDueAt: string, now: Date): DueState {
  const due = new Date(dispatchDueAt);
  if (due.getTime() <= now.getTime()) return "overdue";
  return kstDay(due) === kstDay(now) ? "today" : "later";
}

const KST_OFFSET_MS = 9 * 60 * 60 * 1000;
const kstDay = (d: Date): string => new Date(d.getTime() + KST_OFFSET_MS).toISOString().slice(0, 10);

/** "12/07 10:00" in KST for the 발송 기한 column. */
export function dueLabel(dispatchDueAt: string): string {
  const kst = new Date(new Date(dispatchDueAt).getTime() + KST_OFFSET_MS).toISOString();
  return `${kst.slice(5, 7)}/${kst.slice(8, 10)} ${kst.slice(11, 16)}`;
}
