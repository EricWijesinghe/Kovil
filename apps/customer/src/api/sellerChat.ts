import { apiRequest } from "./client";

// Mirrors openapi.yaml ChatDtos.MessageView; thread and message routes are shared with buyers.
export interface ChatMessageView {
  id: string;
  threadId: string;
  senderId: number;
  body: string;
  createdAt: string;
  /** True when the sender is the Kovil admin who joined this thread (S-30). */
  fromAdmin: boolean;
}

const auth = (token: string | undefined) => ({ token });
const enc = encodeURIComponent;

export const listChatMessages = (token: string | undefined, threadId: string) =>
  apiRequest<ChatMessageView[]>(`/v1/chat/threads/${enc(threadId)}/messages`, auth(token));

export const sendChatMessage = (token: string | undefined, threadId: string, body: string) =>
  apiRequest<ChatMessageView>(`/v1/chat/threads/${enc(threadId)}/messages`, { method: "POST", body: { body }, ...auth(token) });
