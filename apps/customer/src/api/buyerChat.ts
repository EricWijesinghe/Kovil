import { apiRequest } from "./client";

// Buyer side of the shared chat routes (message list and send live in sellerChat.ts).
export interface ChatThreadView {
  id: string;
  buyerId: number;
  sellerId: number;
  productId: number | null;
  orderId: string | null;
  lastMessageAt: string | null;
  unreadCount: number;
}

const auth = (token: string) => ({ token });

export const listChatThreads = (token: string) =>
  apiRequest<ChatThreadView[]>("/v1/chat/threads", auth(token));

/** Opens (or re-opens) the thread with the product's seller. The product public id fixes the seller. */
export const openChatThread = (token: string, productId: string) =>
  apiRequest<ChatThreadView>("/v1/chat/threads", { method: "POST", body: { productId }, ...auth(token) });

export const markChatThreadRead = (token: string, threadId: string) =>
  apiRequest<void>(`/v1/chat/threads/${encodeURIComponent(threadId)}/read`, { method: "POST", ...auth(token) });
