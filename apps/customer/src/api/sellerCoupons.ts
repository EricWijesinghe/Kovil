import { apiRequest } from "./client";

export type SellerCouponKind = "FIXED" | "PERCENT";
export type SellerCouponIssuance = "DOWNLOAD" | "FOLLOW" | "CODE";
export type SellerCouponStatus = "ACTIVE" | "PAUSED" | "STOPPED";

/** Coupon definition as the seller sees it. Money is whole KRW; the percent cap is always set for PERCENT. */
export interface SellerCoupon {
  id: string;
  name: string;
  kind: SellerCouponKind;
  valueKrw: number | null;
  percent: number | null;
  capKrw: number | null;
  minSpendKrw: number;
  startsAt: string;
  endsAt: string;
  totalQuota: number | null;
  redeemedCount: number;
  status: SellerCouponStatus;
  issuance: SellerCouponIssuance;
}

/** One list row: the coupon plus its issuance and usage counters. */
export interface SellerCouponRow {
  coupon: SellerCoupon;
  issued: number;
  used: number;
  totalDiscountKrw: number;
  orderSalesKrw: number;
}

export interface CreateSellerCouponRequest {
  name: string;
  kind: SellerCouponKind;
  valueKrw: number | null;
  percent: number | null;
  capKrw: number | null;
  minSpendKrw: number;
  startsAt: string;
  endsAt: string;
  totalQuota: number | null;
  issuance: SellerCouponIssuance;
}

/** Create returns the plain code once (only for CODE issuance it is shown to the seller). */
export interface CreatedSellerCoupon {
  coupon: SellerCoupon;
  code: string;
}

const BASE = "/v1/seller/coupons";

export function listSellerCoupons(token: string | undefined): Promise<SellerCouponRow[]> {
  return apiRequest<SellerCouponRow[]>(BASE, { token });
}

export function createSellerCoupon(
  token: string | undefined,
  body: CreateSellerCouponRequest,
): Promise<CreatedSellerCoupon> {
  return apiRequest<CreatedSellerCoupon>(BASE, { method: "POST", token, body });
}

/** Stops new issuance only. Coupons already received stay usable until they expire. */
export function stopSellerCoupon(token: string | undefined, id: string): Promise<SellerCouponRow> {
  return apiRequest<SellerCouponRow>(`${BASE}/${encodeURIComponent(id)}/stop`, { method: "POST", token });
}
