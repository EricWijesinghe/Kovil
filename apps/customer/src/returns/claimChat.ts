import type { OrderItem } from "../api/commerceTypes";
import { openChatThread, sendChatMessage } from "../api/sellerChat";
import type { ReturnReason, ReturnView } from "../api/returns";
import { shippingPayer, type ReturnDraft } from "./claimSteps";

type Translate = (key: string, params?: Record<string, string | number>) => string;

/** First chat message: the questionnaire answers as one summary the seller reads (C-54). */
export function claimSummaryText(line: OrderItem, draft: ReturnDraft, reason: ReturnReason, requestId: string, t: Translate): string {
  return [
    `${t("returns.claim.summary")} · ${requestId.slice(0, 8)}`,
    `${line.productTitle} · ${line.size}/${line.color}`,
    `${t(`returns.kind.${draft.kind}`)} · ${t(`returns.reason.${reason}`)}`,
    `${t("returns.claim.payerLabel")} · ${t(`returns.claim.payer.${shippingPayer(reason)}`)}`,
    t("returns.claim.qtyOf", { qty: draft.qty }),
    draft.note.trim(),
  ].filter((line) => line.length > 0).join("\n");
}

/** Opens the order's buyer-seller thread and posts the summary. Returns the thread id. */
export async function openClaimChat(token: string | undefined, created: ReturnView, summary: string): Promise<string> {
  const thread = await openChatThread(token, created.sellerId, created.orderId);
  await sendChatMessage(token, thread.id, summary);
  return thread.id;
}
