import { toQuery, type SearchFilters, type SearchSort } from "../search/searchFilters";

/** Sort choices shown on a category list. Labels are i18n keys; values are the search API sort values. */
export const CATEGORY_SORTS: readonly { value: SearchSort; labelKey: string }[] = [
  { value: "RELEVANCE", labelKey: "category.sort.recommended" },
  { value: "NEWEST", labelKey: "category.sort.newest" },
  { value: "POPULAR", labelKey: "category.sort.popular" },
  { value: "PRICE_ASC", labelKey: "category.sort.priceAsc" },
  { value: "PRICE_DESC", labelKey: "category.sort.priceDesc" },
  { value: "REVIEWS", labelKey: "category.sort.reviews" },
];

/**
 * Query for one category's product list: the search filter query plus categoryId. Facets ride on the first page.
 * The sort is always explicit: a bare request falls back to newest, but Recommended must rank by sales.
 */
export function categoryProductsQuery(categoryId: string, f: SearchFilters, cursor: string | null): string {
  return `${toQuery(f, cursor, cursor === null, true)}&categoryId=${encodeURIComponent(categoryId)}`;
}

/** Price presets (KRW). Bounds are inclusive; an open end is undefined. */
export const PRICE_BANDS: readonly { key: string; minPriceKrw?: number; maxPriceKrw?: number }[] = [
  { key: "category.filter.priceUnder50k", maxPriceKrw: 49_999 },
  { key: "category.filter.price50kTo100k", minPriceKrw: 50_000, maxPriceKrw: 100_000 },
  { key: "category.filter.priceOver100k", minPriceKrw: 100_001 },
];
