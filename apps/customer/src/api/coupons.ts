import { apiRequest } from "./client";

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
  status: "ACTIVE" | "PAUSED";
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
  totalKrw: number;
  /** Points applied to the order; totalKrw is already after them. */
  pointsKrw?: number;
  /** Per-funding split of discountKrw; absent until the server returns it. */
  sellerDiscountKrw?: number;
  platformDiscountKrw?: number;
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

/** Read-only totals for the cart with the chosen wallet coupons (at most one platform, one seller). */
export const previewCheckout = (token: string, couponIds: string[], points = 0) =>
  apiRequest<CheckoutPreview>("/v1/orders/preview", { method: "POST", token, body: { couponIds, points } });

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
