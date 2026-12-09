import { categoryProductsQuery } from "../category/categoryQuery";
import { MOCK_PRODUCTS } from "../mock/catalog";
import type { SearchFilters } from "../search/searchFilters";
import { apiRequest } from "./client";
import { USE_MOCK } from "./config";
import type { SearchPageView } from "./search";

/** One cursor page of a category's products, filtered and sorted by the search filter API. */
export async function listCategoryProducts(
  categoryId: string,
  f: SearchFilters,
  cursor: string | null,
  locale?: string,
): Promise<SearchPageView> {
  if (USE_MOCK) return mockCategoryPage();
  return apiRequest<SearchPageView>(`/v1/products?${categoryProductsQuery(categoryId, f, cursor)}`, { locale });
}

// shortcut: mock returns the sample catalog for every category, no filtering; dev without EXPO_PUBLIC_API_URL
function mockCategoryPage(): SearchPageView {
  const items = MOCK_PRODUCTS.map((p) => ({ ...p, thumbnailUrl: p.images[0] ?? "" }));
  return { items, nextCursor: null, facets: null, didYouMean: null, similar: [], total: items.length };
}
