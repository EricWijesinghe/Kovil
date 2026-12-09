import type { ApiClient } from "./client";

export const RETURN_STATUSES = [
  "REQUESTED", "REJECTED", "APPROVED", "PICKUP_SCHEDULED", "RECEIVED", "COMPLETED", "INSPECTION_FAILED",
] as const;
export type ReturnStatus = (typeof RETURN_STATUSES)[number];

export const RETURN_KINDS = ["RETURN", "EXCHANGE"] as const;
export type ReturnKind = (typeof RETURN_KINDS)[number];

export type ReturnReason = "SIZE_MISMATCH" | "DEFECTIVE" | "WRONG_ITEM" | "NOT_AS_DESCRIBED" | "CHANGED_MIND";
export type CarrierCode = "CJ_LOGISTICS" | "HANJIN" | "LOTTE" | "EPOST" | "LOGEN";

/** Mirrors openapi.yaml ReturnView. Buyer ids and photo keys are never sent to console. */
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
  rejectReason?: string | null;
  helpRequestedAt?: string | null;
  helpEscalationDueAt?: string | null;
  replacementLineId: string | null;
  pickupCarrier: CarrierCode | null;
  pickupTrackingNo: string | null;
  requestedAt: string;
}

export interface ReturnFilter {
  status?: ReturnStatus | undefined;
  kind?: ReturnKind | undefined;
}

/** Read-only oversight calls; the server enforces admin:return:read. */
export const createReturnsApi = (client: ApiClient) => ({
  list: (filter: ReturnFilter = {}) =>
    client.get<ReturnView[]>("/v1/admin/returns", { status: filter.status, kind: filter.kind }),
  detail: (id: string) => client.get<ReturnView>(`/v1/admin/returns/${id}`),
});

export type ReturnsApi = ReturnType<typeof createReturnsApi>;
