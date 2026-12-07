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
}

export interface CheckoutPreview {
  itemsKrw: number;
  discountKrw: number;
  totalKrw: number;
}

export const listMyCoupons = (token: string) =>
  apiRequest<WalletCoupon[]>("/v1/me/coupons", { token });

export const claimCoupon = (token: string, code: string) =>
  apiRequest<WalletCoupon>("/v1/me/coupons/claim", { method: "POST", token, body: { code } });

/** Read-only totals for the cart with the chosen wallet coupons (at most one platform, one seller). */
export const previewCheckout = (token: string, couponIds: string[]) =>
  apiRequest<CheckoutPreview>("/v1/orders/preview", { method: "POST", token, body: { couponIds } });

