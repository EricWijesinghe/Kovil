/** Search screen state. Pure helpers only, so the rules are testable without React Native. */
export type SearchSort = "RELEVANCE" | "NEWEST" | "PRICE_ASC" | "PRICE_DESC" | "POPULAR";

export interface SearchFilters {
  q: string;
  sort: SearchSort;
  size?: string | undefined;
  color?: string | undefined;
  fit?: string | undefined;
  freeShipping: boolean;
  categoryId?: string | undefined;
  minPriceKrw?: number | undefined;
  maxPriceKrw?: number | undefined;
  /** Set after the shopper keeps their own spelling; the server then skips the typo fix. */
  exact?: boolean | undefined;
}

export const RECENT_LIMIT = 8;

export const SORT_OPTIONS: readonly SearchSort[] = ["RELEVANCE", "NEWEST", "PRICE_ASC", "PRICE_DESC", "POPULAR"];

export const EMPTY_FILTERS: SearchFilters = { q: "", sort: "RELEVANCE", freeShipping: false };

/** Price choices from the filter sheet. An open end has no bound. */
export interface PriceBand {
  minKrw?: number;
  maxKrw?: number;
}
export const PRICE_BANDS: readonly PriceBand[] = [
  { maxKrw: 30_000 },
  { minKrw: 30_000, maxKrw: 50_000 },
  { minKrw: 50_000, maxKrw: 100_000 },
  { minKrw: 100_000 },
];

export const isSameBand = (a: PriceBand, f: SearchFilters): boolean =>
  (a.minKrw ?? undefined) === f.minPriceKrw && (a.maxKrw ?? undefined) === f.maxPriceKrw;

/** Picking the active band clears it; picking another band replaces the price range. */
export const togglePriceBand = (f: SearchFilters, band: PriceBand): SearchFilters =>
  isSameBand(band, f) ? { ...f, minPriceKrw: undefined, maxPriceKrw: undefined } : { ...f, minPriceKrw: band.minKrw, maxPriceKrw: band.maxKrw };

/** Filters with the survey size applied as the default My size (only when no size is chosen yet). */
export function withMySize(f: SearchFilters, mySize: string | null): SearchFilters {
  return f.size === undefined && mySize ? { ...f, size: mySize } : f;
}

/** Query string for GET /v1/products. Unset or default values are omitted. */
export function toQuery(f: SearchFilters, cursor?: string | null, facets = false): string {
  const pairs: [string, string][] = [["limit", "40"]];
  if (f.q) pairs.push(["q", f.q]);
  // RELEVANCE is the API default when q is set; without q the API falls back to NEWEST.
  if (f.sort !== "RELEVANCE") pairs.push(["sort", f.sort]);
  if (f.size) pairs.push(["size", f.size]);
  if (f.color) pairs.push(["color", f.color]);
  if (f.fit) pairs.push(["fit", f.fit]);
  if (f.categoryId) pairs.push(["categoryId", f.categoryId]);
  if (f.minPriceKrw !== undefined) pairs.push(["minPriceKrw", String(f.minPriceKrw)]);
  if (f.maxPriceKrw !== undefined) pairs.push(["maxPriceKrw", String(f.maxPriceKrw)]);
  if (f.freeShipping) pairs.push(["freeShipping", "true"]);
  if (f.exact) pairs.push(["exact", "true"]);
  if (facets) pairs.push(["facets", "true"]);
  if (cursor) pairs.push(["cursor", cursor]);
  return pairs.map(([k, v]) => `${k}=${encodeURIComponent(v)}`).join("&");
}

/** Session recent searches: newest first, no repeats, capped. Blank terms are ignored. */
export function rememberSearch(recent: readonly string[], term: string): string[] {
  const next = term.trim();
  if (next === "") return [...recent];
  return [next, ...recent.filter((r) => r !== next)].slice(0, RECENT_LIMIT);
}

/** Number of narrowing filters in use (sort does not narrow). */
export function activeFilterCount(f: SearchFilters): number {
  const price = f.minPriceKrw !== undefined || f.maxPriceKrw !== undefined ? 1 : 0;
  return [f.size, f.color, f.fit, f.categoryId].filter(Boolean).length + price + (f.freeShipping ? 1 : 0);
}
