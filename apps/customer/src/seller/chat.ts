import type { ChatMessageView } from "../api/sellerChat";

export const CHAT_BODY_MAX = 2000;
export const QUICK_REPLY_MAX = 500;
export const QUICK_REPLY_LIMIT = 20;

/** Frequent seller replies (prototype s-chat chips). Each id maps to sellerChat.chip.<id> and sellerChat.reply.<id>. */
export const FREQUENT_REPLY_IDS = ["restock", "measure", "shipping", "exchange"] as const;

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

/** Adds a frequent reply after what the seller already typed, so a chip never erases the draft. */
export function appendReply(draft: string, reply: string): string {
  const kept = draft.trimEnd();
  return kept.length === 0 ? reply : `${kept}\n${reply}`;
}

/** Returns an i18n key when a saved reply cannot be stored; null when valid. */
export function validateQuickReply(body: string, savedCount: number): string | null {
  const v = body.trim();
  if (v.length === 0) return "sellerChat.quickReplies.errors.required";
  if (v.length > QUICK_REPLY_MAX) return "sellerChat.quickReplies.errors.tooLong";
  if (savedCount >= QUICK_REPLY_LIMIT) return "sellerChat.quickReplies.errors.limit";
  return null;
}

/** Speech-bubble side: the seller's own messages sit on the right, buyer messages on the left. */
export const bubbleSide = (message: Pick<ChatMessageView, "senderId">, sellerId: string): "own" | "other" =>
  String(message.senderId) === sellerId ? "own" : "other";

/** Sellers read buyer chat in Korean (spec S-25); the backend translates into this reader locale. */
export const SELLER_CHAT_LANG = "ko";

/** Text for one bubble: the translation by default, the source text when the seller toggles it. */
export const bubbleText = (message: Pick<ChatMessageView, "body" | "originalBody">, showOriginal: boolean): string =>
  showOriginal && message.originalBody ? message.originalBody : message.body;
