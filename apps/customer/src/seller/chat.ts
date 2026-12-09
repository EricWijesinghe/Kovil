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

/**
 * Text for one bubble. The seller reads buyer messages in Korean; the original is shown on tap.
 * Own messages always show as typed.
 */
export const bubbleText = (
  m: Pick<ChatMessageView, "body" | "senderId" | "translatedBody">,
  sellerId: string,
): { text: string; original: string | null } => {
  if (bubbleSide(m, sellerId) === "own" || !m.translatedBody) return { text: m.body, original: null };
  return { text: m.translatedBody, original: m.body };
};
