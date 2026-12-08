import type { ApiClient } from "./client";

// Contract: docs/openapi-pending/promo.yaml (F05-04 / F15-02). Routes are live once that fragment merges.
export type CouponFunding = "PLATFORM" | "SELLER";
export type CouponKind = "FIXED" | "PERCENT";
export type CouponStatus = "ACTIVE" | "PAUSED" | "STOPPED";

export interface CouponView {
  id: string;
  name: string;
  funding: CouponFunding;
  sellerUserId: number | null;
  kind: CouponKind;
  valueKrw: number | null;
  percent: number | null;
  capKrw: number | null;
  minSpendKrw: number;
  startsAt: string;
  endsAt: string;
  perUserLimit: number;
  totalQuota: number | null;
  redeemedCount: number;
  status: CouponStatus;
}

export interface CreateCouponRequest {
  name: string;
  code?: string;
  funding: CouponFunding;
  sellerUserId?: number;
  kind: CouponKind;
  valueKrw?: number;
  percent?: number;
  capKrw?: number;
  minSpendKrw?: number;
  startsAt: string;
  endsAt: string;
  perUserLimit?: number;
  totalQuota?: number;
}

export interface CreatedCoupon {
  coupon: CouponView;
  code: string;
}

/** Seller review queue: seller-funded coupons plus the share the highlight is computed from. */
export interface SellerReview {
  coupons: CouponView[];
  activeCount: number;
  activeSellerCount: number;
  sellerSharePct: number;
  thresholdPct: number;
  highlight: boolean;
}

export const createPromoAdminApi = (api: ApiClient) => ({
  list: () => api.get<CouponView[]>("/v1/admin/coupons"),
  sellerReview: () => api.get<SellerReview>("/v1/admin/coupons/seller-review"),
  stop: (id: string) => api.send<CouponView>("POST", `/v1/admin/coupons/${encodeURIComponent(id)}/stop`),
  create: (body: CreateCouponRequest) => api.send<CreatedCoupon>("POST", "/v1/admin/coupons", body),
  setStatus: (id: string, status: CouponStatus) =>
    api.send<CouponView>("PATCH", `/v1/admin/coupons/${encodeURIComponent(id)}`, { status }),
  issue: (id: string, userIds: number[]) =>
    api.send<{ issued: number }>("POST", `/v1/admin/coupons/${encodeURIComponent(id)}/issue`, { userIds }),
});

export type PromoAdminApi = ReturnType<typeof createPromoAdminApi>;
