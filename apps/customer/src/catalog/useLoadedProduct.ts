import { useCallback, useEffect, useState } from "react";
import { getProduct } from "../api/catalog";
import type { Product } from "../api/types";
import { isGone } from "../product/pdp/pdpModel";

export interface LoadedProduct {
  product: Product | undefined;
  loading: boolean;
  error: boolean;
  /** The product was removed or hidden (404/410), as opposed to a network or server failure. */
  gone: boolean;
  reload: () => void;
}

/** Single product by id; a missing id resolves to undefined (rendered as an error state). 404/410 set `gone`. */
export function useLoadedProduct(id: string, locale: string): LoadedProduct {
  const [product, setProduct] = useState<Product | undefined>(undefined);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(false);
  const [gone, setGone] = useState(false);
  const [nonce, setNonce] = useState(0);

  useEffect(() => {
    let live = true;
    setLoading(true);
    setError(false);
    setGone(false);
    getProduct(id, locale)
      .then((p) => { if (live) setProduct(p); })
      .catch((e: unknown) => { if (live) { setError(true); setGone(isGone(e)); } })
      .finally(() => { if (live) setLoading(false); });
    return () => { live = false; };
  }, [id, locale, nonce]);

  const reload = useCallback(() => setNonce((n) => n + 1), []);
  return { product, loading, error, gone, reload };
}
