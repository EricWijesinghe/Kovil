import { toQuery, type SearchFilters } from "../search/searchFilters";
import { apiRequest } from "./client";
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
  const page = await apiRequest<Omit<SearchPageView, "didYouMean" | "similar"> & Partial<SearchPageView>>(
    `/v1/products?${toQuery(f, cursor, cursor === null)}`,
    { locale },
  );
  return { ...page, didYouMean: page.didYouMean ?? null, similar: page.similar ?? [] };
}

