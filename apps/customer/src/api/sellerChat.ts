import { apiRequest } from "./client";

// Mirrors backend ChatDtos. Thread and message routes are shared by buyers and sellers.
export interface ChatMessageView {
  id: string;
  threadId: string;
  senderId: number;
  /** Text to show; translated for the reader when originalBody is set (C-32). */
  body: string;
  /** Source text when body is a translation; null otherwise. */
  originalBody: string | null;
  /** Posted by a Kovil admin after joining the thread (S-30 / C-34); shown with the admin label. */
  fromAdmin?: boolean;
  /** Photos in display order (C-33); url is a short-lived signed GET, null while not READY. */
  photos: ChatPhotoView[];
  createdAt: string;
  /** Kovil admin reply in an escalated thread (C-34): shown with the black Kovil label. */
  fromAdmin: boolean;
}

export interface ChatPhotoView {
  mediaId: string;
  url: string | null;
}

export interface ChatThreadView {
  id: string;
  buyerId: number;
  sellerId: number;
  productId: number | null;
  orderId: string | null;
  lastMessageAt: string | null;
  unreadCount: number;
  /** Set when the seller missed the 24-business-hour reply; Kovil is contacting the seller (C-34). */
  delayedAt: string | null;
  /** Seller shop name for a buyer, buyer display name for a seller. */
  counterpartName: string | null;
  /** Newest message text, translated for the reader (C-32); null for an empty thread. */
  lastMessage: string | null;
  lastMessageSenderId: number | null;
}

const auth = (token: string | undefined) => ({ token });
const enc = encodeURIComponent;

export const listChatThreads = (token: string | undefined, lang?: string) =>
  apiRequest<ChatThreadView[]>(`/v1/chat/threads${lang ? `?lang=${enc(lang)}` : ""}`, auth(token));

export const markChatRead = (token: string | undefined, threadId: string) =>
  apiRequest<void>(`/v1/chat/threads/${enc(threadId)}/read`, { method: "POST", ...auth(token) });

export const listChatMessages = (token: string | undefined, threadId: string, lang?: string) =>
  apiRequest<ChatMessageView[]>(`/v1/chat/threads/${enc(threadId)}/messages${lang ? `?lang=${enc(lang)}` : ""}`, auth(token));

export const sendChatMessage = (token: string | undefined, threadId: string, body: string, photoMediaIds: string[] = []) =>
  apiRequest<ChatMessageView>(`/v1/chat/threads/${enc(threadId)}/messages`, {
    method: "POST",
    body: { body, photoIds: photoMediaIds },
    ...auth(token),
  });

/** Opens (or re-opens) the buyer-seller thread; an order id ties the thread to that order (claim chat, C-31). */
export const openChatThread = (token: string | undefined, sellerId: number, productId?: number, orderId?: string) =>
  apiRequest<ChatThreadView>("/v1/chat/threads", { method: "POST", body: { sellerId, productId, orderId }, ...auth(token) });

// Mirrors openapi.yaml QuickReplyView (S-26): the seller's saved replies, owner-scoped.
export interface QuickReplyView {
  id: string;
  body: string;
  createdAt: string;
}

export const listQuickReplies = (token: string | undefined) =>
  apiRequest<QuickReplyView[]>("/v1/seller/quick-replies", auth(token));

export const addQuickReply = (token: string | undefined, body: string) =>
  apiRequest<QuickReplyView>("/v1/seller/quick-replies", { method: "POST", body: { body }, ...auth(token) });

export const deleteQuickReply = (token: string | undefined, id: string) =>
  apiRequest<void>(`/v1/seller/quick-replies/${enc(id)}`, { method: "DELETE", ...auth(token) });
