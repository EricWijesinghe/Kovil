import type { ApiClient } from "../api/client";

// Shape follows ChatEscalationView (backend com.kovil.chat.api). Instants arrive as ISO strings.
export interface ChatEscalation {
  threadId: string;
  buyerId: number;
  sellerId: number;
  replyDueAt: string | null;
  delayedAt: string;
  lastMessageAt: string | null;
}

// Shape follows ChatDtos.MessageView. Staff read only; sending as staff is not in the MVP API.
export interface ChatMessage {
  id: string;
  threadId: string;
  senderId: number;
  body: string;
  createdAt: string;
}

// Shape follows SellerContactView (seller module). phone is the seller's alimtalk contact, null if unset.
export interface SellerContact {
  userId: number;
  phone: string | null;
}

/** Admin escalation queue and staff join. The server enforces chat:escalation:read on every call. */
export const createChatEscalationApi = (client: ApiClient) => ({
  list: () => client.get<ChatEscalation[]>("/v1/admin/chat/escalations"),
  messages: (threadId: string) => client.get<ChatMessage[]>(`/v1/admin/chat/escalations/${threadId}/messages`),
  sellerContact: (sellerId: number) => client.get<SellerContact>(`/v1/admin/sellers/${sellerId}/contact`),
});

export type ChatEscalationApi = ReturnType<typeof createChatEscalationApi>;
