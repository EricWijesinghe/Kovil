import type { ApiClient } from "./client";

// Shapes follow ChatEscalationView / MessageView (com.kovil.chat.api) and ReturnView / DiscretionaryRefundView
// (com.kovil.returns.api), as apps/console/src/chat and src/claims use them.
export interface ChatEscalation {
  threadId: string;
  buyerId: number;
  sellerId: number;
  replyDueAt: string | null;
  delayedAt: string;
  lastMessageAt: string | null;
  sellerPublicId: string | null;
}

export interface ChatMessage {
  id: string;
  threadId: string;
  senderId: number;
  body: string;
  originalBody: string | null;
  photos: { mediaId: string; url: string | null }[];
  createdAt: string;
}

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

export const createCsApi = (api: ApiClient) => ({
  escalations: () => api.get<ChatEscalation[]>("/v1/admin/chat/escalations"),
  threadMessages: (threadId: string, lang: string) =>
    api.get<ChatMessage[]>(`/v1/admin/chat/escalations/${encodeURIComponent(threadId)}/messages`, { lang }),
  /** KOVIL 고객센터 joins the escalated thread; both sides read it in their own language. */
  reply: (threadId: string, body: string) =>
    api.send<ChatMessage>("POST", `/v1/admin/chat/escalations/${encodeURIComponent(threadId)}/messages`, {
      body,
    }),
  orderMessages: (orderId: string, lang: string) =>
    api.get<ChatMessage[]>(`/v1/admin/chat/orders/${encodeURIComponent(orderId)}/messages`, { lang }),

  helpClaims: () =>
    api.get<ReturnClaim[]>("/v1/admin/returns", { status: "REJECTED", helpRequested: "true" }),
  claim: (returnId: string) => api.get<ReturnClaim>(`/v1/admin/returns/${encodeURIComponent(returnId)}`),
  /** Nothing is refunded until finance approves (A-16). */
  requestDiscretionary: (returnId: string, amountKrw: number, reason: string) =>
    api.send<DiscretionaryRefund>(
      "POST",
      `/v1/admin/returns/${encodeURIComponent(returnId)}/discretionary-refunds`,
      { amountKrw, reason },
    ),
});

export type CsApi = ReturnType<typeof createCsApi>;
