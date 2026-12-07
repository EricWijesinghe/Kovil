import { useCallback, useEffect, useState } from "react";
import { getProductReviewSummary, listProductReviews, setReviewHelpful } from "../api/reviews";
import type { ReviewSummary, ReviewView } from "../api/reviewTypes";

export interface ProductReviews {
  summary: ReviewSummary | undefined;
  items: ReviewView[];
  hasMore: boolean;
  loading: boolean;
  error: boolean;
  reload: () => void;
  loadMore: () => void;
  /** Toggles my helpful vote. Throws on API failure so the caller can show a message. */
  toggleHelpful: (token: string, reviewId: string) => Promise<void>;
  voted: ReadonlySet<string>;
}

/** Summary plus keyset-paged published reviews for one product. */
export function useProductReviews(productId: string, locale: string): ProductReviews {
  const [summary, setSummary] = useState<ReviewSummary | undefined>(undefined);
  const [items, setItems] = useState<ReviewView[]>([]);
  const [cursor, setCursor] = useState<string | null>(null);
  const [voted, setVoted] = useState<ReadonlySet<string>>(new Set());
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(false);
  const [nonce, setNonce] = useState(0);

  useEffect(() => {
    let live = true;
    setLoading(true);
    setError(false);
    Promise.all([getProductReviewSummary(productId, locale), listProductReviews(productId, undefined, locale)])
      .then(([s, page]) => {
        if (!live) return;
        setSummary(s);
        setItems(page.items);
        setCursor(page.nextCursor);
      })
      .catch(() => { if (live) setError(true); })
      .finally(() => { if (live) setLoading(false); });
    return () => { live = false; };
  }, [productId, locale, nonce]);

  const loadMore = useCallback(() => {
    if (!cursor) return;
    listProductReviews(productId, cursor, locale)
      .then((page) => {
        setItems((prev) => [...prev, ...page.items]);
        setCursor(page.nextCursor);
      })
      .catch(() => setError(true));
  }, [productId, locale, cursor]);

  const toggleHelpful = useCallback(async (token: string, reviewId: string) => {
    const on = !voted.has(reviewId);
    await setReviewHelpful(token, reviewId, on);
    setVoted((prev) => {
      const next = new Set(prev);
      if (on) next.add(reviewId);
      else next.delete(reviewId);
      return next;
    });
    // shortcut: count is patched locally (the vote endpoints return 204, no count); reloading resyncs it.
    setItems((prev) => prev.map((r) => (r.id === reviewId ? { ...r, helpfulCount: Math.max(0, r.helpfulCount + (on ? 1 : -1)) } : r)));
  }, [voted]);

  const reload = useCallback(() => setNonce((n) => n + 1), []);
  return { summary, items, hasMore: cursor !== null, loading, error, reload, loadMore, toggleHelpful, voted };
}
