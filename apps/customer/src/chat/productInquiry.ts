import { apiRequest } from "../api/client";
import type { ChatThreadView } from "../api/sellerChat";

/** Kovil support answers an escalated thread within this many hours of the escalation (c-chat-delayed). */
export const SUPPORT_REPLY_HOURS = 24;
const HOUR_MS = 3_600_000;

/** C-31 / FLOW-10: opens (or reuses) the buyer's thread with the product's seller, the product pinned. */
export const openProductInquiry = (token: string, productId: string) =>
  apiRequest<ChatThreadView>("/v1/chat/threads", { method: "POST", body: { productId: Number(productId) }, token });

/** When Kovil support will have replied in an escalated thread; null while the seller still has time. */
export function supportReplyBy(thread: Pick<ChatThreadView, "delayedAt">): Date | null {
  if (!thread.delayedAt) return null;
  const at = Date.parse(thread.delayedAt);
  return Number.isNaN(at) ? null : new Date(at + SUPPORT_REPLY_HOURS * HOUR_MS);
}
