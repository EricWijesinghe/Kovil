import type { ChatMessageView } from "../api/sellerChat";

export const CHAT_BODY_MAX = 2000;

/** Frequent seller replies shown as chips above the composer (screen s-chat, S-25). */
export const FREQUENT_REPLY_KEYS = [
  "sellerChat.frequent.restockDate",
  "sellerChat.frequent.measurement",
  "sellerChat.frequent.shipDate",
  "sellerChat.frequent.exchangeHow",
] as const;

/** Buyer messages arrive translated into Korean; the original is kept and shown on request. */
export const SELLER_READER_LANG = "ko";

/** The bubble text: the original when the seller asked for it and it exists, otherwise the shown text. */
export const bubbleText = (message: Pick<ChatMessageView, "body" | "originalBody">, showOriginal: boolean): string =>
  showOriginal && message.originalBody !== null ? message.originalBody : message.body;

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
