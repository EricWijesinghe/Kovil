import type { ChatMessageView } from "../api/sellerChat";

export const CHAT_BODY_MAX = 2000;

/** Frequent seller replies shown as chips above the composer (screen Seller mobile chat thread). */
export const FREQUENT_REPLY_KEYS = [
  "sellerChat.frequent.shipToday",
  "sellerChat.frequent.checkOption",
  "sellerChat.frequent.thanks",
] as const;

/** Returns an i18n key when the reply cannot be sent; null when valid. Blank replies never reach the API. */
export function validateReplyBody(body: string): string | null {
  const v = body.trim();
  if (v.length === 0) return "sellerChat.errors.bodyRequired";
  if (v.length > CHAT_BODY_MAX) return "sellerChat.errors.bodyTooLong";
  return null;
}

/** Speech-bubble side: the seller's own messages sit on the right, buyer messages on the left. */
export const bubbleSide = (message: Pick<ChatMessageView, "senderId">, sellerId: string): "own" | "other" =>
  String(message.senderId) === sellerId ? "own" : "other";

/** i18n key of the "Kovil admin" label shown above an admin's message (S-30); null otherwise. */
export const senderLabelKey = (message: Pick<ChatMessageView, "fromAdmin">): string | null =>
  message.fromAdmin ? "sellerChat.adminLabel" : null;

/** True once a Kovil admin has joined, i.e. any message in the thread came from one. */
export const hasAdminJoined = (messages: ReadonlyArray<Pick<ChatMessageView, "fromAdmin">>): boolean =>
  messages.some((m) => m.fromAdmin);
