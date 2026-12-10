import type { SellerDashboardSummary } from "./api";

export type KpiTone = "default" | "pink" | "amber";

export interface KpiCard {
  readonly key: keyof SellerDashboardSummary;
  readonly tone: KpiTone;
  readonly value: number;
}

/** Prototype `.kgrid` order. Pink marks what needs a reply or a sale decision; amber marks a deadline. */
const KPI_ORDER: readonly { readonly key: keyof SellerDashboardSummary; readonly tone: KpiTone }[] = [
  { key: "newOrders", tone: "pink" },
  { key: "shipDue", tone: "amber" },
  { key: "invoiceMissing", tone: "default" },
  { key: "chatAwaitingReply", tone: "pink" },
  { key: "claims", tone: "default" },
  { key: "cancelRequests", tone: "default" },
];

export function kpiCards(summary: SellerDashboardSummary): readonly KpiCard[] {
  return KPI_ORDER.map(({ key, tone }) => ({ key, tone, value: summary[key] }));
}

/** Sidebar badge sources. Only real summary fields: orders = tracking still missing, chat = buyer waiting for a reply. */
export type NavBadgeKey = "orders" | "chat";

const BADGE_SOURCE: Record<NavBadgeKey, keyof SellerDashboardSummary> = {
  orders: "invoiceMissing",
  chat: "chatAwaitingReply",
};

/** Zero hides the badge (returns null) so the sidebar never shows "0". */
export function navBadgeCount(summary: SellerDashboardSummary | undefined, key: NavBadgeKey): number | null {
  if (summary === undefined) return null;
  const count = summary[BADGE_SOURCE[key]];
  return count > 0 ? count : null;
}

/** Seller order statuses from the API enum (openapi SellerOrderStatus). Unknown values map to 'UNKNOWN' instead of leaking a raw enum name. */
const KNOWN_STATUS = new Set(["PENDING", "PAID", "PREPARING", "SHIPPED", "DELIVERED", "CONFIRMED", "RETURNED", "SETTLED"]);

export const statusKey = (status: string): string => (KNOWN_STATUS.has(status) ? status : "UNKNOWN");
