import type { ChatMessageView } from "../api/sellerChat";
import { bubbleSide } from "../seller/chat";

/** Kovil support takes over a buyer thread when the seller has not replied for this long (C-34). */
export const SELLER_REPLY_WINDOW_MS = 24 * 60 * 60 * 1000;

/**
 * True when the buyer's latest message has gone a full window with no seller reply after it.
 * shortcut: counts calendar hours, not the 24 business hours of the design; add a business-day calendar before launch.
 */
export function isSellerReplyDelayed(messages: ChatMessageView[], buyerId: string, now: number): boolean {
  let lastBuyer: ChatMessageView | undefined;
  for (let i = messages.length - 1; i >= 0; i -= 1) {
    if (bubbleSide(messages[i], buyerId) === "own") {
      lastBuyer = messages[i];
      break;
    }
    if (bubbleSide(messages[i], buyerId) === "other") return false;
  }
  if (!lastBuyer) return false;
  return now - Date.parse(lastBuyer.createdAt) >= SELLER_REPLY_WINDOW_MS;
}

/** Original text is only offered when the server says the shown text is a translation. */
export const canShowOriginal = (message: Pick<ChatMessageView, "translated" | "originalBody" | "body">): boolean =>
  message.translated && message.originalBody !== message.body;
