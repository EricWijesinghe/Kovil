import { MOCK_PRODUCTS } from "../mock/catalog";
import { apiRequest } from "./client";
import { USE_MOCK } from "./config";
import type { NewProductDraft, Product } from "./types";

// shortcut: mock data while EXPO_PUBLIC_API_URL is unset; contract paths are not in packages/api yet.
export async function listProducts(q = "", locale?: string): Promise<Product[]> {
  if (USE_MOCK) {
    const needle = q.trim().toLowerCase();
    return MOCK_PRODUCTS.filter((p) => !needle || `${p.title} ${p.brand}`.toLowerCase().includes(needle));
  }
  const path = `/v1/products?q=${encodeURIComponent(q)}&limit=40`;
  return (await apiRequest<{ items: Product[] }>(path, { locale })).items;
}

export async function getProduct(id: string, locale?: string): Promise<Product | undefined> {
  if (USE_MOCK) return MOCK_PRODUCTS.find((p) => p.id === id);
  return apiRequest<Product>(`/v1/products/${encodeURIComponent(id)}`, { locale });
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

/** Seller's own products. Mock returns the sample catalog until the seller API ships. */
export async function listMyProducts(token: string | undefined): Promise<Product[]> {
  if (USE_MOCK) return MOCK_PRODUCTS;
  return (await apiRequest<{ items: Product[] }>("/v1/seller/products", { token })).items;
}
