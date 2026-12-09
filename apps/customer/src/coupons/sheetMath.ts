import type { WalletCoupon } from "../api/coupons";
import { couponDiscountKrw } from "./couponMath";

/** Why a usable coupon cannot take off this subtotal (grey row with reason), or null when it can. */
export function couponBlockReason(c: WalletCoupon, itemsKrw: number): "MIN_SPEND" | null {
  return itemsKrw < c.minSpendKrw ? "MIN_SPEND" : null;
}

/** Total KRW the selected coupons take off. Each coupon is priced on its own, like the server split. */
export function selectedDiscountKrw(coupons: WalletCoupon[], selected: string[], itemsKrw: number): number {
  return coupons
    .filter((c) => selected.includes(c.id))
    .reduce((sum, c) => sum + couponDiscountKrw(c, itemsKrw), 0);
}
