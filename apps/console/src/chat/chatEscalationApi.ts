import type { ApiClient } from "../api/client";

// Shape follows ChatEscalationView (backend com.kovil.chat.api). Instants arrive as ISO strings.
export interface ChatEscalation {
  threadId: string;
  buyerId: number;
  sellerId: number;
  replyDueAt: string | null;
  delayedAt: string;
  lastMessageAt: string | null;
  /** True once a Kovil admin has joined; the join button is replaced by a badge. */
  adminJoined: boolean;
}

/** Admin escalation queue. The server enforces chat:escalation:read on every call. */
export const createChatEscalationApi = (client: ApiClient) => ({
  list: () => client.get<ChatEscalation[]>("/v1/admin/chat/escalations"),
  /** Joins the thread as Kovil admin; the seller gets an AlimTalk and sees the "Kovil admin" label (S-30). */
  join: (threadId: string) => client.send<void>("POST", `/v1/admin/chat/threads/${encodeURIComponent(threadId)}/join`),
});

export type ChatEscalationApi = ReturnType<typeof createChatEscalationApi>;
