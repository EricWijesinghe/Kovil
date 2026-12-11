import type { SellerOrder, SellerOrderStatus } from "./api";

export type OrderTabKey = "all" | "new" | "preparing" | "shipped" | "delivered" | "cancelled";

export const ORDER_TABS: readonly { key: OrderTabKey; statuses: readonly SellerOrderStatus[] | null }[] = [
  { key: "all", statuses: null },
  { key: "new", statuses: ["PAID"] },
  { key: "preparing", statuses: ["PREPARING"] },
  { key: "shipped", statuses: ["SHIPPED"] },
  { key: "delivered", statuses: ["DELIVERED"] },
  { key: "cancelled", statuses: ["CANCELLED"] },
];

export const RECENT_WINDOW_MS = 7 * 24 * 60 * 60 * 1000;

export type OrderFilter = { tab: OrderTabKey; query: string; recentOnly: boolean };

/** Unknown or missing ?tab= values fall back to the new-orders tab. */
export function parseOrderTab(raw: string | null | undefined): OrderTabKey {
  return ORDER_TABS.some((tab) => tab.key === raw) ? (raw as OrderTabKey) : "new";
}

/** Status tab, then free-text match on order number or product name, then optional last-7-days paid. */
export function filterOrders(orders: readonly SellerOrder[], filter: OrderFilter, nowMs: number): SellerOrder[] {
  const statuses = ORDER_TABS.find((t) => t.key === filter.tab)?.statuses ?? null;
  const needle = filter.query.trim().toLowerCase();
  return orders.filter((o) => {
    if (statuses && !statuses.includes(o.status)) return false;
    if (needle && !matchesQuery(o, needle)) return false;
    if (filter.recentOnly && !isRecent(o, nowMs)) return false;
    return true;
  });
}

const matchesQuery = (o: SellerOrder, needle: string): boolean =>
  o.orderNo.toLowerCase().includes(needle) || o.items.some((i) => i.productTitle.toLowerCase().includes(needle));

const isRecent = (o: SellerOrder, nowMs: number): boolean =>
  o.paidAt !== null && nowMs - Date.parse(o.paidAt) <= RECENT_WINDOW_MS;

/** Deadlines show in Seoul time, the zone the courier cutoffs use. */
export const formatDeadline = (iso: string, locale: string): string =>
  new Intl.DateTimeFormat(locale === "ko" ? "ko-KR" : "en-US", {
    timeZone: "Asia/Seoul",
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
    hour12: false,
  }).format(new Date(iso));
