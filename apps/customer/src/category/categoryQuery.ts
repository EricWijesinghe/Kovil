import { toQuery, type SearchFilters, type SearchSort } from "../search/searchFilters";

/** Sort choices shown on a category list. Labels are i18n keys; values are the search API sort values. */
export const CATEGORY_SORTS: readonly { value: SearchSort; labelKey: string }[] = [
  { value: "RELEVANCE", labelKey: "category.sort.recommended" },
  { value: "NEWEST", labelKey: "category.sort.newest" },
  { value: "POPULAR", labelKey: "category.sort.popular" },
  { value: "PRICE_ASC", labelKey: "category.sort.priceAsc" },
  { value: "PRICE_DESC", labelKey: "category.sort.priceDesc" },
  { value: "REVIEWS", labelKey: "category.sort.mostReviews" },
];

/** Query for one category's product list: the search filter query plus categoryId. Facets ride on the first page. */
export function categoryProductsQuery(categoryId: string, f: SearchFilters, cursor: string | null): string {
  return `${toQuery(f, cursor, cursor === null)}&categoryId=${encodeURIComponent(categoryId)}`;
}
