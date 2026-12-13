import { apiRequest } from "../api/client";
import type { Page, ProductSummary } from "../api/types";

/** Home feed row. source EXPLORATION marks the Discover tile (GET /v1/feed/home, packages/api/openapi.yaml). */
export type FeedSource = "RANKED" | "EXPLORATION";
export type FeedProduct = ProductSummary & { source?: FeedSource };

export interface FeedPage {
  items: FeedProduct[];
  nextCursor: string | null;
}

const PAGE_SIZE = 40;

/** One page of the ranked home feed. Members pass their token so the server ranks by their taste (C-16). */
export async function fetchFeedPage(locale: string, cursor?: string, token?: string): Promise<FeedPage> {
  const q = new URLSearchParams({ limit: String(PAGE_SIZE) });
  if (cursor) q.set("cursor", cursor);
  return apiRequest<Page<FeedProduct>>(`/v1/feed/home?${q}`, { locale, token });
}
