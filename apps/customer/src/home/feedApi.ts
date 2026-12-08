import { listProducts } from "../api/catalog";
import { apiRequest } from "../api/client";
import { USE_MOCK } from "../api/config";
import type { Page, ProductSummary } from "../api/types";

/** Home feed row. source EXPLORATION marks the Discover tile (openapi-pending feed fragment). */
// shortcut: hand-typed until the /v1/feed/home fragment is folded into openapi.yaml and regenerated.
export type FeedSource = "RANKED" | "EXPLORATION";
export type FeedProduct = ProductSummary & { source?: FeedSource };

export interface FeedPage {
  items: FeedProduct[];
  nextCursor: string | null;
}

const PAGE_SIZE = 40;

/** One page of the ranked home feed (guests and members). Mock mode returns the sample catalog as a single final page. */
export async function fetchFeedPage(locale: string, cursor?: string): Promise<FeedPage> {
  if (USE_MOCK) return { items: await listProducts("", locale), nextCursor: null };
  const q = new URLSearchParams({ limit: String(PAGE_SIZE) });
  if (cursor) q.set("cursor", cursor);
  return apiRequest<Page<FeedProduct>>(`/v1/feed/home?${q}`, { locale });
}
