import type { SellerSession } from "./session";
import { sellerRequest } from "./api";
import type { SizeRow } from "./registration/registrationApi";
import type { ShippingOptions } from "./registration/shippingRules";

/** Mirrors catalog ProductStatus (backend). Stock-out is derived from variant stock, not a status. */
export type ProductStatus = "DRAFT" | "PENDING_REVIEW" | "REJECTED" | "LIVE" | "PAUSED" | "DELISTED" | "TAKEN_DOWN";

export interface SellerVariant {
  readonly id: string;
  readonly size: string;
  readonly color: string;
  readonly stock: number;
}

export interface SellerDiscountSummary {
  readonly percent: number;
  readonly endsAt: string;
}

/** Mirrors CatalogDtos.SellerProduct. `reviewNote` carries the admin memo for taken-down products. */
export interface SellerProduct {
  readonly id: string;
  readonly title: string;
  readonly priceKrw: number;
  readonly compareAtKrw: number | null;
  readonly images: readonly string[];
  readonly variants: readonly SellerVariant[];
  readonly status: ProductStatus;
  readonly reviewNote: string | null;
  readonly takedownReason: string | null;
  readonly takenDownAt: string | null;
  readonly openOrderCount: number;
  readonly activeDiscount: SellerDiscountSummary | null;
  readonly createdAt: string;
  readonly updatedAt: string;
  /** Fields a saved draft is reopened from (registration resume). */
  readonly brand?: string | null;
  readonly description?: string | null;
  readonly categoryId?: string | null;
  readonly sizeChart?: readonly SizeRow[] | null;
  readonly shipping?: ShippingOptions | null;
}

export interface ProductPage {
  readonly items: readonly SellerProduct[];
  readonly nextCursor: string | null;
}

/** Mirrors PeriodDiscountDtos.View. `status` is SCHEDULED, ACTIVE, ENDED or CANCELLED. */
export interface PeriodDiscount {
  readonly id: string;
  readonly productId: string;
  readonly percent: number;
  readonly prePriceKrw: number;
  readonly discountedPriceKrw: number;
  readonly startsAt: string;
  readonly endsAt: string;
  readonly status: string;
}

export type StatusCounts = Readonly<Partial<Record<ProductStatus, number>>>;

const path = (id: string, suffix = ""): string => `/v1/seller/products/${encodeURIComponent(id)}${suffix}`;

export function listSellerProducts(session: SellerSession, status: ProductStatus | null, cursor?: string): Promise<ProductPage> {
  const params = new URLSearchParams();
  if (status !== null) params.set("status", status);
  if (cursor !== undefined) params.set("cursor", cursor);
  const query = params.toString();
  return sellerRequest<ProductPage>(session, `/v1/seller/products${query === "" ? "" : `?${query}`}`);
}

export function sellerProductStatusCounts(session: SellerSession): Promise<StatusCounts> {
  return sellerRequest<StatusCounts>(session, "/v1/seller/products/status-counts");
}

export function getSellerProduct(session: SellerSession, id: string): Promise<SellerProduct> {
  return sellerRequest<SellerProduct>(session, path(id));
}

export function updateProductPrice(session: SellerSession, id: string, priceKrw: number): Promise<SellerProduct> {
  return sellerRequest<SellerProduct>(session, path(id, "/price"), { method: "PATCH", body: { priceKrw } });
}

export function updateProductStock(
  session: SellerSession,
  id: string,
  variants: readonly { readonly id: string; readonly stock: number }[],
): Promise<SellerProduct> {
  return sellerRequest<SellerProduct>(session, path(id, "/stock"), { method: "PATCH", body: { variants } });
}

export function stopProductSale(session: SellerSession, id: string): Promise<SellerProduct> {
  return sellerRequest<SellerProduct>(session, path(id, "/stop-sale"), { method: "POST" });
}

export function resumeProductSale(session: SellerSession, id: string): Promise<SellerProduct> {
  return sellerRequest<SellerProduct>(session, path(id, "/resume-sale"), { method: "POST" });
}

export function listProductDiscounts(session: SellerSession, productId: string): Promise<readonly PeriodDiscount[]> {
  return sellerRequest<readonly PeriodDiscount[]>(session, path(productId, "/discounts"));
}

export function createProductDiscount(
  session: SellerSession,
  productId: string,
  body: { readonly percent: number; readonly startsAt: string; readonly endsAt: string },
): Promise<PeriodDiscount> {
  return sellerRequest<PeriodDiscount>(session, path(productId, "/discounts"), { method: "POST", body });
}

export function cancelProductDiscount(session: SellerSession, productId: string, discountId: string): Promise<PeriodDiscount> {
  return sellerRequest<PeriodDiscount>(session, path(productId, `/discounts/${encodeURIComponent(discountId)}`), { method: "DELETE" });
}
