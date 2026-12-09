import { CHAT_BODY_MAX } from "../seller/chat";
import type { ChatThreadView } from "../api/sellerChat";

/** C-33: a message carries at most five photos. */
export const MAX_CHAT_PHOTOS = 5;

/** Returns an i18n key when the draft cannot be sent; null when valid. Photo-only messages are allowed. */
export function validateBuyerDraft(body: string, photoCount: number): string | null {
  const text = body.trim();
  if (photoCount > MAX_CHAT_PHOTOS) return "buyerChat.errors.tooManyPhotos";
  if (text.length === 0 && photoCount === 0) return "buyerChat.errors.empty";
  if (text.length > CHAT_BODY_MAX) return "buyerChat.errors.tooLong";
  return null;
}

/** C-34: the seller missed the reply window and Kovil took over. */
export const isEscalated = (thread: Pick<ChatThreadView, "delayedAt">): boolean => thread.delayedAt !== null;

/** Chat list row: the first letter of the other party's name stands in for the seller logo. */
export const counterpartInitial = (name: string): string => name.trim().slice(0, 1).toUpperCase();
