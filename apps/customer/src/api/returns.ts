import { apiRequest } from "./client";
import { newIdempotencyKey } from "./commerce";

// Shapes follow packages/api/openapi.yaml (ReturnView, ReturnRequestCreate, ShipmentView).
export type ReturnKind = "RETURN" | "EXCHANGE";
export type ReturnReason = "SIZE_MISMATCH" | "DEFECTIVE" | "WRONG_ITEM" | "NOT_AS_DESCRIBED" | "CHANGED_MIND" | "ARRIVED_LATE";
export type ReturnStatus =
  | "REQUESTED" | "REJECTED" | "APPROVED" | "PICKUP_SCHEDULED" | "RECEIVED" | "COMPLETED" | "INSPECTION_FAILED";

export interface ReturnView {
  id: string;
  orderId: string;
  sellerOrderId: string;
  orderLineId: string;
  kind: ReturnKind;
  reasonCode: ReturnReason;
  qty: number;
  status: ReturnStatus;
  refundAmountKrw: number | null;
  replacementLineId: string | null;
  pickupCarrier: string | null;
  pickupTrackingNo: string | null;
  requestedAt: string;
  sellerId: number;
  rejectReason: string | null;
  helpRequestedAt: string | null;
  helpEscalationDueAt: string | null;
  returnAddress: string | null;
  returnFeeKrw: number | null;
  /** Replacement waybill the seller entered after a passed exchange inspection (S-29). */
  exchangeCarrier: string | null;
  exchangeTrackingNo: string | null;
  exchangeShippedAt: string | null;
}

export interface ReturnRequestCreate {
  orderLineId: string;
  kind: ReturnKind;
  reasonCode: ReturnReason;
  qty: number;
  /** Variant public id; EXCHANGE only. */
  exchangeSkuId?: string | undefined;
  /** Evidence photos: RETURN media uploads, READY before use (C-33). */
  photoMediaIds?: string[] | undefined;
  /** Buyer's optional "Tell us more" note (max 500). */
  reasonNote?: string | undefined;
  /** Required for a RETURN of a virtual-account order (ReturnQuote.refundAccountRequired). */
  refundAccount?: RefundAccountDraft | undefined;
}

/** Buyer bank account a virtual-account refund is sent to. Mirrors RefundAccountBody in openapi. */
export interface RefundAccountDraft {
  bankCode: string;
  accountNumber: string;
  holderName: string;
}

export interface ShipmentView {
  id: string;
  carrier: string;
  trackingNo: string;
  status: string;
  deliveredAt: string | null;
}

export const listMyOrderReturns = (token: string, orderId: string) =>
  apiRequest<ReturnView[]>(`/v1/orders/${encodeURIComponent(orderId)}/returns`, { token });

/** POST creates a money-adjacent record, so it carries an Idempotency-Key. */
export const requestReturn = (token: string, orderId: string, input: ReturnRequestCreate) =>
  apiRequest<ReturnView>(`/v1/orders/${encodeURIComponent(orderId)}/returns`, {
    method: "POST", token, body: input, idempotencyKey: newIdempotencyKey(),
  });

export const getMyReturn = (token: string, id: string) =>
  apiRequest<ReturnView>(`/v1/returns/${encodeURIComponent(id)}`, { token });

/** Asks Kovil to join a rejected claim. Idempotent on the server; the first request starts the timer. */
export const requestReturnHelp = (token: string, id: string) =>
  apiRequest<ReturnView>(`/v1/returns/${encodeURIComponent(id)}/help`, {
    method: "POST", token, idempotencyKey: newIdempotencyKey(),
  });

export const listMyOrderShipments = (token: string, orderId: string) =>
  apiRequest<ShipmentView[]>(`/v1/orders/${encodeURIComponent(orderId)}/shipments`, { token });

/** Breakdown of a return refund (ADR-MRP-1 rev.1). Mirrors ReturnQuoteView in packages/api/openapi.yaml. */
export interface ReturnQuote {
  orderId: string;
  lines: { orderLineId: string; qty: number; unitPriceKrw: number; grossKrw: number }[];
  grossKrw: number;
  coupons: { couponId: string; funding: "PLATFORM" | "SELLER"; recoveredKrw: number; withdrawn: boolean }[];
  couponRecoveryKrw: number;
  couponBenefitAdjustedKrw: number;
  points: { earnClawbackKrw: number; spendRestoreKrw: number };
  shippingKrw: number;
  refundKrw: number;
  refundAccountRequired: boolean;
}

/** Read-only quote; the refund completion uses the same computation, so these numbers are the refund. */
export const getReturnQuote = (token: string, orderId: string, lineId: string, qty: number, reason?: ReturnReason) => {
  const params = new URLSearchParams({ lines: `${lineId}:${qty}` });
  if (reason) params.set("reason", reason);
  return apiRequest<ReturnQuote>(`/v1/orders/${encodeURIComponent(orderId)}/returns/quote?${params.toString()}`, { token });
};
