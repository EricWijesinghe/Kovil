import type { CartSeller } from "../api/commerceTypes";

/** Checkout ships per seller group, so the total shipping is the sum of each group's server-quoted fee. */
export function checkoutShipping(sellers: readonly Pick<CartSeller, "shippingKrw">[]): number {
  return sellers.reduce((sum, seller) => sum + seller.shippingKrw, 0);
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
