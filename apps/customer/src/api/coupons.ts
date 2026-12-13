import { apiRequest } from "./client";
import type { BuyNowItem } from "./commerce";

export type CouponFunding = "PLATFORM" | "SELLER";
export type CouponKind = "FIXED" | "PERCENT";

/** A coupon in the buyer's wallet. Quota counters are not exposed to buyers. */
export interface WalletCoupon {
  id: string;
  name: string;
  funding: CouponFunding;
  kind: CouponKind;
  valueKrw: number | null;
  percent: number | null;
  capKrw: number | null;
  minSpendKrw: number;
  endsAt: string;
  /** USED once the buyer spent the per-user allowance, EXPIRED after the end date. */
  status: "ACTIVE" | "PAUSED" | "USED" | "EXPIRED";
  /** Store name for seller coupons; null for Kovil-funded coupons. */
  issuerName?: string | null;
}

/** A coupon offered on a product page (p2-growth-1). `claimed` marks coupons already in the wallet. */
export interface ProductCoupon extends Omit<WalletCoupon, "status"> {
  claimed: boolean;
}

export interface CheckoutPreview {
  itemsKrw: number;
  discountKrw: number;
  /** Sum of each seller's shipping fee; totalKrw already includes it. */
  shippingKrw: number;
  totalKrw: number;
  /** Points applied to the order; totalKrw is already after them. */
  pointsKrw?: number;
  /** Per-funding split of discountKrw; absent until the server returns it. */
  sellerDiscountKrw?: number;
  platformDiscountKrw?: number;
  /** Coupons the quote was computed with, including the auto-picked best combination. */
  couponIds?: string[];
  /** True when an item is cosmetics: checkout shows the opened-cosmetics no-return notice (IR 고-15). */
  hasCosmetics?: boolean;
}

export interface StoreFollowState {
  following: boolean;
  /** Coupon offered for following, or null when the store has none. */
  followCoupon: { name: string; valueKrw: number } | null;
}

export const listMyCoupons = (token: string) =>
  apiRequest<WalletCoupon[]>("/v1/me/coupons", { token });

export const claimCoupon = (token: string, code: string) =>
  apiRequest<WalletCoupon>("/v1/me/coupons/claim", { method: "POST", token, body: { code } });

/**
 * Read-only checkout quote. couponIds null lets the server pick the largest-discount combination
 * (at most one platform, one seller); points are whole P, 0 spends none.
 */
export const previewCheckout = (token: string, couponIds: string[] | null, points = 0, items: BuyNowItem[] = []) =>
  apiRequest<CheckoutPreview>("/v1/orders/preview", {
    method: "POST",
    token,
    body: items.length > 0 ? { couponIds, points, items } : { couponIds, points },
  });

// shortcut: p2-growth-1 endpoints (product coupons, claim by id, store follow) are not merged yet; stubs return empty
// results so the UI shows its empty states. Replace the bodies with apiRequest calls when the endpoints land.
export async function listProductCoupons(_token: string | null, _productId: string): Promise<ProductCoupon[]> {
  return [];
}

export async function claimProductCoupon(_token: string, _couponId: string): Promise<void> {
  return;
}

export async function followStore(_token: string, _storeId: string, follow: boolean): Promise<StoreFollowState> {
  return { following: follow, followCoupon: null };
}
