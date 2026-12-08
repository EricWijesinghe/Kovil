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
  /** Server-side typo correction for the query; absent or null when the query is fine. */
  didYouMean?: string | null;
}

/** Filtered, sorted, cursor-paged listing. Facets come back on the first page only. */
export async function searchCatalog(
  f: SearchFilters,
  cursor: string | null,
  locale?: string,
): Promise<SearchPageView> {
  if (USE_MOCK) return mockSearch(f);
  return apiRequest<SearchPageView>(`/v1/products?${toQuery(f, cursor, cursor === null)}`, { locale });
}

// shortcut: mock matches title and brand only, no facets; dev without EXPO_PUBLIC_API_URL
function mockSearch(f: SearchFilters): SearchPageView {
  const needle = f.q.trim().toLowerCase();
  const items = MOCK_PRODUCTS.filter((p) => !needle || `${p.title} ${p.brand}`.toLowerCase().includes(needle))
    .map((p) => ({ ...p, thumbnailUrl: p.images[0] ?? "" }));
  return { items, nextCursor: null, facets: null };
}
