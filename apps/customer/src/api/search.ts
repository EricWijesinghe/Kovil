import { MOCK_PRODUCTS } from "../mock/catalog";
import { toQuery, type SearchFilters } from "../search/searchFilters";
import { apiRequest } from "./client";
import { USE_MOCK } from "./config";
import type { ProductSummary } from "./types";

export interface FacetCount {
  value: string;
  count: number;
}

export interface SearchFacets {
  sizes: FacetCount[];
  colors: FacetCount[];
  fits: FacetCount[];
  categories: FacetCount[];
}

export interface SearchPageView {
  items: ProductSummary[];
  nextCursor: string | null;
  facets: SearchFacets | null;
  /** Server typo correction when it produced these results; null when the query is fine. */
  didYouMean: string | null;
  /** Popular items shown when the search found nothing. */
  similar: ProductSummary[];
  /** Full match count for the filters; first page only. */
  total: number | null;
}

/** Filtered, sorted, cursor-paged listing. Facets come back on the first page only. */
export async function searchCatalog(
  f: SearchFilters,
  cursor: string | null,
  locale?: string,
): Promise<SearchPageView> {
  if (USE_MOCK) return mockSearch(f);
  const page = await apiRequest<Omit<SearchPageView, "didYouMean" | "similar"> & Partial<SearchPageView>>(
    `/v1/products?${toQuery(f, cursor, cursor === null)}`,
    { locale },
  );
  return { ...page, didYouMean: page.didYouMean ?? null, similar: page.similar ?? [], total: page.total ?? null };
}

// shortcut: mock matches title and brand only, no facets; dev without EXPO_PUBLIC_API_URL
function mockSearch(f: SearchFilters): SearchPageView {
  const needle = f.q.trim().toLowerCase();
  const items = MOCK_PRODUCTS.filter((p) => !needle || `${p.title} ${p.brand}`.toLowerCase().includes(needle))
    .map((p) => ({ ...p, thumbnailUrl: p.images[0] ?? "" }));
  // shortcut: mock has no typo fix; an empty search shows the first mock items as similar
  return { items, nextCursor: null, facets: null, didYouMean: null, total: items.length, similar: items.length === 0 ? MOCK_PRODUCTS.slice(0, 4).map((p) => ({ ...p, thumbnailUrl: p.images[0] ?? "" })) : [] };
}
