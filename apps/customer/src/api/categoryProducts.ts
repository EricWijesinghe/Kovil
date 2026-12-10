import { categoryProductsQuery } from "../category/categoryQuery";
import type { SearchFilters } from "../search/searchFilters";
import { apiRequest } from "./client";
import type { SearchPageView } from "./search";

/** One cursor page of a category's products, filtered and sorted by the search filter API. */
export async function listCategoryProducts(
  categoryId: string,
  f: SearchFilters,
  cursor: string | null,
  locale?: string,
): Promise<SearchPageView> {
  return apiRequest<SearchPageView>(`/v1/products?${categoryProductsQuery(categoryId, f, cursor)}`, { locale });
}

