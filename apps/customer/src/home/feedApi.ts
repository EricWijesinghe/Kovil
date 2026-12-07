import { listProducts } from "../api/catalog";
import { apiRequest } from "../api/client";
import { USE_MOCK } from "../api/config";
import type { Page, ProductSummary } from "../api/types";

export interface FeedPage {
  items: ProductSummary[];
  nextCursor: string | null;
}

const PAGE_SIZE = 40;

/** One page of the discovery feed. Mock mode returns the sample catalog as a single final page. */
export async function fetchFeedPage(locale: string, cursor?: string): Promise<FeedPage> {
  if (USE_MOCK) return { items: await listProducts("", locale), nextCursor: null };
  const q = new URLSearchParams({ limit: String(PAGE_SIZE) });
  if (cursor) q.set("cursor", cursor);
  // shortcut: /v1/products in openapi v0.2.0 has no cursor param yet, so the server ignores it and hasMore stays false; add it to the contract to enable infinite scroll.
  return apiRequest<Page<ProductSummary>>(`/v1/products?${q}`, { locale });
}
