import { useCallback, useEffect, useRef, useState } from "react";
import type { ProductSummary } from "../api/types";
import { fetchFeedPage } from "./feedApi";
import { mergeUnique } from "./rails";

export interface FeedState {
  items: ProductSummary[];
  loading: boolean;
  error: boolean;
  refreshing: boolean;
  loadingMore: boolean;
  hasMore: boolean;
  loadMore: () => void;
  refresh: () => void;
}

interface FeedData {
  items: ProductSummary[];
  cursor: string | null;
  hasMore: boolean;
  status: "loading" | "ready" | "error";
  phase: "idle" | "refreshing" | "more";
}

const EMPTY: FeedData = { items: [], cursor: null, hasMore: true, status: "loading", phase: "idle" };

/** Cursor-paged product feed. Refresh bumps an epoch so pages from before a refresh or locale change are dropped. */
export function useFeed(locale: string): FeedState {
  const [data, setData] = useState<FeedData>(EMPTY);
  const epoch = useRef(0);
  const paging = useRef(false);

  const load = useCallback(async (reset: boolean, cursor: string | null) => {
    if (!reset && paging.current) return;
    if (!reset) paging.current = true;
    const ticket = reset ? ++epoch.current : epoch.current;
    setData((d) => ({ ...d, phase: reset ? "refreshing" : "more" }));
    try {
      const page = await fetchFeedPage(locale, cursor ?? undefined);
      if (ticket !== epoch.current) return;
      setData((d) => ({
        items: mergeUnique(reset ? [] : d.items, page.items),
        cursor: page.nextCursor,
        hasMore: page.nextCursor !== null,
        status: "ready",
        phase: "idle",
      }));
    } catch {
      if (ticket === epoch.current) setData((d) => ({ ...d, status: d.items.length ? "ready" : "error", phase: "idle" }));
    } finally {
      if (!reset) paging.current = false;
    }
  }, [locale]);

  useEffect(() => { void load(true, null); }, [load]);

  const loadMore = useCallback(() => {
    if (data.hasMore && data.status === "ready") void load(false, data.cursor);
  }, [data.hasMore, data.status, data.cursor, load]);

  return {
    items: data.items,
    loading: data.status === "loading",
    error: data.status === "error",
    refreshing: data.phase === "refreshing",
    loadingMore: data.phase === "more",
    hasMore: data.hasMore,
    loadMore,
    refresh: () => { void load(true, null); },
  };
}
