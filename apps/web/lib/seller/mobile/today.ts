import type { SellerOrder } from "./api";

/** Orders due within this window count as "shipping deadline soon" (prototype: "내일 마감"). */
export const DEADLINE_WINDOW_MS = 24 * 60 * 60 * 1000;

/** null = no endpoint yet (shown as unavailable, never as 0). */
export type TodayCounts = {
  newOrders: number;
  shipDeadline: number;
  trackingMissing: number;
  claims: number;
  chats: number | null;
  cancelRequests: number | null;
};

const isUnshipped = (o: SellerOrder): boolean => o.shipment === null && (o.status === "PAID" || o.status === "PREPARING");

/** Derives the number cards from the seller order list and the open-claim count. */
export function countToday(orders: readonly SellerOrder[], openClaims: number, now: Date = new Date()): TodayCounts {
  const cutoff = now.getTime() + DEADLINE_WINDOW_MS;
  return {
    newOrders: orders.filter((o) => o.status === "PAID").length,
    shipDeadline: orders.filter((o) => isUnshipped(o) && o.dueAt !== null && Date.parse(o.dueAt) <= cutoff).length,
    trackingMissing: orders.filter((o) => o.status === "PREPARING" && o.shipment === null).length,
    claims: openClaims,
    chats: null,
    cancelRequests: null,
  };
}
