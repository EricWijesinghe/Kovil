import { apiRequest } from "./client";

// Mirrors backend ChatDtos.MessageView (not in openapi.yaml yet); thread and message routes are shared with buyers.
export interface ChatMessageView {
  id: string;
  threadId: string;
  senderId: number;
  /** Original text as typed by the sender. */
  body: string;
  createdAt: string;
  /** Translation for the other party (null when none); translatedLocale is "en" or "ko". */
  translatedBody: string | null;
  translatedLocale: string | null;
}

const auth = (token: string | undefined) => ({ token });
const enc = encodeURIComponent;

export const listChatMessages = (token: string | undefined, threadId: string) =>
  apiRequest<ChatMessageView[]>(`/v1/chat/threads/${enc(threadId)}/messages`, auth(token));

export const sendChatMessage = (token: string | undefined, threadId: string, body: string) =>
  apiRequest<ChatMessageView>(`/v1/chat/threads/${enc(threadId)}/messages`, { method: "POST", body: { body }, ...auth(token) });
