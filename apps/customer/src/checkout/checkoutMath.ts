import type { CartSeller } from "../api/commerceTypes";
import { shippingFee } from "../cart/math";

/** Checkout ships per seller group, so the total shipping is the sum of each group's own fee. */
export function checkoutShipping(sellers: readonly Pick<CartSeller, "subtotalKrw">[]): number {
  return sellers.reduce((sum, seller) => sum + shippingFee(seller.subtotalKrw), 0);
}

export type RecheckOutcome = "READY" | "STOCK_CHANGED" | "COUPON_CHANGED" | "PRICE_CHANGED" | "UNAVAILABLE";

/** Maps the resume re-check result (its problem code, or none on success) to the buyer-facing outcome. */
export function recheckOutcome(code: string | undefined): RecheckOutcome {
  switch (code) {
    case undefined:
      return "READY";
    case "OUT_OF_STOCK":
      return "STOCK_CHANGED";
    case "COUPON_INVALID":
    case "COUPON_NOT_APPLICABLE":
      return "COUPON_CHANGED";
    case "PRICE_CHANGED":
      return "PRICE_CHANGED";
    default:
      return "UNAVAILABLE";
  }
}

/** Amount the points can cover: items less the coupon discount, plus shipping (the server's order base). */
export function payableBeforePoints(itemsKrw: number, discountKrw: number, shippingKrw: number): number {
  return Math.max(0, itemsKrw - discountKrw + shippingKrw);
}

/** Final amount for the summary: the server quote once it has arrived, else the local estimate. */
export function summaryTotal(quote: { totalKrw: number } | null, localKrw: number): number {
  return quote ? quote.totalKrw : localKrw;
}
