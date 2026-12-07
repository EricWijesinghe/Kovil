import type { ProductSummary } from "../api/types";

/** Rails show at most this many tiles. */
export const RAIL_LIMIT = 10;
/** "Under" rail ceiling in KRW (affordability audience, ADR-030). */
export const UNDER_KRW = 10_000;

/** Feed arrives NEWEST-first from /v1/products, so the head is the new-arrivals rail. */
export function newArrivals(items: readonly ProductSummary[]): ProductSummary[] {
  return items.slice(0, RAIL_LIMIT);
}

export function underPrice(items: readonly ProductSummary[], maxKrw: number = UNDER_KRW): ProductSummary[] {
  return items.filter((p) => p.priceKrw < maxKrw).slice(0, RAIL_LIMIT);
}

/** shortcut: no popularity signal in the contract yet, so "trending" ranks by discount depth; upgrade when /v1 exposes sales counts. */
export function trending(items: readonly ProductSummary[]): ProductSummary[] {
  return [...items]
    .filter((p) => p.compareAtKrw !== undefined && p.compareAtKrw > p.priceKrw)
    .sort((a, b) => depth(b) - depth(a))
    .slice(0, RAIL_LIMIT);
}

function depth(p: ProductSummary): number {
  return p.compareAtKrw ? 1 - p.priceKrw / p.compareAtKrw : 0;
}

/** Appends a page, dropping ids already shown so overlapping pages never duplicate tiles. */
export function mergeUnique(current: readonly ProductSummary[], next: readonly ProductSummary[]): ProductSummary[] {
  const seen = new Set(current.map((p) => p.id));
  return [...current, ...next.filter((p) => !seen.has(p.id))];
}
