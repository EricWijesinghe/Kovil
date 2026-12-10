import { useCallback, useEffect, useRef, useState } from "react";
import { searchCatalog, type SearchFacets, type SearchPageView } from "../api/search";
import type { ProductSummary } from "../api/types";
import { useT } from "../i18n";
import type { SearchFilters } from "./searchFilters";

export interface SearchState {
  items: ProductSummary[];
  facets: SearchFacets | null;
  didYouMean: string | null;
  similar: ProductSummary[];
  loading: boolean;
  loadingMore: boolean;
  error: boolean;
  /** The next page failed; the loaded rows stay and the shopper can retry from the load-more button. */
  moreError: boolean;
  hasMore: boolean;
  loadMore: () => void;
  reload: () => void;
}

const EMPTY: SearchPageView = { items: [], nextCursor: null, facets: null, didYouMean: null, similar: [] };

/**
 * Filtered listing with cursor infinite scroll. A new filter set resets the list; responses for
 * superseded requests are dropped so fast typing or toggling cannot show stale rows.
 */
export function useSearch(filters: SearchFilters, enabled: boolean): SearchState {
  const { locale } = useT();
  const [page, setPage] = useState<SearchPageView>(EMPTY);
  const [loading, setLoading] = useState(true);
  const [loadingMore, setLoadingMore] = useState(false);
  const [error, setError] = useState(false);
  const [moreError, setMoreError] = useState(false);
  const [nonce, setNonce] = useState(0);
  const generation = useRef(0);
  const key = JSON.stringify(filters);

  useEffect(() => {
    const gen = ++generation.current;
    if (!enabled) {
      setPage(EMPTY);
      setLoading(false);
      return;
    }
    setLoading(true);
    setError(false);
    searchCatalog(filters, null, locale)
      .then((next) => { if (gen === generation.current) setPage(next); })
      .catch(() => { if (gen === generation.current) { setPage(EMPTY); setError(true); } })
      .finally(() => { if (gen === generation.current) setLoading(false); });
    // filters are captured through `key` so object identity does not retrigger the fetch
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [key, locale, nonce, enabled]);

  const loadMore = useCallback(() => {
    if (!page.nextCursor || loadingMore || loading) return;
    const gen = generation.current;
    setLoadingMore(true);
    setMoreError(false);
    searchCatalog(filters, page.nextCursor, locale)
      .then((next) => {
        if (gen !== generation.current) return;
        setPage((prev) => ({ ...prev, items: [...prev.items, ...next.items], nextCursor: next.nextCursor }));
      })
      .catch(() => { if (gen === generation.current) setMoreError(true); })
      .finally(() => { if (gen === generation.current) setLoadingMore(false); });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [key, locale, page.nextCursor, loading, loadingMore]);

  const reload = useCallback(() => setNonce((n) => n + 1), []);
  return {
    items: page.items,
    facets: page.facets,
    didYouMean: page.didYouMean,
    similar: page.similar,
    loading,
    loadingMore,
    error,
    moreError,
    hasMore: page.nextCursor !== null,
    loadMore,
    reload,
  };
}
