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

/** Kovil admin messages carry a black label so the seller and buyer can tell them apart (S-30). */
export const ADMIN_LABEL_KEY = "chat.adminLabel";
export const isAdminMessage = (message: Pick<ChatMessageView, "fromAdmin">): boolean => message.fromAdmin === true;

/** Speech-bubble side: the seller's own messages sit on the right, buyer messages on the left. */
export const bubbleSide = (message: Pick<ChatMessageView, "senderId">, sellerId: string): "own" | "other" =>
  String(message.senderId) === sellerId ? "own" : "other";

/** Sellers read buyer chat in Korean (spec S-25); the backend translates into this reader locale. */
export const SELLER_CHAT_LANG = "ko";

/** Text for one bubble: the translation by default, the source text when the seller toggles it. */
export const bubbleText = (message: Pick<ChatMessageView, "body" | "originalBody">, showOriginal: boolean): string =>
  showOriginal && message.originalBody ? message.originalBody : message.body;
