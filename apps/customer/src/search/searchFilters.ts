/** Search screen state. Pure helpers only, so the rules are testable without React Native. */
export type SearchSort = "RELEVANCE" | "NEWEST" | "PRICE_ASC" | "PRICE_DESC" | "POPULAR";

export interface SearchFilters {
  q: string;
  sort: SearchSort;
  size?: string | undefined;
  color?: string | undefined;
  fit?: string | undefined;
  freeShipping: boolean;
}

export const SORT_OPTIONS: readonly SearchSort[] = ["RELEVANCE", "NEWEST", "PRICE_ASC", "PRICE_DESC", "POPULAR"];

export const EMPTY_FILTERS: SearchFilters = { q: "", sort: "RELEVANCE", freeShipping: false };

/** Query string for GET /v1/products. Unset or default values are omitted. */
export function toQuery(f: SearchFilters, cursor?: string | null, facets = false): string {
  const pairs: [string, string][] = [["limit", "40"]];
  if (f.q) pairs.push(["q", f.q]);
  // RELEVANCE is the API default when q is set; without q the API falls back to NEWEST.
  if (f.sort !== "RELEVANCE") pairs.push(["sort", f.sort]);
  if (f.size) pairs.push(["size", f.size]);
  if (f.color) pairs.push(["color", f.color]);
  if (f.fit) pairs.push(["fit", f.fit]);
  if (f.freeShipping) pairs.push(["freeShipping", "true"]);
  if (facets) pairs.push(["facets", "true"]);
  if (cursor) pairs.push(["cursor", cursor]);
  return pairs.map(([k, v]) => `${k}=${encodeURIComponent(v)}`).join("&");
}

/** Number of narrowing filters in use (sort does not narrow). */
export function activeFilterCount(f: SearchFilters): number {
  return [f.size, f.color, f.fit].filter(Boolean).length + (f.freeShipping ? 1 : 0);
}
