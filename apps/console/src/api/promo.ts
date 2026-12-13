import type { ApiClient } from "./client";

// Contract: docs/openapi-pending/promo.yaml (F05-04 / F15-02). Routes are live once that fragment merges.
export type CouponFunding = "PLATFORM" | "SELLER";
export type CouponKind = "FIXED" | "PERCENT";
/** 대상: 전체 회원, 설문 완료 회원, 판매자 상품. */
export type CouponAudience = "ALL" | "SURVEY_COMPLETE" | "SELLER";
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
  audience: CouponAudience;
  /** Wallet copies issued (발급); admin list only. */
  issuedCount: number;
  /** Committed discount KRW borne by KOVIL (비용); admin list only. */
  costKrw: number;
}

export interface CreateCouponRequest {
  name: string;
  code?: string;
  funding: CouponFunding;
  audience?: CouponAudience;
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

/** In-progress seller coupon for admin review (A2-06). Stop halts new issuance only. */
export interface SellerCouponReview {
  id: string;
  name: string;
  sellerName: string;
  kind: CouponKind;
  percent: number | null;
  valueKrw: number | null;
  status: "SCHEDULED" | "ACTIVE";
}

// shortcut: p2-growth-1 seller coupon admin API not merged; paths assumed, upgrade to openapi when it lands.
export const createSellerCouponAdminApi = (api: ApiClient) => ({
  listInProgress: () => api.get<SellerCouponReview[]>("/v1/admin/seller-coupons?status=IN_PROGRESS"),
  stop: (id: string) => api.send<SellerCouponReview>("POST", `/v1/admin/seller-coupons/${encodeURIComponent(id)}/stop`, {}),
  getDuplicateRule: () => api.get<{ allowSellerWithKovil: boolean }>("/v1/admin/coupon-rules/duplicate"),
  setDuplicateRule: (allowSellerWithKovil: boolean) =>
    api.send<{ allowSellerWithKovil: boolean }>("PUT", "/v1/admin/coupon-rules/duplicate", { allowSellerWithKovil }),
});

export type PromoAdminApi = ReturnType<typeof createPromoAdminApi>;
