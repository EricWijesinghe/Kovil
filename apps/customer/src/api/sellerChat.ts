import { apiRequest } from "./client";

// Mirrors openapi.yaml ChatDtos.MessageView; thread and message routes are shared with buyers.
export interface ChatMessageView {
  id: string;
  threadId: string;
  senderId: number;
  body: string;
  createdAt: string;
}

const auth = (token: string | undefined) => ({ token });
const enc = encodeURIComponent;

export const listChatMessages = (token: string | undefined, threadId: string) =>
  apiRequest<ChatMessageView[]>(`/v1/chat/threads/${enc(threadId)}/messages`, auth(token));

export const sendChatMessage = (token: string | undefined, threadId: string, body: string) =>
  apiRequest<ChatMessageView>(`/v1/chat/threads/${enc(threadId)}/messages`, { method: "POST", body: { body }, ...auth(token) });

export interface ChatThreadView {
  id: string;
}

/** Opens the buyer-seller thread for an order, or returns the existing one (the server dedupes per pair). */
export const openChatThread = (token: string | undefined, sellerId: number, orderId: string) =>
  apiRequest<ChatThreadView>("/v1/chat/threads", { method: "POST", body: { sellerId, orderId }, ...auth(token) });
