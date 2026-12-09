import type { SellerOrder } from "./api";

export interface TodaySummary {
  readonly newOrders: number;
  readonly shipDue: number;
}

/** Counts the two to-do buckets we can derive from the order feed alone (no extra API). */
export function summarizeToday(orders: readonly SellerOrder[]): TodaySummary {
  return {
    newOrders: orders.filter((o) => o.status === "PAID").length,
    shipDue: orders.filter((o) => o.status === "PAID" || o.status === "PREPARING").length,
  };
}

const KNOWN_STATUS = new Set(["PENDING_PAYMENT", "PAID", "PREPARING", "SHIPPED", "DELIVERED", "CONFIRMED", "CANCELLED"]);

/** Unknown server statuses map to the 'UNKNOWN' label instead of leaking a raw enum name. */
export const statusKey = (status: string): string => (KNOWN_STATUS.has(status) ? status : "UNKNOWN");
