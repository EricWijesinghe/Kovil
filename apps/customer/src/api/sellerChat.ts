import { apiRequest } from "./client";

// Chat client shared by buyers and sellers. Mirrors backend com.kovil.chat.api.ChatDtos (not in openapi.yaml yet).
export interface ChatMessageView {
  id: string;
  threadId: string;
  senderId: number;
  body: string;
  /** Copy in the other party's language, or null when none exists (the reader then sees body). */
  translatedBody: string | null;
  createdAt: string;
}

export interface ChatProductCard {
  id: string;
  title: string;
  imageUrl: string | null;
}

export interface ChatThreadView {
  id: string;
  buyerId: number;
  sellerId: number;
  sellerName: string | null;
  product: ChatProductCard | null;
  orderId: string | null;
  /** Viewer's own text as written, the other side's text translated when a copy exists. */
  lastMessage: string | null;
  lastMessageAt: string | null;
  unreadCount: number;
}

const auth = (token: string | undefined) => ({ token });
const enc = encodeURIComponent;

export const listChatThreads = (token: string | undefined) =>
  apiRequest<ChatThreadView[]>("/v1/chat/threads", auth(token));

/** Opens (or re-opens) the chat with the seller of a product; the product becomes the pinned card. An order id ties the chat to that order (claims). */
export const openChatThread = (token: string | undefined, productId: string, orderId?: string) =>
  apiRequest<ChatThreadView>("/v1/chat/threads", { method: "POST", body: { productId, orderId }, ...auth(token) });

export const listChatMessages = (token: string | undefined, threadId: string) =>
  apiRequest<ChatMessageView[]>(`/v1/chat/threads/${enc(threadId)}/messages`, auth(token));

export const sendChatMessage = (token: string | undefined, threadId: string, body: string) =>
  apiRequest<ChatMessageView>(`/v1/chat/threads/${enc(threadId)}/messages`, { method: "POST", body: { body }, ...auth(token) });

export const markChatRead = (token: string | undefined, threadId: string) =>
  apiRequest<void>(`/v1/chat/threads/${enc(threadId)}/read`, { method: "POST", ...auth(token) });
