import type { SellerOrder } from "./api";

/** Sold-out reasons (mirrors SoldOutRequest in packages/api/openapi.yaml; same four as the seller app). */
export const SOLD_OUT_REASONS = ["OUT_OF_STOCK", "RESTOCK_DELAY", "DEFECT_FOUND", "OTHER"] as const;
export type SoldOutReason = (typeof SOLD_OUT_REASONS)[number];

export const canMarkSoldOut = (o: Pick<SellerOrder, "status">): boolean => o.status === "PAID" || o.status === "PREPARING";

export const hasCancelRequest = (o: Pick<SellerOrder, "cancelRequest">): boolean => o.cancelRequest === "PENDING";

export const canApproveCancelRequest = (o: Pick<SellerOrder, "status" | "cancelRequest">): boolean =>
  hasCancelRequest(o) && (o.status === "PAID" || o.status === "PREPARING");

export const canRejectCancelRequest = (o: Pick<SellerOrder, "status" | "cancelRequest">): boolean =>
  hasCancelRequest(o) && o.status === "SHIPPED";

/** Rejection needs the tracking number on record; the typed number must match it. */
export function trackingMatches(typed: string, order: Pick<SellerOrder, "shipment">): boolean {
  const recorded = order.shipment?.trackingNo;
  return recorded != null && typed.trim().length > 0 && typed.trim().toUpperCase() === recorded.toUpperCase();
}
