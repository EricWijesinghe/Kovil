import type { ApiClient } from "../api/client";

// Shapes follow ReturnView and DiscretionaryRefundView (backend com.kovil.returns.api). Instants are ISO strings.
export interface ReturnClaim {
  id: string;
  orderId: string;
  sellerOrderId: string;
  kind: "RETURN" | "EXCHANGE";
  reasonCode: string;
  qty: number;
  status: string;
  refundAmountKrw: number | null;
  requestedAt: string;
  sellerId: number;
  rejectReason: string | null;
  helpRequestedAt: string | null;
  helpEscalationDueAt: string | null;
  /** Detail view only (null in the queue list). */
  photoCount: number | null;
  /** Masked buyer name, e.g. "홍**". Full name is not returned. */
  buyerNameMasked: string | null;
}

export type DiscretionaryStatus = "PENDING" | "APPROVED" | "REJECTED";

export interface DiscretionaryRefund {
  id: string;
  returnId: string;
  orderId: string;
  amountKrw: number;
  reason: string;
  status: DiscretionaryStatus;
  requestedBy: number;
  requestedAt: string;
  decidedAt: string | null;
  decisionNote: string | null;
}

/** Help-request claim mediation (A-16). The server enforces each permission on every call. */
export const createClaimApi = (client: ApiClient) => ({
  helpClaims: () => client.get<ReturnClaim[]>("/v1/admin/returns", { status: "REJECTED", helpRequested: "true" }),
  claim: (returnId: string) => client.get<ReturnClaim>(`/v1/admin/returns/${returnId}`),
  requestDiscretionary: (returnId: string, body: { amountKrw: number; reason: string }) =>
    client.send<DiscretionaryRefund>("POST", `/v1/admin/returns/${returnId}/discretionary-refunds`, body),
  pendingRefunds: () => client.get<DiscretionaryRefund[]>("/v1/admin/discretionary-refunds", { status: "PENDING" }),
  approve: (id: string, note?: string) => client.send<DiscretionaryRefund>("POST", `/v1/admin/discretionary-refunds/${id}/approve`, { note }),
  /** A-16 판매자 의견 요청: the server notifies the seller and audits the request. */
  askSellerOpinion: (returnId: string) => client.send<void>("POST", `/v1/admin/returns/${returnId}/seller-opinion`),
  reject: (id: string, note?: string) => client.send<DiscretionaryRefund>("POST", `/v1/admin/discretionary-refunds/${id}/reject`, { note }),
});

export type ClaimApi = ReturnType<typeof createClaimApi>;
