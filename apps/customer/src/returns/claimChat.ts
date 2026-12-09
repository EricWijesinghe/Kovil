import type { OrderItem } from "../api/commerceTypes";
import { openChatThread, sendChatMessage } from "../api/sellerChat";
import type { ReturnReason } from "../api/returns";
import type { ReturnDraft } from "./claimSteps";
import { claimSummaryMessage } from "./claimSummary";

type Translate = (key: string, args?: Record<string, string | number>) => string;

/** Opens the claim's seller chat (tied to the order) and posts the claim summary as its first message (C-31). */
export async function sendClaimSummary(token: string, sellerId: number, orderId: string, line: OrderItem, draft: ReturnDraft, reason: ReturnReason, t: Translate): Promise<void> {
  const thread = await openChatThread(token, sellerId, undefined, orderId);
  await sendChatMessage(token, thread.id, claimSummaryMessage(line, draft, reason, t));
}
