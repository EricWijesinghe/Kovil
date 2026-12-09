import { useCallback, useEffect, useRef, useState } from "react";
import { listCategoryProducts } from "../api/categoryProducts";
import type { SearchFacets } from "../api/search";
import type { ProductSummary } from "../api/types";
import { useT } from "../i18n";
import type { SearchFilters } from "../search/searchFilters";

export interface CategoryProductsState {
  items: ProductSummary[];
  facets: SearchFacets | null;
  total: number | null;
  loading: boolean;
  loadingMore: boolean;
  error: boolean;
  hasMore: boolean;
  loadMore: () => void;
  reload: () => void;
}

/**
 * Cursor-paged list for one category. A new category or filter set resets the list; responses for
 * superseded requests are dropped so fast toggling cannot show stale rows.
 */
export function useCategoryProducts(categoryId: string, filters: SearchFilters): CategoryProductsState {
  const { locale } = useT();
  const [items, setItems] = useState<ProductSummary[]>([]);
  const [facets, setFacets] = useState<SearchFacets | null>(null);
  const [total, setTotal] = useState<number | null>(null);
  const [cursor, setCursor] = useState<string | null>(null);
  const [hasMore, setHasMore] = useState(false);
  const [loading, setLoading] = useState(true);
  const [loadingMore, setLoadingMore] = useState(false);
  const [error, setError] = useState(false);
  const [nonce, setNonce] = useState(0);
  const generation = useRef(0);
  const key = `${categoryId}|${JSON.stringify(filters)}`;

  useEffect(() => {
    const gen = ++generation.current;
    setLoading(true);
    setError(false);
    listCategoryProducts(categoryId, filters, null, locale)
      .then((next) => {
        if (gen !== generation.current) return;
        setItems(next.items);
        setFacets(next.facets);
        setTotal(next.total);
        setCursor(next.nextCursor);
        setHasMore(next.nextCursor !== null);
      })
      .catch(() => {
        if (gen !== generation.current) return;
        setItems([]);
        setFacets(null);
        setTotal(null);
        setHasMore(false);
        setError(true);
      })
      .finally(() => { if (gen === generation.current) setLoading(false); });
    // filters are captured through `key` so object identity does not retrigger the fetch
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [key, locale, nonce]);

  const loadMore = useCallback(() => {
    if (!cursor || loading || loadingMore) return;
    const gen = generation.current;
    setLoadingMore(true);
    listCategoryProducts(categoryId, filters, cursor, locale)
      .then((next) => {
        if (gen !== generation.current) return;
        setItems((prev) => [...prev, ...next.items]);
        setCursor(next.nextCursor);
        setHasMore(next.nextCursor !== null);
      })
      .catch(() => { if (gen === generation.current) setError(true); })
      .finally(() => { if (gen === generation.current) setLoadingMore(false); });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [key, locale, cursor, loading, loadingMore]);

  const reload = useCallback(() => setNonce((n) => n + 1), []);
  return { items, facets, total, loading, loadingMore, error, hasMore, loadMore, reload };
}
