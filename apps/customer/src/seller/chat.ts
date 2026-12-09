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

/** Sellers read the thread in Korean; the server translates buyer text into this language (C-32). */
export const SELLER_READING_LANG = "ko";

/**
 * Text for one bubble. The server has translated the text for the seller and keeps the original in
 * originalBody; own messages are never translated, so they show as typed.
 */
export const bubbleText = (
  m: Pick<ChatMessageView, "body" | "senderId" | "originalBody">,
  sellerId: string,
): { text: string; original: string | null } => ({
  text: m.body,
  original: bubbleSide(m, sellerId) === "own" ? null : m.originalBody,
});
