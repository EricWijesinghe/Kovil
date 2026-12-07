import { useCallback, useEffect, useState } from "react";
import type { CursorPage } from "./likesApi";

/** Loads the first page, then appends further pages on demand. Errors surface through `failed`. */
export function useCursorList<T>(load: (cursor: string | null) => Promise<CursorPage<T>>, deps: unknown[]) {
  const [items, setItems] = useState<T[]>([]);
  const [next, setNext] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [failed, setFailed] = useState(false);

  const fetchPage = useCallback(
    (cursor: string | null) => load(cursor).then((p) => { setItems((prev) => (cursor ? [...prev, ...p.items] : p.items)); setNext(p.nextCursor); setFailed(false); }).catch(() => setFailed(true)).finally(() => setLoading(false)),
    // deps are supplied by the caller (token and any filter).
    // eslint-disable-next-line react-hooks/exhaustive-deps
    deps,
  );

  useEffect(() => {
    setLoading(true);
    void fetchPage(null);
  }, [fetchPage]);

  const more = () => (next ? fetchPage(next) : undefined);
  return { items, hasMore: next !== null, loading, failed, more, retry: () => void fetchPage(null) };
}
