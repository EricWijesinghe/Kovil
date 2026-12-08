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

/** Admin escalation queue. The server enforces chat:escalation:read on every call. */
export const createChatEscalationApi = (client: ApiClient) => ({
  list: () => client.get<ChatEscalation[]>("/v1/admin/chat/escalations"),
});

export type ChatEscalationApi = ReturnType<typeof createChatEscalationApi>;
