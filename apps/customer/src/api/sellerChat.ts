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
