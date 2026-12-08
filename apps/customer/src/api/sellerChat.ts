import { apiRequest } from "./client";

// Thread and message routes are shared by buyers and sellers. body is in the requested locale;
// originalBody is the text as written and translated says whether body differs from it.
export interface ChatMessageView {
  id: string;
  threadId: string;
  senderId: number;
  body: string;
  originalBody: string;
  translated: boolean;
  createdAt: string;
}

export type ChatLocale = "en" | "ko";

const auth = (token: string | undefined) => ({ token });
const enc = encodeURIComponent;

// Sellers read buyer messages in Korean by default.
export const listChatMessages = (token: string | undefined, threadId: string, locale: ChatLocale = "ko") =>
  apiRequest<ChatMessageView[]>(`/v1/chat/threads/${enc(threadId)}/messages?locale=${locale}`, auth(token));

export const sendChatMessage = (token: string | undefined, threadId: string, body: string) =>
  apiRequest<ChatMessageView>(`/v1/chat/threads/${enc(threadId)}/messages`, { method: "POST", body: { body }, ...auth(token) });
