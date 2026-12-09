import type { SoldOutReasonCode, SoldOutRate } from "../api/sellerCancel";
import { validateShipment, type ShipmentDraft } from "./shipment";

/** Reasons in the order the seller sees them (screen s-soldout). */
export const SOLD_OUT_REASONS: readonly SoldOutReasonCode[] = ["OUT_OF_STOCK", "RESTOCK_DELAYED", "DEFECT_FOUND", "OTHER"];

export const soldOutReasonKey = (code: SoldOutReasonCode): string => `sellerOps.soldOut.reason.${code}`;

/** Only unshipped single-seller orders can be sold out; the API rejects the rest. */
export const canSoldOut = (status: string): boolean => status === "PAID" || status === "PREPARING";

/** Returns an i18n key when no reason is picked; null when the reason is valid. */
export function validateSoldOutReason(code: SoldOutReasonCode | null): string | null {
  return code !== null && SOLD_OUT_REASONS.includes(code) ? null : "sellerOps.soldOut.errorReason";
}

/** The rate notice turns into a warning once it passes the server's warning line (strictly above). */
export const isSoldOutOverLimit = (rate: Pick<SoldOutRate, "percent" | "warningPercent">): boolean =>
  rate.percent > rate.warningPercent;

/** Reject a buyer request with proof of shipment: same carrier and tracking rules as shipping. */
export const validateRejectProof = (draft: ShipmentDraft) => validateShipment(draft);
