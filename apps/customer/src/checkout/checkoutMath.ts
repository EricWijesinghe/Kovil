import type { CartSeller } from "../api/commerceTypes";
import type { CheckoutPreview } from "../api/coupons";
import { discountLines } from "../coupons/couponMath";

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

/** Amount the points can cover: items less the coupon discount, plus shipping (the server's order base). */
export function payableBeforePoints(itemsKrw: number, discountKrw: number, shippingKrw: number): number {
  return Math.max(0, itemsKrw - discountKrw + shippingKrw);
}

/** Final amount for the summary: the server quote once it has arrived, else the local estimate. */
export function summaryTotal(quote: { totalKrw: number } | null, localKrw: number): number {
  return quote ? quote.totalKrw : localKrw;
}

/** Keys of the summary discount rows; `total` is the unsplit coupon row used before the server split arrives. */
export type SummaryDiscountKey = "seller" | "platform" | "points" | "total";

/** Summary discount rows: the server split (store, Kovil, points) once quoted, else one coupon row plus points. */
export function checkoutDiscountRows(preview: CheckoutPreview | null): { key: SummaryDiscountKey; krw: number }[] {
  const discount = preview?.discountKrw ?? 0;
  const pointsKrw = preview?.pointsKrw ?? 0;
  if (preview && preview.sellerDiscountKrw !== undefined && preview.platformDiscountKrw !== undefined) {
    return discountLines({ sellerKrw: preview.sellerDiscountKrw, platformKrw: preview.platformDiscountKrw, pointsKrw });
  }
  return [
    ...(discount > 0 ? [{ key: "total" as const, krw: discount }] : []),
    ...(pointsKrw > 0 ? [{ key: "points" as const, krw: pointsKrw }] : []),
  ];
}
