import { apiRequest } from "./client";
import type { ProductSummary } from "./types";

// Shapes follow docs/openapi-pending/recent-viewed.yaml (RecentList, RecentCard, RecentMerge).
export interface RecentCard {
  id: string;
  title: string;
  priceKrw: number;
  thumbnailUrl: string | null;
}

export interface RecentList {
  items: RecentCard[];
}

export interface RecentMergeItem {
  productId: string;
  viewedAt: string;
}

const enc = encodeURIComponent;

export const getRecentlyViewed = (token: string, lang: string) =>
  apiRequest<RecentList>(`/v1/me/recently-viewed?lang=${enc(lang)}`, { token });

export const recordRecentlyViewed = (token: string, productId: string) =>
  apiRequest<void>(`/v1/me/recently-viewed/${enc(productId)}`, { method: "PUT", token });

export const mergeRecentlyViewed = (token: string, items: RecentMergeItem[], lang: string) =>
  apiRequest<RecentList>(`/v1/me/recently-viewed/merge?lang=${enc(lang)}`, { method: "POST", token, body: { items } });

export const clearRecentlyViewed = (token: string) =>
  apiRequest<void>("/v1/me/recently-viewed", { method: "DELETE", token });

/** Public, no token. Guest ids come from local storage; dead products are dropped server-side. */
export const getGuestRecentCards = (ids: readonly string[], lang: string) =>
  apiRequest<RecentList>(`/v1/recently-viewed/products?ids=${ids.map(enc).join(",")}&lang=${enc(lang)}`);

/** Adapts a recent card to the shared tile shape (brand is not in the card payload). */
export const toRecentTile = (c: RecentCard): ProductSummary => ({
  id: c.id,
  title: c.title,
  brand: "",
  priceKrw: c.priceKrw,
  thumbnailUrl: c.thumbnailUrl ?? "",
});
