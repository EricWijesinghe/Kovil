import type { RefundAccountDraft, ReturnKind, ReturnReason, ShipmentView } from "../api/returns";

/** 청약철회 window: 7 days from delivery (openapi POST /v1/orders/{orderId}/returns). */
export const RETURN_WINDOW_DAYS = 7;
/** Contract maxItems-style cap on qty per request. */
export const MAX_RETURN_QTY = 99;
export const RETURN_REASONS: readonly ReturnReason[] = [
  "SIZE_MISMATCH", "DEFECTIVE", "WRONG_ITEM", "NOT_AS_DESCRIBED", "CHANGED_MIND", "ARRIVED_LATE",
];
const DAY_MS = 24 * 60 * 60 * 1000;
const KNOWN_ERRORS = ["RETURN_WINDOW_CLOSED", "RETURN_NOT_ELIGIBLE", "RETURN_ALREADY_OPEN"] as const;

/** Latest delivery across the waybills, or null when nothing is delivered yet. */
export function lastDeliveredAt(shipments: readonly Pick<ShipmentView, "deliveredAt">[]): number | null {
  const times = shipments
    .flatMap((s) => (s.deliveredAt ? [Date.parse(s.deliveredAt)] : []))
    .filter(Number.isFinite);
  return times.length > 0 ? Math.max(...times) : null;
}

/** Client-side hint only: the server re-checks the window and answers RETURN_WINDOW_CLOSED. */
export function isWithinReturnWindow(deliveredAtMs: number | null, nowMs: number): boolean {
  if (deliveredAtMs === null) return false;
  const elapsed = nowMs - deliveredAtMs;
  return elapsed >= 0 && elapsed <= RETURN_WINDOW_DAYS * DAY_MS;
}

/** Qty chip options for an ordered line, capped by the contract maximum. */
export function returnQtyOptions(lineQty: number): number[] {
  return Array.from({ length: Math.min(lineQty, MAX_RETURN_QTY) }, (_, i) => i + 1);
}

/** Exchange needs a replacement variant; a plain return does not. */
export function canSubmitReturn(kind: ReturnKind, exchangeSkuId: string | undefined): boolean {
  return kind === "RETURN" || exchangeSkuId !== undefined;
}

/** Client-side hint only: the server re-validates and answers 422. Same rules as RefundAccount.java. */
export function isRefundAccountValid(d: RefundAccountDraft): boolean {
  return /^\d{2,3}$/.test(d.bankCode) && /^\d{4,20}$/.test(d.accountNumber) && /^[\p{L} .'-]{1,20}$/u.test(d.holderName);
}

/** Maps a server problem code to an i18n key; unknown codes fall back to the generic message. */
export function returnErrorKey(code: string): string {
  const known = (KNOWN_ERRORS as readonly string[]).includes(code);
  return `returns.error.${known ? code : "generic"}`;
}
