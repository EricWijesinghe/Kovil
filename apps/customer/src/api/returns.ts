import { apiRequest } from "./client";
import { newIdempotencyKey } from "./commerce";

// Shapes follow packages/api/openapi.yaml (ReturnView, ReturnRequestCreate, ShipmentView).
export type ReturnKind = "RETURN" | "EXCHANGE";
export type ReturnReason = "SIZE_MISMATCH" | "DEFECTIVE" | "WRONG_ITEM" | "NOT_AS_DESCRIBED" | "CHANGED_MIND";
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
}

export interface ReturnRequestCreate {
  orderLineId: string;
  kind: ReturnKind;
  reasonCode: ReturnReason;
  qty: number;
  /** Variant public id; EXCHANGE only. */
  exchangeSkuId?: string | undefined;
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

export const listMyOrderShipments = (token: string, orderId: string) =>
  apiRequest<ShipmentView[]>(`/v1/orders/${encodeURIComponent(orderId)}/shipments`, { token });
