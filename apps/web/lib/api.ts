// Contract: packages/api/openapi.yaml. Product paths are assumed until the contract adds them (see reviewer notes).
export const REVALIDATE_SECONDS = 300;

export type SellerInfo = {
  businessName: string;
  representative: string;
  mailOrderNumber: string;
  businessRegNumber: string;
  contact: string;
};

export type Variant = { id: string; label: string; priceKrw: number; inStock: boolean };

export type SizeChart = { headers: string[]; rows: string[][] };

export type Product = {
  id: string;
  name: string;
  description: string;
  imageUrl: string;
  priceKrw: number;
  inStock: boolean;
  fit: string | null;
  sizeChart: SizeChart | null;
  variants: Variant[];
  seller: SellerInfo;
};

export type ProductSummary = { id: string; name: string; imageUrl: string; priceKrw: number };

export type Page<T> = { items: T[]; nextCursor: string | null };

const apiBase = (): string => {
  const base = process.env.NEXT_PUBLIC_API_BASE_URL;
  if (!base) throw new Error("NEXT_PUBLIC_API_BASE_URL is not set");
  return base.replace(/\/$/, "");
};

async function getJson<T>(path: string): Promise<T | null> {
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
