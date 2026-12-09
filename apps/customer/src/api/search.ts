import { MOCK_PRODUCTS } from "../mock/catalog";
import { toQuery, type SearchFilters } from "../search/searchFilters";
import { correctTypos } from "../search/typoFix";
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
  return { ...page, didYouMean: page.didYouMean ?? null, similar: page.similar ?? [] };
}

const MOCK_WORDS = [...new Set(MOCK_PRODUCTS.flatMap((p) => `${p.title} ${p.brand}`.toLowerCase().split(/[^a-z]+/)))].filter(Boolean);
const toMockItems = (needle: string) =>
  MOCK_PRODUCTS.filter((p) => !needle || `${p.title} ${p.brand}`.toLowerCase().includes(needle)).map((p) => ({ ...p, thumbnailUrl: p.images[0] ?? "" }));

// shortcut: mock matches title and brand only, no facets; dev without EXPO_PUBLIC_API_URL
function mockSearch(f: SearchFilters): SearchPageView {
  const needle = f.q.trim().toLowerCase();
  const items = toMockItems(needle);
  if (items.length > 0 || !needle) return { items, nextCursor: null, facets: null, didYouMean: null, similar: [] };
  const fixed = f.exact ? null : correctTypos(needle, MOCK_WORDS);
  const fixedItems = fixed ? toMockItems(fixed) : [];
  if (fixedItems.length > 0) return { items: fixedItems, nextCursor: null, facets: null, didYouMean: fixed, similar: [] };
  // an empty search shows the first mock items as similar
  return { items, nextCursor: null, facets: null, didYouMean: null, similar: MOCK_PRODUCTS.slice(0, 4).map((p) => ({ ...p, thumbnailUrl: p.images[0] ?? "" })) };
}
