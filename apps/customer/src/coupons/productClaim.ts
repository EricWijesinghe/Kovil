import type { ProductCoupon } from "../api/coupons";

/** Coupons still to claim: not received before, and not claimed earlier in this sheet. */
export function unclaimed(coupons: readonly ProductCoupon[], claimedIds: readonly string[]): ProductCoupon[] {
  return coupons.filter((c) => !c.claimed && !claimedIds.includes(c.id));
}
