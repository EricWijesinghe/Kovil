import type { ChatMessageView } from "../api/sellerChat";
import { bubbleSide } from "../seller/chat";

/** Kovil support takes over a buyer thread when the seller has not replied for this long (C-34). */
export const SELLER_REPLY_WINDOW_MS = 24 * 60 * 60 * 1000;

/**
 * True when the buyer has the last word and it is a full window old. Two parties only, so the
 * latest message being the buyer's means no seller reply has come since.
 * shortcut: counts calendar hours, not the 24 business hours of the design; add a business-day calendar before launch.
 */
export function isSellerReplyDelayed(messages: ChatMessageView[], buyerId: string, now: number): boolean {
  const latest = messages[messages.length - 1];
  if (!latest || bubbleSide(latest, buyerId) !== "own") return false;
  return now - Date.parse(latest.createdAt) >= SELLER_REPLY_WINDOW_MS;
}

/** Original text is only offered when the server says the shown text is a translation. */
export const canShowOriginal = (message: Pick<ChatMessageView, "translated" | "originalBody" | "body">): boolean =>
  message.translated && message.originalBody !== message.body;
