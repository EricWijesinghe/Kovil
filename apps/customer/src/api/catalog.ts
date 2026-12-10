import { apiRequest } from "./client";
import type { Category, NewProductDraft, Page, Product, ProductSummary } from "./types";

// Paths follow openapi.yaml v0.2.0.
export async function listProducts(q = "", locale?: string): Promise<ProductSummary[]> {
  const path = `/v1/products?q=${encodeURIComponent(q)}&limit=40`;
  return (await apiRequest<Page<ProductSummary>>(path, { locale })).items;
}

export async function getProduct(id: string, locale?: string): Promise<Product | undefined> {
  return apiRequest<Product>(`/v1/products/${encodeURIComponent(id)}`, { locale });
}

/** Category tree for the seller form (categoryId must be a contract UUID). */
export async function listCategories(locale?: string): Promise<Category[]> {
  return (await apiRequest<{ items: Category[] }>("/v1/categories", { locale })).items;
}

export async function createProduct(draft: NewProductDraft, token: string | undefined): Promise<Product> {
  return apiRequest<Product>("/v1/seller/products", { method: "POST", body: draft, token });
}

export type SellerProductStatus =
  "DRAFT" | "PENDING_REVIEW" | "REJECTED" | "LIVE" | "PAUSED" | "DELISTED" | "TAKEN_DOWN";

/** Coded admin takedown reasons (backend TakedownReason). OTHER carries a memo in reviewNote. */
export type TakedownReasonCode =
  "FALSE_CLAIM" | "MISSING_LABEL" | "PROHIBITED_ITEM" | "IMAGE_THEFT" | "PRICING_ERROR" | "OTHER";

/** Seller list row: the catalog product plus the review state the seller must see. */
export type SellerProductListItem = Product & {
  status: SellerProductStatus;
  reviewNote: string | null;
  takedownReason: TakedownReasonCode | null;
  updatedAt?: string;
  /** Registration time (ISO). */
  createdAt?: string;
  /** Admin takedown time (ISO), set only when TAKEN_DOWN. */
  takenDownAt?: string | null;
  /** Seller orders still open for a taken-down product. */
  openOrderCount?: number;
  /** Scheduled or active period discount, if any. */
  activeDiscount?: { percent: number; endsAt: string } | null;
};

/** Seller's own products (all statuses). */
export async function listMyProducts(token: string | undefined): Promise<SellerProductListItem[]> {
  return (await apiRequest<Page<SellerProductListItem>>("/v1/seller/products", { token })).items;
}

/** One of my products, with takedown reason and admin note when taken down. */
export async function getMyProduct(id: string, token: string | undefined): Promise<SellerProductListItem> {
  return apiRequest<SellerProductListItem>(`/v1/seller/products/${encodeURIComponent(id)}`, { token });
}
