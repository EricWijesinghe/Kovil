import { sellerRequest } from "./api";
import type { SellerSession } from "./session";

/** Mirrors chat/api/ChatDtos.ThreadView. Threads are membership-scoped, so a seller sees its own buyer threads. */
export interface ChatThread {
  readonly id: string;
  readonly buyerId: number;
  readonly sellerId: number;
  readonly productId: number | null;
  readonly orderId: string | null;
  readonly lastMessageAt: string | null;
  readonly unreadCount: number;
  readonly delayedAt: string | null;
  readonly counterpartName: string;
  readonly lastMessage: string | null;
  readonly lastMessageSenderId: number | null;
}

/** Mirrors chat/api/ChatDtos.MessageView. `body` is translated for the reader; `originalBody` is set when it was. */
export interface ChatMessage {
  readonly id: string;
  readonly threadId: string;
  readonly senderId: number;
  readonly body: string;
  readonly originalBody: string | null;
  readonly createdAt: string;
}

export type ChatLang = "ko" | "en";

export function listChatThreads(session: SellerSession, lang: ChatLang): Promise<readonly ChatThread[]> {
  return sellerRequest<readonly ChatThread[]>(session, `/v1/chat/threads?lang=${lang}`);
}

export function listChatMessages(session: SellerSession, threadId: string, lang: ChatLang): Promise<readonly ChatMessage[]> {
  return sellerRequest<readonly ChatMessage[]>(session, `/v1/chat/threads/${threadId}/messages?lang=${lang}`);
}

/** The server translates the text to the buyer's language, so the seller writes in Korean. */
export function sendChatMessage(session: SellerSession, threadId: string, body: string): Promise<ChatMessage> {
  return sellerRequest<ChatMessage>(session, `/v1/chat/threads/${threadId}/messages`, { method: "POST", body: { body } });
}

export function markChatRead(session: SellerSession, threadId: string): Promise<void> {
  return sellerRequest<void>(session, `/v1/chat/threads/${threadId}/read`, { method: "POST" });
}
