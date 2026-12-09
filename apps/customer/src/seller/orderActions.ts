import type { SellerOrder } from "../api/commerceTypes";

/** Sold-out reasons the seller picks from (prototype s-soldout); mirrors SoldOutRequest in openapi.yaml. */
export const SOLD_OUT_REASONS = ["OUT_OF_STOCK", "RESTOCK_DELAY", "DEFECT_FOUND", "OTHER"] as const;
export type SoldOutReason = (typeof SOLD_OUT_REASONS)[number];

export const DEFAULT_SOLD_OUT_REASON: SoldOutReason = "OUT_OF_STOCK";

/** Sold-out cancel is open until the group ships (spec 2.13: payment completed or preparing). */
export const canMarkSoldOut = (o: Pick<SellerOrder, "status">): boolean => o.status === "PAID" || o.status === "PREPARING";

export const hasCancelRequest = (o: Pick<SellerOrder, "cancelRequest">): boolean => o.cancelRequest === "PENDING";

/** Approve refunds in full; allowed while the group has not shipped. */
export const canApproveCancelRequest = (o: Pick<SellerOrder, "status" | "cancelRequest">): boolean =>
  hasCancelRequest(o) && (o.status === "PAID" || o.status === "PREPARING");

/** Reject is only possible after shipment, so the parcel can be returned (spec 2.13). */
export const canRejectCancelRequest = (o: Pick<SellerOrder, "status" | "cancelRequest">): boolean =>
  hasCancelRequest(o) && o.status === "SHIPPED";

/** Rejection needs the tracking number on record; the seller must type the same number. */
export function trackingMatches(typed: string, order: Pick<SellerOrder, "shipment">): boolean {
  const recorded = order.shipment?.trackingNo;
  return recorded != null && typed.trim().length > 0 && typed.trim().toUpperCase() === recorded.toUpperCase();
}
