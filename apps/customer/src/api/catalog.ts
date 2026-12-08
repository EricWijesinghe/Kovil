import { MOCK_PRODUCTS } from "../mock/catalog";
import { apiRequest } from "./client";
import { USE_MOCK } from "./config";
import type { Category, NewProductDraft, Page, Product, ProductSummary } from "./types";

// shortcut: mock data while EXPO_PUBLIC_API_URL is unset (dev only, USE_MOCK). Paths follow openapi.yaml v0.2.0.
export async function listProducts(q = "", locale?: string): Promise<ProductSummary[]> {
  if (USE_MOCK) {
    const needle = q.trim().toLowerCase();
    return MOCK_PRODUCTS.filter((p) => !needle || `${p.title} ${p.brand}`.toLowerCase().includes(needle)).map((p) => ({ ...p, thumbnailUrl: p.images[0] ?? "" }));
  }
  const path = `/v1/products?q=${encodeURIComponent(q)}&limit=40`;
  return (await apiRequest<Page<ProductSummary>>(path, { locale })).items;
}

export async function getProduct(id: string, locale?: string): Promise<Product | undefined> {
  if (USE_MOCK) return MOCK_PRODUCTS.find((p) => p.id === id);
  return apiRequest<Product>(`/v1/products/${encodeURIComponent(id)}`, { locale });
}

/** Category tree for the seller form (categoryId must be a contract UUID). */
export async function listCategories(locale?: string): Promise<Category[]> {
  if (USE_MOCK) return [];
  return (await apiRequest<{ items: Category[] }>("/v1/categories", { locale })).items;
}

export async function createProduct(draft: NewProductDraft, token: string | undefined): Promise<Product> {
  if (USE_MOCK) {
    const id = `p-${Date.now().toString(36)}`;
    const base = MOCK_PRODUCTS[0];
    if (!base) throw new Error("mock catalog empty");
    return { ...base, ...draft, id, images: [], variants: draft.variants.map((v) => ({ ...v, id: `${v.size}-${v.color}`.toLowerCase() })) };
  }
  return apiRequest<Product>("/v1/seller/products", { method: "POST", body: draft, token });
}

export type SellerProductStatus = "DRAFT" | "PENDING_REVIEW" | "REJECTED" | "LIVE" | "PAUSED" | "DELISTED" | "TAKEN_DOWN";

/** Seller list row: the catalog product plus the review state the seller must see. */
export type SellerProductListItem = Product & { status: SellerProductStatus; reviewNote: string | null };

/** Seller's own products (all statuses). Mock returns the sample catalog as LIVE. */
export async function listMyProducts(token: string | undefined): Promise<SellerProductListItem[]> {
  if (USE_MOCK) return MOCK_PRODUCTS.map((p) => ({ ...p, status: "LIVE" as const, reviewNote: null }));
  return (await apiRequest<Page<SellerProductListItem>>("/v1/seller/products", { token })).items;
}
