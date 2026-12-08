import { apiRequest } from "./client";

export type PeriodDiscountStatus = "SCHEDULED" | "ACTIVE" | "ENDED" | "CANCELLED";

/** Seller period discount. prePriceKrw is fixed at creation; discountedPriceKrw applies while ACTIVE. */
export interface PeriodDiscount {
  id: string;
  productId: string;
  percent: number;
  prePriceKrw: number;
  discountedPriceKrw: number;
  startsAt: string;
  endsAt: string;
  status: PeriodDiscountStatus;
}

export interface CreatePeriodDiscountRequest {
  percent: number;
  startsAt: string;
  endsAt: string;
}

const discountsPath = (productId: string) =>
  `/v1/seller/products/${encodeURIComponent(productId)}/discounts`;

export function listPeriodDiscounts(token: string | undefined, productId: string): Promise<PeriodDiscount[]> {
  return apiRequest<PeriodDiscount[]>(discountsPath(productId), { token });
}

export function createPeriodDiscount(
  token: string | undefined,
  productId: string,
  body: CreatePeriodDiscountRequest,
): Promise<PeriodDiscount> {
  return apiRequest<PeriodDiscount>(discountsPath(productId), { method: "POST", token, body });
}

/** Ends a discount now; an ACTIVE one restores the pre-discount price. */
export function cancelPeriodDiscount(token: string | undefined, productId: string, id: string): Promise<PeriodDiscount> {
  return apiRequest<PeriodDiscount>(`${discountsPath(productId)}/${encodeURIComponent(id)}`, {
    method: "DELETE",
    token,
  });
}
