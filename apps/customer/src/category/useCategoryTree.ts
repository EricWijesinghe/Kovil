import { useCallback, useEffect, useState } from "react";
import { listCategories } from "../api/catalog";
import { useT } from "../i18n";
import type { CategoryNode } from "./categoryTree";

export interface CategoryTreeState {
  tree: CategoryNode[];
  loading: boolean;
  error: boolean;
  reload: () => void;
}

/** Main and sub category tree from GET /v1/categories, in the request locale. */
export function useCategoryTree(): CategoryTreeState {
  const { locale } = useT();
  const [nonce, setNonce] = useState(0);
  const [state, setState] = useState<Omit<CategoryTreeState, "reload">>({ tree: [], loading: true, error: false });
  useEffect(() => {
    let live = true;
    setState((s) => ({ ...s, loading: true, error: false }));
    listCategories(locale)
      .then((tree) => { if (live) setState({ tree, loading: false, error: false }); })
      .catch(() => { if (live) setState({ tree: [], loading: false, error: true }); });
    return () => { live = false; };
  }, [locale, nonce]);
  const reload = useCallback(() => setNonce((n) => n + 1), []);
  return { ...state, reload };
}
