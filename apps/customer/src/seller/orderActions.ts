import type { SellerOrder, SoldOutReason } from "../api/commerceTypes";

/** Sold-out reasons in the order the seller picks them (prototype s-soldout). Values match the API enum. */
export const SOLD_OUT_REASONS: readonly SoldOutReason[] = ["STOCK_SHORTAGE", "RESTOCK_DELAY", "DEFECTIVE", "OTHER"];

export const DEFAULT_SOLD_OUT_REASON: SoldOutReason = "STOCK_SHORTAGE";

/** Sold-out cancel is allowed before shipment only (spec 2.13: payment completed or preparing). */
export const canSoldOut = (o: Pick<SellerOrder, "status">): boolean => o.status === "PAID" || o.status === "PREPARING";

/** A buyer cancel request is decided only while the group is still preparing (S-24). */
export const hasPendingCancelRequest = (o: Pick<SellerOrder, "cancelRequest">): boolean =>
  o.cancelRequest?.status === "PENDING";

export const canDecideCancelRequest = (o: Pick<SellerOrder, "status" | "cancelRequest">): boolean =>
  o.status === "PREPARING" && hasPendingCancelRequest(o);

/** i18n key for the buyer's cancel reason code; unknown codes read as "Other". */
export const buyerCancelReasonKey = (code: string): string =>
  code === "CHANGED_MIND" ? "sellerAction.cancelRequest.reasons.CHANGED_MIND" : "sellerAction.cancelRequest.reasons.BUYER_CANCELLED";
