// Contract: packages/api/openapi.yaml v0.2.0 (ProductDetail, ProductSummary, Category, paths under /v1/products and /v1/categories).
export const REVALIDATE_SECONDS = 300;

export type Fit = "slim" | "regular" | "relaxed" | "oversized";

export type SellerInfo = {
  name: string;
  representative: string;
  mailOrderNo: string;
  businessNo: string;
  contact: string;
};

export type Variant = { id: string; size: string; color: string; stock: number };

/** Measurements in cm; one row per size. */
export type SizeRow = { size: string; chestCm?: number; waistCm?: number; lengthCm?: number };

export type Product = {
  id: string;
  title: string;
  brand: string;
  category: string;
  priceKrw: number;
  compareAtKrw?: number;
  fit: Fit;
  originCountry?: string;
  images: string[];
  variants: Variant[];
  sizeChart: SizeRow[];
  seller: SellerInfo;
};

export type ProductSummary = {
  id: string;
  title: string;
  brand: string;
  priceKrw: number;
  compareAtKrw?: number;
  thumbnailUrl: string;
};

export type Page<T> = { items: T[]; nextCursor: string | null };

/** A product is sellable when any variant has stock. */
export const inStock = (product: Pick<Product, "variants">): boolean => product.variants.some((v) => v.stock > 0);

export const apiBase = (): string => {
  const base = process.env.NEXT_PUBLIC_API_BASE_URL;
  if (!base) throw new Error("NEXT_PUBLIC_API_BASE_URL is not set");
  return base.replace(/\/$/, "");
};

export const isApiConfigured = (): boolean => Boolean(process.env.NEXT_PUBLIC_API_BASE_URL);

export async function getJson<T>(path: string): Promise<T | null> {
  const res = await fetch(`${apiBase()}${path}`, { next: { revalidate: REVALIDATE_SECONDS } });
  if (res.status === 404) return null;
  if (!res.ok) throw new Error(`GET ${path} failed: HTTP ${res.status}`);
  return (await res.json()) as T;
}

export const getProduct = (id: string): Promise<Product | null> =>
  getJson<Product>(`/v1/products/${encodeURIComponent(id)}`);

export const getCategoryProducts = (slug: string): Promise<Page<ProductSummary> | null> =>
  getJson<Page<ProductSummary>>(`/v1/categories/${encodeURIComponent(slug)}/products?limit=50`);

// shortcut: first page only (100 URLs), cursor walk needed before sitemap shards exceed 50,000 URLs
export const getProductSummaries = async (): Promise<ProductSummary[]> =>
  (await getJson<Page<ProductSummary>>("/v1/products?limit=100"))?.items ?? [];
