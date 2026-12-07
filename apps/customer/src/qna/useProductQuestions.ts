import { useCallback, useEffect, useState } from "react";
import { listProductQuestions, type QuestionView } from "../api/qna";

export interface ProductQuestions {
  items: QuestionView[];
  hasMore: boolean;
  loading: boolean;
  error: boolean;
  reload: () => void;
  loadMore: () => void;
}

/** Keyset-paged public Q&A feed for one product. */
export function useProductQuestions(productId: string, locale: string): ProductQuestions {
  const [items, setItems] = useState<QuestionView[]>([]);
  const [cursor, setCursor] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(false);
  const [nonce, setNonce] = useState(0);

  useEffect(() => {
    let live = true;
    setLoading(true);
    setError(false);
    listProductQuestions(productId, undefined, locale)
      .then((page) => {
        if (!live) return;
        setItems(page.items);
        setCursor(page.nextCursor);
      })
      .catch(() => { if (live) setError(true); })
      .finally(() => { if (live) setLoading(false); });
    return () => { live = false; };
  }, [productId, locale, nonce]);

  const loadMore = useCallback(() => {
    if (!cursor) return;
    listProductQuestions(productId, cursor, locale)
      .then((page) => {
        setItems((prev) => [...prev, ...page.items]);
        setCursor(page.nextCursor);
      })
      .catch(() => setError(true));
  }, [productId, locale, cursor]);

  const reload = useCallback(() => setNonce((n) => n + 1), []);
  return { items, hasMore: cursor !== null, loading, error, reload, loadMore };
}
