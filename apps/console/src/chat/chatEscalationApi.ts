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

/** One thread message as the admin sees it: raw text, no translation (C-34). */
export interface EscalatedMessage {
  id: string;
  senderId: number;
  body: string;
  fromAdmin: boolean;
  createdAt: string;
}

/** Admin escalation queue and the admin join. The server enforces the permission on every call. */
export const createChatEscalationApi = (client: ApiClient) => ({
  list: () => client.get<ChatEscalation[]>("/v1/admin/chat/escalations"),
  messages: (threadId: string) =>
    client.get<EscalatedMessage[]>(`/v1/admin/chat/escalations/${encodeURIComponent(threadId)}/messages`),
  reply: (threadId: string, body: string) =>
    client.send<EscalatedMessage>("POST", `/v1/admin/chat/escalations/${encodeURIComponent(threadId)}/messages`, { body }),
});

export type ChatEscalationApi = ReturnType<typeof createChatEscalationApi>;
