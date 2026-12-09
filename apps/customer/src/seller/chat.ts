import type { ChatMessageView } from "../api/sellerChat";

export const CHAT_BODY_MAX = 2000;

/** Frequent seller replies (prototype s-chat chips). Each id maps to sellerChat.chip.<id> and sellerChat.reply.<id>. */
export const FREQUENT_REPLY_IDS = ["restock", "measure", "shipping", "exchange"] as const;

/** Returns an i18n key when the reply cannot be sent; null when valid. Blank replies never reach the API. */
export function validateReplyBody(body: string): string | null {
  const v = body.trim();
  if (v.length === 0) return "sellerChat.errors.bodyRequired";
  if (v.length > CHAT_BODY_MAX) return "sellerChat.errors.bodyTooLong";
  return null;
}

/** Adds a frequent reply after what the seller already typed, so a chip never erases the draft. */
export function appendReply(draft: string, reply: string): string {
  const kept = draft.trimEnd();
  return kept.length === 0 ? reply : `${kept}\n${reply}`;
}

/** Speech-bubble side: the seller's own messages sit on the right, buyer messages on the left. */
export const bubbleSide = (message: Pick<ChatMessageView, "senderId">, sellerId: string): "own" | "other" =>
  String(message.senderId) === sellerId ? "own" : "other";
