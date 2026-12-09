import type { OrderItem } from "../api/commerceTypes";
import type { ReturnReason } from "../api/returns";
import { RETURN_SHIPPING_FEE_KRW, shippingPayer, won, type ReturnDraft } from "./claimSteps";

type Translate = (key: string, args?: Record<string, string | number>) => string;

/** Payer line with the amount the buyer pays (proto c-claim-5 "You pay ₩6,000 (round trip)"). */
export function payerText(reason: ReturnReason, t: Translate): string {
  return t(`returns.claim.payer.${shippingPayer(reason)}`, { amount: won(RETURN_SHIPPING_FEE_KRW) });
}

/** The claim facts as the first chat message (C-31). Sent in the buyer's language; the backend translates it for the seller. */
export function claimSummaryMessage(line: OrderItem, draft: ReturnDraft, reason: ReturnReason, t: Translate): string {
  return [
    t("returns.claim.summary"),
    `${line.productTitle} · ${line.size}/${line.color}`,
    `${t(`returns.kind.${draft.kind}`)} · ${t(`returns.reason.${reason}`)}`,
    `${t("returns.claim.payerLabel")} · ${payerText(reason, t)}`,
    t("returns.claim.qtyOf", { qty: draft.qty }),
    ...(draft.reasonNote.trim() ? [draft.reasonNote.trim()] : []),
  ].join("\n");
}
