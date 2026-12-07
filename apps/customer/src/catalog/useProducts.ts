import { useCallback, useEffect, useState } from "react";
import { listProducts } from "../api/catalog";
import type { ProductSummary } from "../api/types";
import { useT } from "../i18n";

export interface ProductsState {
  items: ProductSummary[];
  loading: boolean;
  error: boolean;
  reload: () => void;
}

/** Loads the catalog for a query; ignores stale responses so fast typing cannot show old results. */
export function useProducts(q: string): ProductsState {
  const { locale } = useT();
  const [items, setItems] = useState<ProductSummary[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(false);
  const [nonce, setNonce] = useState(0);

  useEffect(() => {
    let live = true;
    setLoading(true);
    setError(false);
    listProducts(q, locale)
      .then((rows) => { if (live) setItems(rows); })
      .catch(() => { if (live) setError(true); })
      .finally(() => { if (live) setLoading(false); });
    return () => { live = false; };
  }, [q, locale, nonce]);

  const reload = useCallback(() => setNonce((n) => n + 1), []);
  return { items, loading, error, reload };
}
