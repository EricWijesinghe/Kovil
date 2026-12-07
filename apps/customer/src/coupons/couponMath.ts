import type { WalletCoupon } from "../api/coupons";

/** Coupons a buyer can pick at checkout: live now, not paused, not past expiry. */
export function usableCoupons(coupons: WalletCoupon[], now: Date): WalletCoupon[] {
  return coupons.filter((c) => c.status === "ACTIVE" && new Date(c.endsAt).getTime() > now.getTime());
}

/**
 * Toggles a coupon in the selection. Picking a coupon replaces any already selected coupon with
 * the same funding (one platform and one seller coupon per order, matching the server rule).
 */
export function toggleCoupon(selected: string[], coupon: WalletCoupon, all: WalletCoupon[]): string[] {
  if (selected.includes(coupon.id)) return selected.filter((id) => id !== coupon.id);
  const sameFunding = (id: string) => all.find((c) => c.id === id)?.funding === coupon.funding;
  return [...selected.filter((id) => !sameFunding(id)), coupon.id];
}
