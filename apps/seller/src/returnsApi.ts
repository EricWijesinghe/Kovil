import { sellerRequest } from "./api";
import type { SellerSession } from "./session";

/** Mirrors returns/api/ReturnStatus.java. */
export type ReturnStatus =
  | "REQUESTED"
  | "REJECTED"
  | "APPROVED"
  | "PICKUP_SCHEDULED"
  | "RECEIVED"
  | "COMPLETED"
  | "INSPECTION_FAILED";

export type ReturnKind = "RETURN" | "EXCHANGE";

export type ReturnReason = "SIZE_MISMATCH" | "DEFECTIVE" | "WRONG_ITEM" | "NOT_AS_DESCRIBED" | "CHANGED_MIND";

/** Mirrors integration/carrier CarrierCode. */
export type CarrierCode = "CJ_LOGISTICS" | "HANJIN" | "LOTTE" | "EPOST" | "LOGEN" | "KDEXP" | "DAESIN" | "ILYANG";

/** Mirrors returns/api/ReturnDtos.ReturnView. The seller API exposes no buyer note or photos. */
export interface SellerReturn {
  readonly id: string;
  readonly orderId: string;
  readonly sellerOrderId: string;
  readonly kind: ReturnKind;
  readonly reasonCode: ReturnReason;
  readonly qty: number;
  readonly status: ReturnStatus;
  readonly refundAmountKrw: number | null;
  readonly replacementLineId: string | null;
  readonly pickupCarrier: CarrierCode | null;
  readonly pickupTrackingNo: string | null;
  readonly requestedAt: string;
  readonly sellerId: number;
  readonly rejectReason: string | null;
  readonly helpRequestedAt: string | null;
  readonly helpEscalationDueAt: string | null;
}

/** Newest first is not guaranteed; the API returns at most 50 rows with no cursor. */
export function listSellerReturns(session: SellerSession): Promise<readonly SellerReturn[]> {
  return sellerRequest<readonly SellerReturn[]>(session, "/v1/seller/returns");
}

export function approveReturn(session: SellerSession, id: string): Promise<SellerReturn> {
  return sellerRequest<SellerReturn>(session, `/v1/seller/returns/${id}/approve`, { method: "POST" });
}

export function rejectReturn(session: SellerSession, id: string, reason: string): Promise<SellerReturn> {
  return sellerRequest<SellerReturn>(session, `/v1/seller/returns/${id}/reject`, { method: "POST", body: { reason } });
}

export function schedulePickup(
  session: SellerSession,
  id: string,
  carrier: CarrierCode,
  trackingNo: string,
): Promise<SellerReturn> {
  return sellerRequest<SellerReturn>(session, `/v1/seller/returns/${id}/pickup`, {
    method: "POST",
    body: { carrier, trackingNo },
  });
}

export function receiveReturn(session: SellerSession, id: string): Promise<SellerReturn> {
  return sellerRequest<SellerReturn>(session, `/v1/seller/returns/${id}/receive`, { method: "POST" });
}

/** passed=true completes the claim (refund for RETURN, replacement line for EXCHANGE). */
export function inspectReturn(
  session: SellerSession,
  id: string,
  passed: boolean,
  note: string | undefined,
): Promise<SellerReturn> {
  return sellerRequest<SellerReturn>(session, `/v1/seller/returns/${id}/inspection`, {
    method: "POST",
    body: { passed, note },
  });
}
