// Contract: packages/api/openapi.yaml v0.2.0 (ProductDetail, ProductSummary, Category, paths under /v1/products and /v1/categories).
import { isProduction, shardOf } from "./seo";
import { demoCategoryProducts, demoProduct, demoProducts } from "./demo-catalog";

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
  description?: string;
  originalTitle?: string;
  originalDescription?: string;
  originalImages?: string[];
  originalAvailable?: boolean;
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

let warnedUnconfigured = false;

/**
 * Without an API base the pages render their empty states (no fetch, null data) so `next build`
 * succeeds and ISR pages generate none. Production runtime still fails closed; build phase does not.
 */
function unconfiguredApi(): null {
  if (isProduction() && process.env.NEXT_PHASE !== "phase-production-build") {
    throw new Error("NEXT_PUBLIC_API_BASE_URL is not set");
  }
  if (!warnedUnconfigured) {
    warnedUnconfigured = true;
    console.warn("NEXT_PUBLIC_API_BASE_URL is not set; API-backed content renders empty");
  }
  return null;
}

export async function getJson<T>(path: string): Promise<T | null> {
  if (!isApiConfigured()) return unconfiguredApi();
  const res = await fetch(`${apiBase()}${path}`, { next: { revalidate: REVALIDATE_SECONDS } });
  if (res.status === 404) return null;
  if (!res.ok) throw new Error(`GET ${path} failed: HTTP ${res.status}`);
  return (await res.json()) as T;
}

// Demo catalogue only when no API origin is set and the site is not production (visual QA, previews).
const useDemoCatalog = (): boolean => !isApiConfigured() && !isProduction();

export const getProduct = async (id: string): Promise<Product | null> =>
  useDemoCatalog() ? demoProduct(id) : getJson<Product>(`/v1/products/${encodeURIComponent(id)}`);

export const getCategoryProducts = async (slug: string): Promise<Page<ProductSummary> | null> =>
  useDemoCatalog()
    ? { items: demoCategoryProducts(slug), nextCursor: null }
    : getJson<Page<ProductSummary>>(`/v1/categories/${encodeURIComponent(slug)}/products?limit=50`);

export const getProductList = async (): Promise<Page<ProductSummary> | null> =>
  useDemoCatalog() ? { items: demoProducts(), nextCursor: null } : getJson<Page<ProductSummary>>("/v1/products?limit=48");

/** Walks every live product page and keeps ids in one sitemap shard; memory stays at ~1/shards of the catalogue. */
// shortcut: full cursor walk per shard request; swap for an API sitemap feed or count endpoint at millions of SKUs
export async function getProductIdsInShard(shard: number, shards: number): Promise<string[]> {
  const ids: string[] = [];
  const seen = new Set<string>();
  let cursor: string | null = null;
  do {
    const query: string = cursor ? `&cursor=${encodeURIComponent(cursor)}` : "";
    const page: Page<ProductSummary> | null = await getJson<Page<ProductSummary>>(`/v1/products?limit=100${query}`);
    for (const item of page?.items ?? []) if (shardOf(item.id, shards) === shard) ids.push(item.id);
    cursor = page?.nextCursor ?? null;
    if (cursor !== null && seen.has(cursor)) throw new Error("product cursor loop detected");
    if (cursor !== null) seen.add(cursor);
  } while (cursor !== null);
  return ids;
}
