import { getJson, type Page, type ProductSummary } from "./api";

export const SORTS = ["RELEVANCE", "NEWEST", "PRICE_ASC", "PRICE_DESC", "POPULAR"] as const;
export type SearchSort = (typeof SORTS)[number];

export type FacetCount = { value: string; count: number };
export type SearchFacets = { sizes: FacetCount[]; colors: FacetCount[]; fits: FacetCount[]; categories: FacetCount[] };
export type SearchPage = Page<ProductSummary> & { facets: SearchFacets | null };

export type SearchQuery = {
  q?: string | undefined;
  sort?: SearchSort | undefined;
  size?: string | undefined;
  color?: string | undefined;
  fit?: string | undefined;
  minPriceKrw?: number | undefined;
  maxPriceKrw?: number | undefined;
  freeShipping?: boolean | undefined;
  cursor?: string | undefined;
  facets?: boolean | undefined;
};

export const MAX_QUERY_LENGTH = 100;

type Raw = Record<string, string | string[] | undefined>;

const first = (raw: string | string[] | undefined): string | undefined => (Array.isArray(raw) ? raw[0] : raw);
const text = (raw: string | string[] | undefined, max: number): string | undefined => {
  const value = first(raw)?.trim();
  return value ? value.slice(0, max) : undefined;
};
const krw = (raw: string | string[] | undefined): number | undefined => {
  const value = text(raw, 12);
  return value && /^\d+$/.test(value) ? Number(value) : undefined;
};

/** Parses URL search params; unknown or malformed values are dropped, never forwarded to the API. */
export function parseSearchParams(raw: Raw): SearchQuery {
  const sort = first(raw.sort);
  return {
    q: text(raw.q, MAX_QUERY_LENGTH),
    sort: SORTS.includes(sort as SearchSort) ? (sort as SearchSort) : undefined,
    size: text(raw.size, 16),
    color: text(raw.color, 32),
    fit: text(raw.fit, 16),
    minPriceKrw: krw(raw.minPriceKrw),
    maxPriceKrw: krw(raw.maxPriceKrw),
    freeShipping: first(raw.freeShipping) === "true" ? true : undefined,
    cursor: text(raw.cursor, 512),
  };
}

const toParams = (query: SearchQuery): URLSearchParams => {
  const params = new URLSearchParams();
  for (const [key, value] of Object.entries(query)) {
    if (value !== undefined && value !== "" && value !== false) params.set(key, String(value));
  }
  return params;
};

/** API path for a parsed query. Page size is the contract default for the listing. */
export function searchPath(query: SearchQuery, limit = 40): string {
  const params = new URLSearchParams({ limit: String(limit) });
  toParams(query).forEach((value, key) => params.set(key, value));
  return `/v1/products?${params.toString()}`;
}

/** Web route for the same query, used for form targets and "load more" links. */
export const searchHref = (locale: string, query: SearchQuery): string => `/${locale}/search?${toParams(query).toString()}`;

export const searchProducts = (query: SearchQuery): Promise<SearchPage | null> =>
  getJson<SearchPage>(searchPath(query));
