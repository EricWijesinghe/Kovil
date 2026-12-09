import type { OrderItem } from "../api/commerceTypes";
import type { ReturnReason } from "../api/returns";
import { shippingPayer, type ReturnDraft } from "./claimSteps";

type Translate = (key: string, args?: Record<string, string | number>) => string;

/** The claim facts as the first chat message (C-31). Sent in the buyer's language; the backend translates it for the seller. */
export function claimSummaryMessage(line: OrderItem, draft: ReturnDraft, reason: ReturnReason, t: Translate): string {
  return [
    t("returns.claim.summary"),
    `${line.productTitle} · ${line.size}/${line.color}`,
    `${t(`returns.kind.${draft.kind}`)} · ${t(`returns.reason.${reason}`)}`,
    `${t("returns.claim.payerLabel")} · ${t(`returns.claim.payer.${shippingPayer(reason)}`)}`,
    t("returns.claim.qtyOf", { qty: draft.qty }),
  ].join("\n");
}
