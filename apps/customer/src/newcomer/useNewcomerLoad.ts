import { useEffect, useState } from "react";

export interface LoadState<T> { data: T | undefined; loading: boolean; error: boolean; reload: () => void }

/** Loads once per deps change and on reload(). Ignores results from superseded requests. */
export function useNewcomerLoad<T>(load: () => Promise<T>, deps: readonly unknown[]): LoadState<T> {
  const [data, setData] = useState<T>();
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(false);
  const [tick, setTick] = useState(0);

  useEffect(() => {
    let live = true;
    setLoading(true);
    setError(false);
    load()
      .then((next) => { if (live) setData(next); })
      .catch(() => { if (live) setError(true); })
      .finally(() => { if (live) setLoading(false); });
    return () => { live = false; };
    // eslint-disable-next-line react-hooks/exhaustive-deps -- deps are supplied by the caller
  }, [...deps, tick]);

  return { data, loading, error, reload: () => setTick((n) => n + 1) };
}
