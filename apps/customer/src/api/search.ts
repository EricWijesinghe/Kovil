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

// shortcut: mock matches title and brand only, no facets; dev without EXPO_PUBLIC_API_URL
function mockSearch(f: SearchFilters): SearchPageView {
  const needle = f.q.trim().toLowerCase();
  const items = mockMatches(needle);
  if (items.length > 0 || !needle) return mockPage(items, null);
  const corrected = closestMockWord(needle);
  if (corrected === null) return mockPage([], null);
  return mockPage(mockMatches(corrected), corrected);
}

function mockMatches(needle: string) {
  return MOCK_PRODUCTS.filter((p) => !needle || `${p.title} ${p.brand}`.toLowerCase().includes(needle)).map((p) => ({
    ...p,
    thumbnailUrl: p.images[0] ?? "",
  }));
}

// shortcut: mock typo fix is one edit away on a single word; the server does the real correction
function closestMockWord(needle: string): string | null {
  const words = new Set(MOCK_PRODUCTS.flatMap((p) => `${p.title} ${p.brand}`.toLowerCase().split(/[^a-z]+/)).filter(Boolean));
  let best: { word: string; distance: number } | null = null;
  for (const word of words) {
    const distance = editDistance(needle, word);
    if (distance <= 1 && (best === null || distance < best.distance)) best = { word, distance };
  }
  return best?.word ?? null;
}

function editDistance(a: string, b: string): number {
  let row = Array.from({ length: b.length + 1 }, (_, j) => j);
  for (let i = 1; i <= a.length; i++) {
    const next = [i];
    for (let j = 1; j <= b.length; j++) {
      next[j] = Math.min(row[j]! + 1, next[j - 1]! + 1, row[j - 1]! + (a[i - 1] === b[j - 1] ? 0 : 1));
    }
    row = next;
  }
  return row[b.length]!;
}

function mockPage(items: SearchPageView["items"], didYouMean: string | null): SearchPageView {
  // shortcut: mock has no facets; an empty search shows the first mock items as similar
  const similar = items.length === 0 ? MOCK_PRODUCTS.slice(0, 4).map((p) => ({ ...p, thumbnailUrl: p.images[0] ?? "" })) : [];
  return { items, nextCursor: null, facets: null, didYouMean, similar };
}
