import type { ProductSummary } from "../api/types";

/** Appends a page, dropping ids already shown so overlapping pages never duplicate tiles. */
export function mergeUnique(current: readonly ProductSummary[], next: readonly ProductSummary[]): ProductSummary[] {
  const seen = new Set(current.map((p) => p.id));
  return [...current, ...next.filter((p) => !seen.has(p.id))];
}
