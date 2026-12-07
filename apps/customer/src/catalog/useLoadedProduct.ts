import { useCallback, useEffect, useState } from "react";
import { getProduct } from "../api/catalog";
import type { Product } from "../api/types";

export interface LoadedProduct {
  product: Product | undefined;
  loading: boolean;
  error: boolean;
  reload: () => void;
}

/** Single product by id; a missing id resolves to undefined (rendered as an error state). */
export function useLoadedProduct(id: string, locale: string): LoadedProduct {
  const [product, setProduct] = useState<Product | undefined>(undefined);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(false);
  const [nonce, setNonce] = useState(0);

  useEffect(() => {
    let live = true;
    setLoading(true);
    setError(false);
    getProduct(id, locale)
      .then((p) => { if (live) setProduct(p); })
      .catch(() => { if (live) setError(true); })
      .finally(() => { if (live) setLoading(false); });
    return () => { live = false; };
  }, [id, locale, nonce]);

  const reload = useCallback(() => setNonce((n) => n + 1), []);
  return { product, loading, error, reload };
}
