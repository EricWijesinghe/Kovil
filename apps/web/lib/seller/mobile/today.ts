import type { SellerOrder } from "./api";

/** null = no endpoint yet (shown as unavailable, never as 0). */
export type TodayCounts = {
  newOrders: number;
  trackingMissing: number;
  claims: number;
  shipDeadline: number | null;
  chats: number | null;
  cancelRequests: number | null;
};

/** Derives the number cards from the seller order list and the open-claim count. */
export function countToday(orders: readonly SellerOrder[], openClaims: number): TodayCounts {
  return {
    newOrders: orders.filter((o) => o.status === "PAID").length,
    trackingMissing: orders.filter((o) => o.status === "PREPARING" && o.shipment === null).length,
    claims: openClaims,
    shipDeadline: null,
    chats: null,
    cancelRequests: orders.filter((o) => o.cancelRequest === "PENDING").length,
  };
}
