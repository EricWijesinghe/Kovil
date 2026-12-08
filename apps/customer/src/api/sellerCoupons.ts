import { apiRequest } from "./client";

// shortcut: p2-growth-1 seller coupon API not merged yet; paths and shapes are assumed, upgrade to openapi.yaml when it lands.

export type SellerDiscountKind = "FIXED" | "PERCENT";
export type SellerIssuanceMethod = "CLAIM" | "CODE" | "AUTO";
export type SellerCouponStatus = "SCHEDULED" | "ACTIVE" | "STOPPED" | "ENDED";

/** One seller coupon as shown in the seller coupon list (S2-11). Totals are KRW. */
export interface SellerCoupon {
  id: string;
  name: string;
  kind: SellerDiscountKind;
  valueKrw: number | null;
  percent: number | null;
  maxDiscountKrw: number | null;
  minOrderKrw: number;
  issuance: SellerIssuanceMethod;
  startsAt: string;
  endsAt: string;
  totalQuota: number | null;
  issuedCount: number;
  usedCount: number;
  totalDiscountKrw: number;
  couponOrderSalesKrw: number;
  status: SellerCouponStatus;
}

export interface CreateSellerCouponRequest {
  name: string;
  kind: SellerDiscountKind;
  valueKrw?: number;
  percent?: number;
  maxDiscountKrw?: number;
  minOrderKrw: number;
  startsAt: string;
  endsAt: string;
  totalQuota?: number;
  productIds?: string[];
  issuance: SellerIssuanceMethod;
}

export const listSellerCoupons = (token: string | undefined) =>
  apiRequest<SellerCoupon[]>("/v1/seller/coupons", { token });

export const createSellerCoupon = (token: string | undefined, body: CreateSellerCouponRequest) =>
  apiRequest<SellerCoupon>("/v1/seller/coupons", { method: "POST", token, body });

/** Stops new issuance only; coupons already received stay usable until their expiry. */
export const stopSellerCoupon = (token: string | undefined, id: string) =>
  apiRequest<SellerCoupon>(`/v1/seller/coupons/${encodeURIComponent(id)}/stop`, { method: "POST", token });
