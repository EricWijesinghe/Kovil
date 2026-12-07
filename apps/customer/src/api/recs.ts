import { apiRequest } from "./client";
import type { ProductSummary } from "./types";

// Shapes follow docs/openapi-pending/recs.yaml (RelatedList, RelatedItem).
export interface RelatedItem {
  id: string;
  title: string;
  priceKrw: number;
  thumbnailUrl: string | null;
  source: "CO_PURCHASE" | "CO_VIEW" | "CATEGORY_BESTSELLER";
}

/** Public, no token. Falls back to same-category bestsellers server-side until the nightly batch runs. */
export const getRelatedProducts = (productId: string, locale: string) =>
  apiRequest<{ items: RelatedItem[] }>(`/v1/products/${encodeURIComponent(productId)}/related?lang=${encodeURIComponent(locale)}`);

/** Adapts a related item to the shared tile shape (brand and compare-at are not in the rail payload). */
export const toTileProduct = (r: RelatedItem): ProductSummary => ({
  id: r.id,
  title: r.title,
  brand: "",
  priceKrw: r.priceKrw,
  thumbnailUrl: r.thumbnailUrl ?? "",
});
