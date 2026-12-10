import type { ApiClient } from "../api/client";

// Shape follows ChatEscalationView (backend com.kovil.chat.api). Instants arrive as ISO strings.
export interface ChatEscalation {
  threadId: string;
  buyerId: number;
  sellerId: number;
  replyDueAt: string | null;
  delayedAt: string;
  lastMessageAt: string | null;
  sellerPublicId: string | null;
}

/** Shape follows MessageView: body is the reader's text, originalBody is kept when translated. */
export interface ChatMessage {
  id: string;
  threadId: string;
  senderId: number;
  body: string;
  originalBody: string | null;
  photos: { mediaId: string; url: string | null }[];
  createdAt: string;
  /** True for a KOVIL 고객센터 reply; the staff identity is not shown. */
  fromAdmin: boolean;
}

/** Admin escalation queue and read-only chat history. The server enforces chat:escalation:read on every call. */
export const createChatEscalationApi = (client: ApiClient) => ({
  list: () => client.get<ChatEscalation[]>("/v1/admin/chat/escalations"),
  threadMessages: (threadId: string, lang: string) =>
    client.get<ChatMessage[]>(`/v1/admin/chat/escalations/${threadId}/messages`, { lang }),
  orderMessages: (orderId: string, lang: string) => client.get<ChatMessage[]>(`/v1/admin/chat/orders/${orderId}/messages`, { lang }),
  /** A-16 staff reply as KOVIL 고객센터. Admin reply endpoint; the server enforces chat:admin:write and audits it. */
  replyAsStaff: (threadId: string, body: string) =>
    client.send<ChatMessage>("POST", `/v1/admin/chat/escalations/${threadId}/messages`, { body }),
});

export type ChatEscalationApi = ReturnType<typeof createChatEscalationApi>;
